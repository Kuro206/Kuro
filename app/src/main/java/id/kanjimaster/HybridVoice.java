package id.kanjimaster;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.widget.Toast;
import java.util.*;

/** Sequential per-language audio: exact approved Zeta clip, otherwise device TTS.
 * All calls occur on the activity UI thread. No audio file generation or network API. */
final class HybridVoice {
    static final Locale JA=Locale.JAPAN, ID=new Locale("id","ID"), EN=Locale.US;
    static final class Part {
        final String asset,text; final Locale language;
        Part(String asset,String text,Locale language){this.asset=asset;this.text=text==null?"":text.trim();this.language=language;}
    }
    static Part part(String asset,String text,Locale language){return new Part(asset,text,language);}
    static Part say(String text,Locale language){return part(null,text,language);}
    static boolean japanese(String text){return text!=null&&text.matches("(?s).*[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}].*");}
    static String japaneseText(String text){return text.replaceAll("（[\\p{IsHiragana}\\p{IsKatakana}ー・]+）","").replaceAll("\\{([^|{}]+)\\|([^{}]+)\\}","$1");}
    // For fields with embedded Japanese examples, switch at script boundaries, rather than reading Japanese using Indonesian TTS.
    static void mixed(List<Part> out,String text,Locale preferred){
        if(text==null||text.trim().isEmpty())return;
        text=japaneseText(text);
        if(preferred.equals(JA)&&!text.matches("(?s).*[a-zA-Z]{2,}.*")){out.add(say(text,JA));return;}
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}ー々]+(?:[、。！？・\\s]+[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}ー々]+)*").matcher(text);
        int end=0;
        while(m.find()){
            String before=text.substring(end,m.start()).trim();
            if(before.matches("(?s).*[\\p{L}\\p{N}].*"))out.add(say(before,preferred.equals(JA)?ID:preferred));
            out.add(say(m.group(),JA));end=m.end();
        }
        String tail=text.substring(end).trim();
        if(tail.matches("(?s).*[\\p{L}\\p{N}].*"))out.add(say(tail,preferred.equals(JA)?ID:preferred));
    }
    static Part[] word(String[] q,String jp,String id){
        boolean english=q[2].startsWith("EN · ");
        return new Part[]{part(jp,q[1],JA),part(id,english?q[2].substring(5):q[2],english?EN:ID)};
    }
    private final Activity activity;
    private final HimeVoice clips;
    private final Handler h=new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean initialized,ready,closed,failed;
    private long generation,utterance;
    private Part[] parts;
    private int position;
    private HimeVoice.Completion completion;
    private Runnable timeout, waiting;
    private String activeUtterance;
    HybridVoice(Activity a){activity=a;clips=new HimeVoice(a);}
    private void init(){
        if(tts!=null||closed)return;
        try{
            tts=new TextToSpeech(activity,status->h.post(()->{
                if(closed)return;
                initialized=true;ready=status==TextToSpeech.SUCCESS;
                if(ready&&tts!=null)tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    @Override public void onStart(String id){}
                    @Override public void onDone(String id){h.post(()->spoken(id,false));}
                    @Override public void onError(String id){h.post(()->spoken(id,true));}
                    @Override public void onStop(String id,boolean interrupted){h.post(()->spoken(id,true));}
                });
                Runnable next=waiting;waiting=null;if(next!=null)next.run();
            }));
        }catch(RuntimeException e){initialized=true;ready=false;}
    }
    void stop(){
        generation++;clips.stop();waiting=null;activeUtterance=null;clearTimeout();parts=null;completion=null;
        if(tts!=null)try{tts.stop();}catch(RuntimeException ignored){}
    }
    void close(){stop();closed=true;if(tts!=null){tts.shutdown();tts=null;}}
    void play(Part[] sequence,HimeVoice.Completion done){
        stop();if(closed)return;
        parts=sequence.clone();completion=done;position=0;failed=false;next(generation);
    }
    void play(Part... sequence){play(sequence,bad->{if(bad)warn();});}
    void warn(){Toast.makeText(activity,"Audio belum tersedia. Periksa paket suara Jepang/Indonesia/Inggris pada pengaturan TTS Android.",Toast.LENGTH_LONG).show();}
    private void clearTimeout(){if(timeout!=null){h.removeCallbacks(timeout);timeout=null;}}
    private void timeout(long delay,Runnable action){clearTimeout();timeout=()->{timeout=null;action.run();};h.postDelayed(timeout,delay);}
    private void next(long token){
        if(token!=generation||parts==null)return;
        clearTimeout();waiting=null;activeUtterance=null;
        if(position>=parts.length){boolean bad=failed;HimeVoice.Completion done=completion;stop();if(done!=null)done.finished(bad);return;}
        Part p=parts[position];
        if(p==null){position++;next(token);return;}
        if(p.asset!=null&&!p.asset.isEmpty()){
            timeout(12000,()->{if(token==generation){clips.stop();fallback(p,token);}});
            clips.playSequence(new String[]{p.asset},bad->{if(token!=generation)return;clearTimeout();if(bad)fallback(p,token);else{position++;next(token);}});
        }else fallback(p,token);
    }
    private void fallback(Part p,long token){
        if(token!=generation)return;
        if(p.text.isEmpty()){failed=true;position++;next(token);return;}
        init();
        if(!initialized){
            waiting=()->fallback(p,token);
            timeout(6000,()->{if(token==generation){waiting=null;failed=true;position++;next(token);}});
            return;
        }
        clearTimeout();
        if(!ready||tts==null){failed=true;position++;next(token);return;}
        try{
            if(tts.setLanguage(p.language)<0){failed=true;position++;next(token);return;}
            // Prefer installed, offline-capable voice matching the language. Do not speak in a wrong language.
            Set<Voice> available=tts.getVoices();Voice best=null;
            if(available!=null)for(Voice v:available)
                if(v.getLocale().getLanguage().equals(p.language.getLanguage())&&!v.isNetworkConnectionRequired()&&!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                    &&(best==null||(!best.getLocale().equals(p.language)&&v.getLocale().equals(p.language))||v.getLocale().equals(best.getLocale())&&v.getQuality()>best.getQuality()))best=v;
            if(best!=null)tts.setVoice(best);
            Voice selected=tts.getVoice();
            if(selected==null||!selected.getLocale().getLanguage().equals(p.language.getLanguage())||selected.isNetworkConnectionRequired()||selected.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)){
                failed=true;position++;next(token);return;
            }
            String id="hybrid-"+token+"-"+(++utterance);activeUtterance=id;
            int limit=TextToSpeech.getMaxSpeechInputLength();
            if(p.text.length()>limit){
                // Chunk long prose at whitespace when possible (preserve the remaining text).
                int cut=p.text.lastIndexOf(' ',limit-1);if(cut<limit/2)cut=limit-1;
                ArrayList<Part> split=new ArrayList<>(Arrays.asList(parts));split.set(position,say(p.text.substring(0,cut),p.language));split.add(position+1,say(p.text.substring(cut),p.language));parts=split.toArray(new Part[0]);fallback(parts[position],token);return;
            }
            if(tts.speak(p.text,TextToSpeech.QUEUE_FLUSH,null,id)==TextToSpeech.ERROR){spoken(id,true);return;}
            timeout(Math.max(12000,Math.min(180000,4000L+p.text.length()*500L)),()->{if(id.equals(activeUtterance)){tts.stop();spoken(id,true);}});
        }catch(RuntimeException e){failed=true;position++;next(token);}
    }
    private void spoken(String id,boolean bad){
        if(!id.equals(activeUtterance))return;
        activeUtterance=null;clearTimeout();failed|=bad;position++;next(generation);
    }
}

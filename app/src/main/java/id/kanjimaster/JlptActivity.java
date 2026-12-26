package id.kanjimaster;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Offline Phase 9 reference and practice. The legacy Minna manual/voice modes remain intact. */
public final class JlptActivity extends Activity {
    private static final int BG=0xff111820, PANEL=0xff1b2631, BORDER=0xff354653, WHITE=0xfff1f5f9, MUTED=0xffb5c1cd, GREEN=0xff8be0bc, RED=0xffff9292;
    private static final int BATCH=25;
    private static final String[] LEVELS={"N5","N4","N3","N2","N1"};
    private static final int[] KANJI={84,169,387,398,1345}, VOCAB={674,630,1658,1776,3070};
    private LinearLayout root;
    private ScrollView scroll;
    private SharedPreferences prefs;
    private String screen="home",level="N5",kind="kanji";
    private JSONArray rows;
    private final java.util.Map<String,String[]> indexedAudio=new java.util.HashMap<>();
    private int groupStart, groupEnd, itemIndex;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ArrayList<JSONObject> queue=new ArrayList<>();
    private int index,right,lives,wrong;
    private boolean revealed,locked,reverse,shuffle,sessionQuiz;
    private Runnable pending;
    private HybridVoice hime;
    private final java.util.IdentityHashMap<JSONObject,JSONObject> questionRows=new java.util.IdentityHashMap<>();

    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("jlpt_phase9_progress",MODE_PRIVATE);hime=new HybridVoice(this);home();
    }
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(14));d.setStroke(dp(1),BORDER);return d;}
    private void cancelNext(){if(pending!=null){handler.removeCallbacks(pending);pending=null;}}
    private void page(String name,String title,String subtitle){
        cancelNext();hime.stop();screen=name;
        scroll=new ScrollView(this);scroll.setBackgroundColor(BG);scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(16),dp(20),dp(24));scroll.addView(root);
        setContentView(scroll);scroll.requestApplyInsets();
        button("‹ Kembali",()->onBackPressed());
        text(root,title,28,WHITE,true);if(!subtitle.isEmpty())text(root,subtitle,14,MUTED,false);gap(15);
    }
    private TextView text(LinearLayout dst,String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(RubyText.render(value,RubySettings.enabled(this)));t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);dst.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
    }
    private void gap(int n){root.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    private Button button(String label,Runnable run){
        Button b=new Button(this);b.setText(RubyText.render(label,RubySettings.enabled(this)));b.setAllCaps(false);b.setTextSize(15);b.setTextColor(WHITE);b.setMinHeight(dp(48));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setBackground(shape(PANEL));
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(10);root.addView(b,l);b.setOnClickListener(v->run.run());return b;
    }
    private void card(String title,String detail,Runnable run){
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(16),dp(14),dp(16),dp(14));tile.setBackground(shape(PANEL));
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(10);root.addView(tile,l);text(tile,title,20,WHITE,true);
        if(!detail.isEmpty())text(tile,detail,14,MUTED,false);
        if(run!=null){tile.setClickable(true);tile.setFocusable(true);tile.setOnClickListener(v->run.run());}
    }
    private void home(){
        page("home","Kanji & Kosakata","Pilih referensi belajar.");
        card("Minna no Nihongo I & II","Bab 1–50 · database awal, mode manual dan suara Zeta",()->startActivity(new Intent(this,MainActivity.class)));
        gap(6);text(root,"JLPT",20,GREEN,true);
        for(int i=0;i<LEVELS.length;i++){
            final String lv=LEVELS[i];
            card(lv,KANJI[i]+" kanji · "+VOCAB[i]+" kosakata"+(i>=3?" · sebagian draft":""),()->chooseKind(lv));
        }
    }
    private boolean higher(){return level.equals("N2")||level.equals("N1");}
    private void chooseKind(String lv){
        level=lv;
        page("level","JLPT "+level,higher()?"Arti kanji masih draf. Kosakata memakai terjemahan Inggris.":"Pilih materi dan cara menjawab.");
        modes("Kanji 漢字","kanji");
        modes("Kosakata 語彙","vocab");
        text(root,"Mode Voice memakai mikrofon untuk menjawab. Reveal membacakan jawaban dengan Zeta atau TTS Android.",14,MUTED,false);
    }
    private void modes(String title,String selected){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
        panel.setPadding(dp(14),dp(16),dp(14),dp(14));panel.setBackground(shape(PANEL));
        root.addView(panel,new LinearLayout.LayoutParams(-1,-2));
        text(panel,title,21,WHITE,true);
        LinearLayout row=new LinearLayout(this);
        panel.addView(row,new LinearLayout.LayoutParams(-1,-2));
        for(int n=0;n<2;n++){
            boolean mic=n==1;
            Button b=new Button(this);b.setAllCaps(false);b.setTextSize(15);b.setTextColor(mic?GREEN:WHITE);
            b.setBackground(shape(mic?0xff203c39:0xff263544));
            b.setText(mic?"Mode Voice":"Mode Manual");
            b.setContentDescription(title+" "+b.getText());
            android.graphics.drawable.Drawable icon=getDrawable(mic?android.R.drawable.ic_btn_speak_now:android.R.drawable.ic_menu_edit).mutate();
            icon.setTint(mic?GREEN:WHITE);icon.setBounds(0,0,dp(26),dp(26));
            b.setCompoundDrawables(null,icon,null,null);b.setCompoundDrawablePadding(dp(8));
            b.setPadding(dp(3),dp(16),dp(3),dp(16));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.topMargin=dp(14);lp.leftMargin=mic?dp(5):0;lp.rightMargin=mic?0:dp(5);row.addView(b,lp);
            b.setOnClickListener(v->{
                if(mic)startActivity(new Intent(this,MainActivity.class).putExtra("jlpt",level).putExtra("kind",selected));
                else open(selected);
            });
        }
        gap(16);
    }
    private void open(String selected){
        kind=selected;
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open("curriculum/"+kind+"/"+level+".json"),StandardCharsets.UTF_8))){
            StringBuilder data=new StringBuilder();String line;while((line=reader.readLine())!=null)data.append(line);rows=new JSONArray(data.toString());loadAudioIndex();groups();
        }catch(Exception e){rows=null;new AlertDialog.Builder(this).setTitle("Materi tidak dapat dibuka").setMessage("Periksa paket aplikasi.").setPositiveButton("Kembali",(d,w)->chooseKind(level)).show();}
    }
    private String key(){return level+":"+kind+":"+groupStart;}
    private void groups(){
        page("groups","JLPT "+level+" · "+(kind.equals("kanji")?"Kanji":"Kosakata"),rows.length()+" entri · 25 entri per kelompok");
        if(higher())text(root,kind.equals("vocab")?"Referensi EN, belum diterjemahkan ke Indonesia.":"Draft arti kanji, belum ditinjau penuh.",14,RED,true);
        for(int i=0;i<rows.length();i+=BATCH){
            final int start=i,end=Math.min(rows.length(),i+BATCH);
            String label="Kelompok "+(i/BATCH+1)+" · "+(i+1)+"–"+end;
            String status=prefs.contains(level+":"+kind+":"+start+":best")?"Nilai terbaik: "+prefs.getInt(level+":"+kind+":"+start+":best",0)+"%":"";
            card(label,status,()->{groupStart=start;groupEnd=end;group();});
        }
    }
    private void group(){
        page("group","JLPT "+level+" · Kelompok "+(groupStart/BATCH+1),"Entri "+(groupStart+1)+"–"+groupEnd+(higher()?" · draft/referensi":""));
        if(kind.equals("kanji")){
            CheckBox option=new CheckBox(this);option.setText("Acak soal sebelum mulai");option.setTextColor(WHITE);option.setChecked(shuffle);root.addView(option);option.setOnCheckedChangeListener((b,v)->shuffle=v);
            button("Latihan kanji",()->startQuiz());
        } else {
            button(higher()?"Kartu Jepang → Inggris":"Kartu Jepang → Indonesia",()->startCards(false));
            button(higher()?"Kartu Inggris → Jepang":"Kartu Indonesia → Jepang",()->startCards(true));
        }
        gap(12);
        for(int i=groupStart;i<groupEnd;i++){
            final int n=i;JSONObject r=rows.optJSONObject(i);
            card(r.optString(kind.equals("kanji")?"character":"word"),kind.equals("kanji")?r.optString("meaning_id"):r.optString("reading")+" · "+gloss(r),()->detail(n));
        }
    }
    private String join(JSONArray items,String sep){
        if(items==null)return "";ArrayList<String> l=new ArrayList<>();
        for(int i=0;i<items.length();i++){String s=items.optString(i);if(!s.isEmpty())l.add(s);}
        return android.text.TextUtils.join(sep,l);
    }
    private String gloss(JSONObject r){String id=r.optString("meaning_id");return !id.isEmpty()?id:join(r.optJSONArray("meanings"),"; ")+" (EN)";}
    private String exampleReading(JSONObject e){
        String raw=e.optString("furigana");
        return raw.isEmpty()?e.optString("ja"):raw.replaceAll("\\{([^|{}]+)\\|([^{}]+)\\}", "$1（$2）");
    }
    private void detail(int n){
        itemIndex=n;JSONObject r=rows.optJSONObject(n);boolean kanji=kind.equals("kanji");
        page("detail",r.optString(kanji?"character":"word"),level+" · "+(n+1)+"/"+rows.length());
        if(kanji){
            card("Arti",r.optString("meaning_id")+(higher()?" · draft":""));
            card("On'yomi",join(r.optJSONArray("onyomi"),"、"));
            card("Kun'yomi",join(r.optJSONArray("kunyomi"),"、"));
            audioButtons(r);
            card("Goresan / radikal",r.optString("strokes")+" · "+r.optString("radical"));
            JSONArray examples=r.optJSONArray("example_entries");
            if(examples!=null&&examples.length()>0){text(root,"Contoh kosakata",19,GREEN,true);for(int i=0;i<examples.length();i++){JSONObject e=examples.optJSONObject(i);card(e.optString("word")+" · "+e.optString("reading"),e.optString("meaning_id"));button("Dengarkan contoh",()->hime.play(parts(e)));}}
            else if(r.optJSONArray("example_words")!=null)card("Contoh kata (referensi)",join(r.optJSONArray("example_words"),"、"));
        } else {
            card("Bacaan",r.optString("reading")+" · "+r.optString("romaji"));
            card(higher()?"Arti sumber (Inggris)":"Arti Indonesia",gloss(r));
            audioButtons(r);
            JSONArray examples=r.optJSONArray("examples_bilingual");
            if(examples!=null&&examples.length()>0){
                text(root,"Contoh bilingual",19,GREEN,true);
                for(int i=0;i<examples.length();i++){JSONObject e=examples.optJSONObject(i);card(exampleReading(e),e.optString("meaning_id"));button("Dengarkan contoh",()->hime.play(HybridVoice.say(e.optString("ja"),HybridVoice.JA),HybridVoice.say(e.optString("meaning_id"),HybridVoice.ID)));}
            }
            JSONArray source=r.optJSONArray("examples");
            if(source!=null&&source.length()>0){
                text(root,"Contoh referensi Jepang–Inggris",17,MUTED,true);
                for(int i=0;i<source.length();i++){JSONObject e=source.optJSONObject(i);card(exampleReading(e),e.optString("en"));button("Dengarkan contoh",()->hime.play(HybridVoice.say(e.optString("ja"),HybridVoice.JA),HybridVoice.say(e.optString("en"),HybridVoice.EN)));}
            }
        }
        gap(10);
        if(n>groupStart)button("‹ Entri sebelumnya",()->detail(n-1));
        if(n+1<groupEnd)button("Entri berikutnya ›",()->detail(n+1));
        button("Kembali ke kelompok",()->group());
    }
    private void card(String title,String detail){card(title,detail,null);}
    private void loadAudioIndex() throws java.io.IOException{
        indexedAudio.clear();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open("curriculum/"+kind+"/"+level+".tsv"),StandardCharsets.UTF_8))){
            String line;int n=0;
            while((line=reader.readLine())!=null){
                String[] q=line.split("\\t",-1);
                if(q.length!=6||n>=rows.length())throw new java.io.IOException("Invalid audio index");
                indexedAudio.put(rows.optJSONObject(n++).optString("id"),q);
            }
            if(n!=rows.length())throw new java.io.IOException("Incomplete audio index");
        }
    }
    private HybridVoice.Part[] parts(JSONObject r){
        ArrayList<HybridVoice.Part> result=new ArrayList<>();
        String reading=r.optString("reading"),word=r.optString("word");
        String meaning=r.optString("meaning_id");
        String[] indexed=indexedAudio.get(r.optString("id"));
        if(indexed!=null){
            HybridVoice.Part[] head=HybridVoice.word(indexed,indexed[3],indexed[4]);result.add(head[0]);
            if(r.has("character"))for(String k:indexed[5].split("、"))if(!k.equals(indexed[1])&&!k.isEmpty())result.add(HybridVoice.say(k,HybridVoice.JA));
            result.add(head[1]);return result.toArray(new HybridVoice.Part[0]);
        }
        if(r.has("character")){
            String readings=join(r.optJSONArray("onyomi"),"、")+"、"+join(r.optJSONArray("kunyomi"),"、");
            result.add(HybridVoice.say(readings.replace("-","").replace(".",""),HybridVoice.JA));
        }else{
            String[] q={word,reading,meaning};
            String jp=r.optString("audio_ja",ZetaVocabulary.path(q));
            result.add(HybridVoice.part(jp,reading,HybridVoice.JA));
        }
        if(!meaning.isEmpty())result.add(HybridVoice.part(r.optString("audio_id",ZetaVocabulary.meaningPath(new String[]{word,reading,meaning})),meaning,HybridVoice.ID));
        else result.add(HybridVoice.say(join(r.optJSONArray("meanings"),"; "),HybridVoice.EN));
        return result.toArray(new HybridVoice.Part[0]);
    }
    private void audioButtons(JSONObject r){
        HybridVoice.Part[] audio=parts(r);
        button("Dengarkan bacaan Jepang",()->hime.play(java.util.Arrays.copyOf(audio,audio.length-1)));
        button(r.optString("meaning_id").isEmpty()?"Dengarkan arti Inggris":"Dengarkan arti Indonesia",()->hime.play(audio[audio.length-1]));
        button("Dengarkan bacaan + arti",()->hime.play(audio));
    }
    private void progress(String detail){
        text(root,(index+1)+"/"+queue.size()+" · Benar "+right+" · "+detail,15,GREEN,true);
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(queue.size());bar.setProgress(index);bar.setProgressTintList(ColorStateList.valueOf(GREEN));root.addView(bar,new LinearLayout.LayoutParams(-1,dp(7)));gap(14);
    }
    private void startCards(boolean reversed){
        queue.clear();for(int i=groupStart;i<groupEnd;i++){JSONObject r=rows.optJSONObject(i);if(!gloss(r).isEmpty())queue.add(r);}
        if(queue.isEmpty())return;reverse=reversed;sessionQuiz=false;index=right=0;revealed=false;flash();
    }
    private void flash(){
        if(index>=queue.size()){result();return;}
        JSONObject r=queue.get(index);page("flash","Kartu hafalan JLPT "+level,"Nilai berdasarkan ingatanmu sendiri.");String lang=higher()?"Inggris":"Indonesia";progress(reverse?lang+" → Jepang":"Jepang → "+lang);
        card(reverse?gloss(r):r.optString("word"),"");
        if(!revealed){button("Tampilkan jawaban",()->{revealed=true;flash();hime.play(parts(r));});button("Lewati",()->{index++;revealed=false;flash();});return;}
        card(reverse?r.optString("word")+" · "+r.optString("reading"):gloss(r),r.optString("reading")+" · "+r.optString("romaji"));
        button("Aku ingat",()->{right++;index++;revealed=false;flash();});
        button("Belum ingat",()->{index++;revealed=false;flash();});
    }
    private void startQuiz(){
        queue.clear();questionRows.clear();
        for(int i=groupStart;i<groupEnd;i++){JSONObject r=rows.optJSONObject(i);JSONArray questions=r.optJSONArray("questions");if(questions!=null)for(int j=0;j<questions.length();j++){JSONObject q=questions.optJSONObject(j);queue.add(q);questionRows.put(q,r);}}
        if(queue.isEmpty())return;if(shuffle)Collections.shuffle(queue);sessionQuiz=true;index=right=wrong=0;lives=6;locked=false;quiz();
    }
    private String heartLabel(){return (lives/2)+(lives%2==1?",5":"")+"/3";}
    private void quiz(){
        if(index>=queue.size()||lives<=0){result();return;}
        JSONObject q=queue.get(index);page("quiz","Latihan Kanji "+level,"3 nyawa · Reveal −½ nyawa · 3 kesalahan −1 nyawa");progress("Nyawa "+heartLabel());
        card(q.optString("question"),"");
        int answer=q.optInt("answer",-1);JSONArray opts=q.optJSONArray("options");ArrayList<Integer> order=new ArrayList<>();
        if(opts==null||answer<0||answer>=opts.length()){index++;wrong=0;quiz();return;}
        for(int i=0;i<opts.length();i++)order.add(i);if(shuffle)Collections.shuffle(order);
        ArrayList<Button> buttons=new ArrayList<>();TextView status=new TextView(this);status.setTextColor(MUTED);status.setTextSize(14);
        for(int i:order){Button b=button(opts.optString(i),()->{
            if(locked)return;
            if(i==answer){right++;showCorrection(q,"Benar!",GREEN,buttons,status);}
            else {wrong++;if(wrong>=3){lives=Math.max(0,lives-2);showCorrection(q,"Kesempatan habis",RED,buttons,status);}else status.setText("Belum tepat · "+(3-wrong)+" kesempatan tersisa");}
        });buttons.add(b);}
        root.addView(status);
        buttons.add(button("Reveal",()->{if(locked)return;lives=Math.max(0,lives-1);showCorrection(q,"Jawaban dibuka (−½ nyawa)",MUTED,buttons,status);}));
        buttons.add(button("Skip",()->{if(locked)return;index++;wrong=0;quiz();}));
    }
    private void showCorrection(JSONObject q,String message,int color,List<Button> controls,TextView status){
        if(locked)return;locked=true;for(Button b:controls)b.setEnabled(false);
        status.setText(message+" · Nyawa "+heartLabel());status.setTextColor(color);
        card("Jawaban: "+q.optJSONArray("options").optString(q.optInt("answer")),q.optString("explanation"));
        scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
        if(color==GREEN){scheduleNext();return;}
        JSONObject row=questionRows.get(q);
        if(row==null){scheduleNext();return;}
        HybridVoice.Part[] answer=parts(row);
        ArrayList<HybridVoice.Part> spoken=new ArrayList<>();spoken.add(HybridVoice.part("hime/reactions/reveal_01.m4a","正解は",HybridVoice.JA));java.util.Collections.addAll(spoken,answer);
        hime.play(spoken.toArray(new HybridVoice.Part[0]),failed->{if(failed)hime.warn();if(screen.equals("quiz")&&locked)scheduleNext();});
    }
    private void scheduleNext(){
        cancelNext();pending=()->{pending=null;if(!screen.equals("quiz")||!locked)return;locked=false;wrong=0;index++;quiz();};handler.postDelayed(pending,3200);
    }
    private void result(){
        int pct=queue.isEmpty()?0:(int)(100L*right/queue.size());
        prefs.edit().putInt(key()+":best",Math.max(prefs.getInt(key()+":best",0),pct)).apply();
        page("result",sessionQuiz?(pct>=80?"LULUS":"TIDAK LULUS"):"Kartu hafalan selesai",right+" benar dari "+queue.size());
        TextView v=text(root,pct+"%",56,pct>=80?GREEN:RED,true);v.setGravity(Gravity.CENTER);
        if(sessionQuiz)text(root,"Nyawa "+heartLabel()+" · Lulus minimal 80%",16,MUTED,false);
        button("Ulangi",()->{if(sessionQuiz)startQuiz();else startCards(reverse);});button("Kembali ke kelompok",()->group());
    }
    @Override public void onBackPressed(){
        switch(screen){
            case "home":finish();break;
            case "level":home();break;
            case "groups":chooseKind(level);break;
            case "group":groups();break;
            case "detail":case "result":group();break;
            case "quiz":case "flash":
                cancelNext();
                new AlertDialog.Builder(this).setTitle("Keluar dari latihan?").setMessage("Sesi ini belum selesai.")
                    .setPositiveButton("Keluar",(d,w)->{locked=false;group();})
                    .setNegativeButton("Lanjut",(d,w)->{if(screen.equals("quiz")&&locked)scheduleNext();})
                    .setOnCancelListener(d->{if(screen.equals("quiz")&&locked)scheduleNext();}).show();break;
            default:home();
        }
    }
    @Override protected void onPause(){super.onPause();cancelNext();hime.stop();}
    @Override protected void onResume(){super.onResume();if(screen.equals("quiz")&&locked)scheduleNext();}
    @Override protected void onDestroy(){cancelNext();if(hime!=null)hime.close();super.onDestroy();}
}

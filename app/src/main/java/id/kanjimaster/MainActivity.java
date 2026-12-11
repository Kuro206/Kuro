package id.kanjimaster;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final int MANUAL_SPEECH=10, AUDIO_PERMISSION=11;
    private static final int WHITE=Color.WHITE, GREEN=0xff83db97, RED=0xffff8080;
    final ArrayList<ArrayList<String[]>> chapters=new ArrayList<>();
    ArrayList<String[]> deck;
    int b,i,wrong,score;
    boolean locked,done,ready,lastCorrect,voiceMode,foreground,waitingPermission;
    boolean listening, speaking;
    int recognitionFailures, speechToken;
    TextView word,status,progress,answer,voiceWord;
    EditText input;
    Button mic,check,next,audio;
    Spinner spinner;
    CheckBox shuffle,auto;
    FrameLayout container,voicePanel;
    ScrollView scroll;
    TextToSpeech tts;
    SpeechRecognizer recognizer;
    final Handler h=new Handler(Looper.getMainLooper());
    Runnable pending, voiceTask, speechTimeout;
    SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences("progress",0);
        try (BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("words.txt"),"UTF-8"))) {
            String l;
            while((l=r.readLine())!=null) {
                ArrayList<String[]> d=new ArrayList<>();
                for(String x:l.split(";")) {
                    String[] parts=x.split("\\|");
                    if(parts.length>=3) d.add(parts);
                }
                if(!d.isEmpty()) chapters.add(d);
            }
        } catch(Exception e) {throw new RuntimeException(e);}
        if(chapters.isEmpty()) {toast("Tidak ada soal."); finish(); return;}

        container=new FrameLayout(this);
        container.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        scroll=new ScrollView(this);
        container.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12),dp(8),dp(12),dp(24));
        scroll.addView(root);
        TextView title=new TextView(this);
        title.setText("Kuro study"); title.setTextSize(24); root.addView(title);
        spinner=new Spinner(this);
        ArrayList<String> labels=new ArrayList<>();
        for(int j=0;j<chapters.size();j++) labels.add("Bab "+(j+1));
        spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));
        root.addView(spinner);
        button(root,"Mode suara otomatis",v->requestVoiceMode());
        progress=new TextView(this); root.addView(progress);
        word=new TextView(this); word.setTextSize(52); word.setGravity(Gravity.CENTER);
        root.addView(word,new LinearLayout.LayoutParams(-1,dp(100)));
        status=new TextView(this); root.addView(status);
        answer=new TextView(this); answer.setTextSize(22); root.addView(answer);
        mic=button(root,"Jawab dengan suara",v->listen());
        input=new EditText(this); input.setHint("Ketik hiragana"); input.setSingleLine(true); root.addView(input);
        check=button(root,"Cek jawaban",v->{if(input.length()>0) judge(Arrays.asList(input.getText().toString()),false);});
        audio=button(root,"Dengarkan jawaban",v->{if(ready&&!done) tts.speak(deck.get(i)[1],TextToSpeech.QUEUE_FLUSH,null,"manual-answer");});
        next=button(root,"Lewati",v->{if(locked||done) advance(); else {wrong=3;lastCorrect=false;reveal("Jawaban yang benar");}});
        shuffle=new CheckBox(this); shuffle.setText("Acak soal"); root.addView(shuffle);
        auto=new CheckBox(this); auto.setText("Lanjut bab otomatis"); auto.setChecked(true); root.addView(auto);
        button(root,"Ulangi bab",v->start(b,false));

        voicePanel=new FrameLayout(this); voicePanel.setBackgroundColor(0xff161616);
        voiceWord=new TextView(this); voiceWord.setGravity(Gravity.CENTER);
        voiceWord.setTextColor(WHITE); voiceWord.setTextSize(76);
        voiceWord.setPadding(dp(12),dp(12),dp(12),dp(12)); voiceWord.setMaxLines(2);
        if(Build.VERSION.SDK_INT>=26) voiceWord.setAutoSizeTextTypeUniformWithConfiguration(28,76,2,TypedValue.COMPLEX_UNIT_SP);
        voicePanel.addView(voiceWord,new FrameLayout.LayoutParams(-1,-1));
        voicePanel.setVisibility(View.GONE);
        container.addView(voicePanel,new FrameLayout.LayoutParams(-1,-1));
        setContentView(container);
        container.requestApplyInsets();

        tts=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS&&tts!=null) ready=tts.setLanguage(Locale.JAPAN)>=0;});
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
            @Override public void onStart(String id){}
            @Override public void onDone(String id){h.post(()->finishCorrection(id));}
            @Override public void onError(String id){h.post(()->finishCorrection(id));}
        });
        b=Math.min(chapters.size()-1,Math.max(0,prefs.getInt("chapter",0)));
        spinner.setSelection(b);
        start(b,true);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(pos!=b&&!voiceMode) start(pos,false);}
        });
        shuffle.setOnCheckedChangeListener((v,c)->start(b,false));
    }

    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    Button button(LinearLayout r,String s,View.OnClickListener l){
        Button x=new Button(this); x.setText(s); x.setOnClickListener(l); r.addView(x); return x;
    }
    void cancel(){if(pending!=null) h.removeCallbacks(pending); pending=null;}
    void later(Runnable action,long delay){cancel();pending=()->{pending=null;action.run();};h.postDelayed(pending,delay);}
    void clearVoiceTask(){if(voiceTask!=null) h.removeCallbacks(voiceTask); voiceTask=null;}
    void start(int n,boolean restore){
        cancel();clearVoiceTask();b=n;deck=new ArrayList<>(chapters.get(b));
        if(shuffle.isChecked()) Collections.shuffle(deck);
        i=restore?Math.min(deck.size()-1,Math.max(0,prefs.getInt("index",0))):0;
        score=restore?prefs.getInt("score",0):0;
        wrong=0;locked=done=lastCorrect=false;render();
        if(voiceMode) scheduleListen(600);
    }
    void save(){
        if(!shuffle.isChecked()) prefs.edit().putInt("chapter",b).putInt("index",Math.min(i,deck.size()-1)).putInt("score",score).apply();
    }
    void render(){
        save();
        progress.setText("Bab "+(b+1)+" • "+(done?"Selesai":(i+1)+" / "+deck.size())+" • Benar: "+score);
        String text=done?"終了":deck.get(i)[0];
        word.setText(text); voiceWord.setText(text); voiceWord.setTextColor(WHITE);
        status.setText(done?"Nilai: "+(100*score/deck.size())+"%":"Sisa kesempatan: "+(3-wrong));
        answer.setText("");input.setText("");
        mic.setEnabled(!done);check.setEnabled(!done);audio.setEnabled(false);next.setText(done?"Bab berikutnya":"Lewati");
    }
    void advance(){
        cancel();clearVoiceTask();
        if(done){
            int n=(b+1)%chapters.size(); start(n,false);spinner.setSelection(n);return;
        }
        i++;wrong=0;locked=lastCorrect=false;done=i>=deck.size();render();
        if(done){
            if(auto.isChecked()&&b<chapters.size()-1) later(()->advance(),voiceMode?700:1800);
            else if(voiceMode) {int points=100*score/deck.size();exitVoiceMode();toast("Bab selesai. Nilai: "+points+"%");}
        } else if(voiceMode) scheduleListen(450);
    }
    String norm(String s){
        if(s==null) return "";
        StringBuilder out=new StringBuilder();
        for(char c:java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).toCharArray()){
            if(c>=0x30a1&&c<=0x30f6)c-=96;
            if(!Character.isWhitespace(c)&&"。、！？,.!?".indexOf(c)<0)out.append(c);
        }
        return out.toString();
    }
    void judge(List<String> values,boolean voice){
        if(done||locked||values==null||values.isEmpty())return;
        String[] q=deck.get(i);
        for(String v:values) {
            if(norm(v).equals(norm(q[1]))||(voice&&norm(v).equals(norm(q[0])))){
                score++;lastCorrect=true;reveal("Benar!");
                if(voiceMode) voiceWord.setTextColor(GREEN);
                later(()->advance(),900);return;
            }
        }
        wrong++;lastCorrect=false;
        if(wrong>=3){
            reveal("Kesempatan habis");
            if(voiceMode){voiceWord.setTextColor(RED);speakCorrection();}
        } else {
            status.setText("Terdeteksi: "+values.get(0)+" • Sisa kesempatan: "+(3-wrong));
            if(voiceMode){voiceWord.setTextColor(RED);scheduleListen(850);}
        }
        input.setText("");
    }
    void reveal(String s){
        locked=true;status.setText(s);String[] q=deck.get(i);
        answer.setText(q[1]+" — "+q[2]);mic.setEnabled(false);check.setEnabled(false);
        audio.setEnabled(true);next.setText("Lanjut");
    }

    Intent recognitionIntent(){
        Intent x=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        x.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        x.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ja-JP");
        x.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5);
        x.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);
        return x;
    }
    void listen(){
        if(done||locked||voiceMode)return;
        try{startActivityForResult(recognitionIntent(),MANUAL_SPEECH);}
        catch(Exception e){status.setText("Pengenalan suara tidak tersedia. Gunakan teks.");}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==MANUAL_SPEECH&&result==RESULT_OK&&data!=null&&!voiceMode)judge(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS),true);
    }

    void requestVoiceMode(){
        if(voiceMode||waitingPermission)return;
        if(!SpeechRecognizer.isRecognitionAvailable(this)){toast("Pengenalan suara Android tidak tersedia.");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            waitingPermission=true;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},AUDIO_PERMISSION);
        } else enterVoiceMode();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==AUDIO_PERMISSION){
            waitingPermission=false;
            if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)enterVoiceMode();
            else toast("Izinkan mikrofon untuk mode suara otomatis.");
        }
    }
    void enterVoiceMode(){
        if(voiceMode||isFinishing()||deck==null)return;
        cancel();recognitionFailures=0;voiceMode=true;
        if(tts!=null)tts.stop();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        input.clearFocus();
        scroll.setVisibility(View.GONE);voicePanel.setVisibility(View.VISIBLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        resumeVoice();
    }
    void resumeVoice(){
        if(!voiceMode||!foreground)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){voiceError("Izin mikrofon tidak tersedia.");return;}
        if(done){
            if(auto.isChecked()&&b<chapters.size()-1)later(()->advance(),500);
            else{exitVoiceMode();toast("Bab selesai. Pilih bab atau ulangi bab.");}
        }else if(locked){
            if(lastCorrect)later(()->advance(),500);
            else speakCorrection();
        }else scheduleListen(650);
    }
    void exitVoiceMode(){
        if(!voiceMode)return;
        voiceMode=false;cancel();clearVoiceTask();releaseRecognizer();stopCorrection();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        voicePanel.setVisibility(View.GONE);scroll.setVisibility(View.VISIBLE);
    }
    void voiceError(String message){exitVoiceMode();toast(message);}
    void scheduleListen(long delay){
        clearVoiceTask();
        if(!voiceMode||!foreground||done||locked||speaking)return;
        voiceTask=()->{voiceTask=null;startAutoListening();};
        h.postDelayed(voiceTask,delay);
    }
    boolean isCurrent(SpeechRecognizer session){
        return voiceMode&&foreground&&recognizer==session&&!done&&!locked;
    }
    void releaseRecognizer(){
        SpeechRecognizer old=recognizer;recognizer=null;listening=false;
        if(old!=null){try{old.cancel();}catch(Exception ignored){}try{old.destroy();}catch(Exception ignored){}}
    }
    void startAutoListening(){
        if(!voiceMode||!foreground||done||locked||speaking||listening)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){voiceError("Izin mikrofon tidak tersedia.");return;}
        try {
            if(recognizer==null){
                final SpeechRecognizer session=SpeechRecognizer.createSpeechRecognizer(this);
                recognizer=session;
                session.setRecognitionListener(new RecognitionListener(){
                    public void onReadyForSpeech(Bundle params){if(isCurrent(session))voiceWord.setTextColor(WHITE);}
                    public void onBeginningOfSpeech(){}
                    public void onRmsChanged(float rmsdB){}
                    public void onBufferReceived(byte[] buffer){}
                    public void onEndOfSpeech(){}
                    public void onPartialResults(Bundle results){}
                    public void onEvent(int eventType,Bundle params){}
                    public void onResults(Bundle results){
                        if(!isCurrent(session))return;
                        listening=false;
                        ArrayList<String> values=results==null?null:results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if(values==null||values.isEmpty()){retryRecognition(SpeechRecognizer.ERROR_NO_MATCH);return;}
                        recognitionFailures=0;judge(values,true);
                    }
                    public void onError(int error){
                        if(!isCurrent(session))return;
                        listening=false;retryRecognition(error);
                    }
                });
            }
            voiceWord.setTextColor(WHITE);
            listening=true;
            recognizer.startListening(recognitionIntent());
        }catch(Exception e){voiceError("Gagal memulai mikrofon. Coba mode biasa.");}
    }
    void retryRecognition(int error){
        if(!voiceMode||!foreground)return;
        if(error==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS||error==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||error==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE){
            voiceError("Periksa izin mikrofon dan bahasa Jepang pada layanan suara Android.");return;
        }
        if(++recognitionFailures>=8){
            voiceError("Suara belum berhasil dikenali. Buka lagi mode otomatis untuk mencoba.");return;
        }
        if(error!=SpeechRecognizer.ERROR_NO_MATCH&&error!=SpeechRecognizer.ERROR_SPEECH_TIMEOUT)releaseRecognizer();
        // Silence or a service error is not an incorrect study answer.
        long delay=(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT)?900:Math.min(8000,1500L*recognitionFailures);
        scheduleListen(delay);
    }
    void speakCorrection(){
        if(!voiceMode||!foreground||done||!locked)return;
        clearVoiceTask();cancel();
        if(speaking)return;
        String reading=deck.get(i)[1];
        if(!ready){toast("Jawaban: "+reading);later(()->advance(),2200);return;}
        speaking=true;
        String id="auto-"+(++speechToken);
        int result=tts.speak(reading,TextToSpeech.QUEUE_FLUSH,null,id);
        if(result==TextToSpeech.ERROR){
            speaking=false;toast("Jawaban: "+reading);later(()->advance(),2200);return;
        }
        speechTimeout=()->{speechTimeout=null;if(speaking){tts.stop();finishCorrection(id);}};
        h.postDelayed(speechTimeout,12000);
    }
    void finishCorrection(String id){
        if(!voiceMode||!foreground||!speaking||!id.equals("auto-"+speechToken))return;
        speaking=false;
        if(speechTimeout!=null){h.removeCallbacks(speechTimeout);speechTimeout=null;}
        later(()->advance(),700);
    }
    void stopCorrection(){
        speaking=false;speechToken++;
        if(speechTimeout!=null){h.removeCallbacks(speechTimeout);speechTimeout=null;}
        if(tts!=null)tts.stop();
    }
    @Override protected void onResume(){
        super.onResume();foreground=true;
        if(voiceMode)resumeVoice();
    }
    @Override protected void onPause(){
        foreground=false;
        if(voiceMode){cancel();clearVoiceTask();releaseRecognizer();stopCorrection();}
        super.onPause();
    }
    @Override public void onBackPressed(){
        if(voiceMode){exitVoiceMode();return;}
        super.onBackPressed();
    }
    @Override protected void onDestroy(){
        foreground=false;cancel();clearVoiceTask();releaseRecognizer();stopCorrection();
        if(tts!=null)tts.shutdown();
        super.onDestroy();
    }
}

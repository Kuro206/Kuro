package id.kanjimaster;

import android.Manifest;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    private static final int WHITE=Color.WHITE, GREEN=0xff64e58b, RED=0xffff6262;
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
    ScrollView homePanel,configPanel;
    int page=0; // 0 home, 1 ordinary, 2 automatic settings, 3 automatic practice
    Spinner orderChoice,fromChoice,toChoice,countChoice;
    LinearLayout rangeRow;
    TextView fromLabel,toLabel,availableLabel;
    CheckBox repeatChoice;
    boolean repeatWrong;
    ArrayList<String[]> normalDeck;
    int normalB,normalI,normalWrong,normalScore;
    boolean normalLocked,normalDone,normalCorrect;
    String normalStatus,normalAnswer,normalInput;
    int initialCount,attempted,firstTryScore;
    final HashSet<String> firstSeen=new HashSet<>();
    final HashMap<String,Integer> repeatCounts=new HashMap<>();
    ToneGenerator tones;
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
        container.setBackgroundColor(0xff202020);
        try{tones=new ToneGenerator(AudioManager.STREAM_MUSIC,55);}catch(RuntimeException ignored){}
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
        buildHome();
        buildVoiceSettings(labels);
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
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(pos!=b&&page==1) start(pos,false);}
        });
        shuffle.setOnCheckedChangeListener((v,c)->{if(page==1)start(b,false);});
        showPage(0);
    }

    private TextView text(LinearLayout root,String s,int size,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size);t.setTextColor(WHITE);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); root.addView(t);return t;
    }
    private GradientDrawable bg(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private LinearLayout panelRoot(ScrollView panel,int padding){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(padding),dp(22),dp(padding),dp(30));panel.setFillViewport(true);
        panel.addView(root,new ScrollView.LayoutParams(-1,-2));container.addView(panel,new FrameLayout.LayoutParams(-1,-1));return root;
    }
    private void space(LinearLayout root,int n){View v=new View(this);root.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private void modeCard(LinearLayout root,String title,String description,Runnable click){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18),dp(19),dp(18),dp(19));card.setBackground(bg(0xff2c2c2c,15,0xff505050));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(14);root.addView(card,p);
        text(card,title+"   ›",19,true);
        TextView detail=text(card,description,14,false);detail.setTextColor(0xffbdbdbd);detail.setPadding(0,dp(7),0,0);
        card.setClickable(true);card.setFocusable(true);card.setContentDescription(title+". "+description);card.setOnClickListener(v->click.run());
    }
    private void buildHome(){
        homePanel=new ScrollView(this);LinearLayout root=panelRoot(homePanel,24);
        root.setGravity(Gravity.CENTER_HORIZONTAL);space(root,32);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.ic_kuro);logo.setContentDescription("Logo Kuro");
        root.addView(logo,new LinearLayout.LayoutParams(dp(100),dp(100)));
        TextView title=text(root,"Kuro study",32,true);title.setGravity(Gravity.CENTER);
        TextView sub=text(root,"Pilih mode belajarmu",15,false);sub.setTextColor(0xffbdbdbd);sub.setGravity(Gravity.CENTER);
        space(root,36);
        modeCard(root,"Mode biasa","Belajar kanji dengan mengetik atau menjawab lewat suara.",()->openNormal());
        modeCard(root,"Mode suara otomatis","Fokus pada kanji. Jawab tanpa menyentuh layar.",()->openSettings());
    }
    private Spinner optionSpinner(LinearLayout root,List<String> labels){
        Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);
        root.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));return s;
    }
    private void buildVoiceSettings(ArrayList<String> labels){
        configPanel=new ScrollView(this);LinearLayout root=panelRoot(configPanel,20);
        text(root,"Mode suara otomatis",25,true);text(root,"Pengaturan latihan",15,false);space(root,20);
        text(root,"Urutan soal",15,true);
        orderChoice=optionSpinner(root,Arrays.asList("Berurutan","Acak dalam satu bab","Acak antar bab","Fokus kanji yang sulit"));
        orderChoice.setSelection(2);
        rangeRow=new LinearLayout(this);rangeRow.setOrientation(LinearLayout.HORIZONTAL);root.addView(rangeRow);
        LinearLayout left=new LinearLayout(this);left.setOrientation(1);
        LinearLayout right=new LinearLayout(this);right.setOrientation(1);
        rangeRow.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        rangeRow.addView(right,new LinearLayout.LayoutParams(0,-2,1));
        fromLabel=text(left,"Dari bab",14,true);fromChoice=optionSpinner(left,labels);
        toLabel=text(right,"Sampai bab",14,true);toChoice=optionSpinner(right,labels);
        toChoice.setSelection(Math.min(9,chapters.size()-1));space(root,12);
        text(root,"Jumlah soal",15,true);countChoice=optionSpinner(root,Arrays.asList("10 soal","30 soal","50 soal","Semua soal"));countChoice.setSelection(1);
        availableLabel=text(root,"",13,false);availableLabel.setTextColor(0xffbdbdbd);
        repeatChoice=new CheckBox(this);repeatChoice.setText("Ulangi kanji yang salah");repeatChoice.setChecked(true);root.addView(repeatChoice);
        space(root,20);Button go=button(root,"Mulai belajar",v->requestVoiceMode());
        go.setAllCaps(false);go.setTextSize(17);go.setTextColor(Color.BLACK);go.setBackground(bg(0xffeeeeee,9,0));go.setMinHeight(dp(52));
        space(root,8);button(root,"Kembali ke menu utama",v->showPage(0));
        AdapterView.OnItemSelectedListener update=new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){updateSettings();}
        };
        orderChoice.setOnItemSelectedListener(update);fromChoice.setOnItemSelectedListener(update);
        toChoice.setOnItemSelectedListener(update);countChoice.setOnItemSelectedListener(update);updateSettings();
    }
    private void updateSettings(){
        int order=orderChoice.getSelectedItemPosition(),from=Math.max(0,fromChoice.getSelectedItemPosition());
        rangeRow.setVisibility(order==3?View.GONE:View.VISIBLE);
        fromLabel.setText(order==2?"Dari bab":"Pilih bab");
        View right=(View)toChoice.getParent();right.setVisibility(order==2?View.VISIBLE:View.GONE);
        if(toChoice.getSelectedItemPosition()<from)toChoice.setSelection(from);
        int total=candidates().size();int count=selectedCount(total);
        availableLabel.setText(total+" kosakata tersedia · "+count+" soal awal"+(order==3?" (prioritas riwayat kesalahan)":""));
    }
    private int selectedCount(int total){int c=countChoice.getSelectedItemPosition();return c==3?total:Math.min(total,c==0?10:c==1?30:50);}
    private String key(String[] q){return "weak:"+q[0]+"|"+q[1];}
    private ArrayList<String[]> candidates(){
        int order=orderChoice.getSelectedItemPosition();
        int from=order==3?0:Math.max(0,fromChoice.getSelectedItemPosition());
        int to=order==3?chapters.size()-1:order==2?Math.max(from,toChoice.getSelectedItemPosition()):from;
        LinkedHashMap<String,String[]> unique=new LinkedHashMap<>();
        for(int n=from;n<=to&&n<chapters.size();n++)for(String[] q:chapters.get(n))unique.putIfAbsent(key(q),q);
        return new ArrayList<>(unique.values());
    }
    private void showPage(int p){
        page=p;
        homePanel.setVisibility(p==0?View.VISIBLE:View.GONE);
        scroll.setVisibility(p==1?View.VISIBLE:View.GONE);
        configPanel.setVisibility(p==2?View.VISIBLE:View.GONE);
        voicePanel.setVisibility(p==3?View.VISIBLE:View.GONE);
    }
    private void openNormal(){
        showPage(1);
        if(locked&&lastCorrect)later(()->advance(),500);
        else if(done&&auto.isChecked()&&b<chapters.size()-1)later(()->advance(),1200);
    }
    private void openSettings(){
        cancel();
        if(locked&&lastCorrect)advanceNormalBeforeSwitch();
        showPage(2);updateSettings();
    }
    private void advanceNormalBeforeSwitch(){cancel();i++;wrong=0;locked=lastCorrect=false;done=i>=deck.size();render();}
    private void keepNormal(){
        normalDeck=deck;normalB=b;normalI=i;normalWrong=wrong;normalScore=score;
        normalLocked=locked;normalDone=done;normalCorrect=lastCorrect;
        normalStatus=status.getText().toString();normalAnswer=answer.getText().toString();normalInput=input.getText().toString();
    }
    private void restoreNormal(){
        if(normalDeck==null)return;
        deck=normalDeck;normalDeck=null;b=normalB;i=normalI;wrong=normalWrong;score=normalScore;
        locked=normalLocked;done=normalDone;lastCorrect=normalCorrect;render();
        status.setText(normalStatus);answer.setText(normalAnswer);input.setText(normalInput);
        if(locked){mic.setEnabled(false);check.setEnabled(false);audio.setEnabled(!done);next.setText("Lanjut");}
        spinner.setSelection(b);
    }
    private void recordMistake(String[] q){
        int old=prefs.getInt(key(q),0);prefs.edit().putInt(key(q),Math.min(1000,old+1)).apply();
    }
    private void recordSuccess(String[] q){
        int old=prefs.getInt(key(q),0);if(old>0)prefs.edit().putInt(key(q),old-1).apply();
    }
    private void tone(boolean good){
        if(tones!=null)try{tones.startTone(good?ToneGenerator.TONE_PROP_ACK:ToneGenerator.TONE_PROP_NACK,good?120:160);}catch(RuntimeException ignored){}
    }
    private void queueRepeat(String[] q){
        if(!repeatWrong)return;
        String k=key(q);int n=repeatCounts.getOrDefault(k,0);
        if(n>=2)return;
        repeatCounts.put(k,n+1);deck.add(Math.min(deck.size(),i+4),q);
    }
    private void finishVoiceSession(){
        int points=initialCount==0?0:Math.round(firstTryScore*100f/initialCount);
        String report="Soal awal: "+initialCount+"\nBenar tanpa kesalahan: "+firstTryScore+"\nTotal jawaban benar: "+score+"\nSoal dikerjakan (termasuk pengulangan): "+attempted+"\nNilai awal: "+points+"%";
        exitVoiceMode();
        new android.app.AlertDialog.Builder(this).setTitle("Latihan selesai").setMessage(report)
            .setPositiveButton("Latihan lagi",(d,w)->showPage(2)).setNegativeButton("Menu utama",(d,w)->showPage(0)).show();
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
        if(!voiceMode&&!shuffle.isChecked()) prefs.edit().putInt("chapter",b).putInt("index",Math.min(i,deck.size()-1)).putInt("score",score).apply();
    }
    void render(){
        save();
        if(!voiceMode)progress.setText("Bab "+(b+1)+" • "+(done?"Selesai":(i+1)+" / "+deck.size())+" • Benar: "+score);
        String text=done?"終了":deck.get(i)[0];
        word.setText(text); voiceWord.setText(text); voiceWord.setTextColor(WHITE);
        status.setText(done?"Nilai: "+(100*score/deck.size())+"%":"Sisa kesempatan: "+(3-wrong));
        answer.setText("");input.setText("");
        mic.setEnabled(!done);check.setEnabled(!done);audio.setEnabled(false);next.setText(done?"Bab berikutnya":"Lewati");
    }
    void advance(){
        cancel();clearVoiceTask();
        if(voiceMode){
            if(done){finishVoiceSession();return;}
            attempted++;i++;wrong=0;locked=lastCorrect=false;done=i>=deck.size();
            if(done){finishVoiceSession();return;}
            render();scheduleListen(500);return;
        }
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
        boolean nonempty=false;for(String s:values)if(!norm(s).isEmpty())nonempty=true;if(!nonempty){if(voiceMode)scheduleListen(600);return;}
        String[] q=deck.get(i);
        for(String v:values) {
            if(norm(v).equals(norm(q[1]))||(voice&&norm(v).equals(norm(q[0])))){
                score++;lastCorrect=true;
                if(wrong==0)recordSuccess(q);
                if(voiceMode){
                    if(firstSeen.add(key(q))&&wrong==0)firstTryScore++;
                    if(wrong>0)queueRepeat(q);
                    voiceWord.setTextColor(GREEN);tone(true);
                }
                reveal("Benar!");
                later(()->advance(),voiceMode?1600:900);return;
            }
        }
        wrong++;lastCorrect=false;recordMistake(q);
        if(voiceMode)tone(false);
        if(wrong>=3){
            if(voiceMode){firstSeen.add(key(q));queueRepeat(q);}
            reveal("Kesempatan habis");
            if(voiceMode){voiceWord.setTextColor(RED);later(()->speakCorrection(),350);}
        } else {
            status.setText("Terdeteksi: "+values.get(0)+" • Sisa kesempatan: "+(3-wrong));
            if(voiceMode){voiceWord.setTextColor(RED);scheduleListen(1400);}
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
        if(done||locked||voiceMode||page!=1)return;
        try{startActivityForResult(recognitionIntent(),MANUAL_SPEECH);}
        catch(Exception e){status.setText("Pengenalan suara tidak tersedia. Gunakan teks.");}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==MANUAL_SPEECH&&result==RESULT_OK&&data!=null&&!voiceMode&&page==1)judge(data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS),true);
    }

    void requestVoiceMode(){
        if(voiceMode||waitingPermission||page!=2)return;
        if(candidates().isEmpty()){toast("Tidak ada soal untuk pilihan ini.");return;}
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
        if(voiceMode||isFinishing()||deck==null||page!=2)return;
        ArrayList<String[]> pool=candidates();int order=orderChoice.getSelectedItemPosition();
        if(order!=0)Collections.shuffle(pool);
        if(order==3)Collections.sort(pool,(a,z)->Integer.compare(prefs.getInt(key(z),0),prefs.getInt(key(a),0)));
        int count=selectedCount(pool.size());if(count==0)return;
        cancel();keepNormal();recognitionFailures=0;voiceMode=true;
        deck=new ArrayList<>(pool.subList(0,count));initialCount=count;i=score=wrong=attempted=firstTryScore=0;
        locked=done=lastCorrect=false;repeatWrong=repeatChoice.isChecked();firstSeen.clear();repeatCounts.clear();
        if(tts!=null)tts.stop();
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        input.clearFocus();
        showPage(3);render();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        resumeVoice();
    }
    void resumeVoice(){
        if(!voiceMode||!foreground)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){voiceError("Izin mikrofon tidak tersedia.");return;}
        if(done){finishVoiceSession();}else if(locked){
            if(lastCorrect)later(()->advance(),500);
            else speakCorrection();
        }else scheduleListen(650);
    }
    void exitVoiceMode(){
        if(!voiceMode)return;
        voiceMode=false;cancel();clearVoiceTask();releaseRecognizer();stopCorrection();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        restoreNormal();showPage(2);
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
                        releaseRecognizer();
                        ArrayList<String> values=results==null?null:results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if(values==null||values.isEmpty()){retryRecognition(SpeechRecognizer.ERROR_NO_MATCH);return;}
                        recognitionFailures=0;judge(values,true);
                    }
                    public void onError(int error){
                        if(!isCurrent(session))return;
                        listening=false;releaseRecognizer();retryRecognition(error);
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
        if(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT){scheduleListen(850);return;}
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
        if(voiceMode){cancel();clearVoiceTask();releaseRecognizer();stopCorrection();if(tones!=null)tones.stopTone();}
        super.onPause();
    }
    @Override public void onBackPressed(){
        if(voiceMode){exitVoiceMode();return;}
        if(page==1){cancel();if(locked&&lastCorrect)advanceNormalBeforeSwitch();if(tts!=null)tts.stop();showPage(0);return;}
        if(page==2){showPage(0);return;}
        super.onBackPressed();
    }
    @Override protected void onDestroy(){
        foreground=false;cancel();clearVoiceTask();releaseRecognizer();stopCorrection();
        if(tts!=null)tts.shutdown();
        if(tones!=null)tones.release();
        super.onDestroy();
    }
}

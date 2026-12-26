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
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {
    private static final int AUDIO_PERMISSION=11;
    private static final int WHITE=Color.WHITE, GREEN=0xff64e58b, RED=0xffff6262;
    final ArrayList<ArrayList<String[]>> chapters=new ArrayList<>();
    ArrayList<String[]> deck;
    int b,i,wrong,score;
    boolean locked,done,lastCorrect,voiceMode,foreground,waitingPermission;
    boolean listening, speaking;
    boolean autoLanguageSwitch,voiceRevealRequested;
    int recognitionFailures, speechToken;
    TextView word,status,progress,answer,voiceWord,voiceCorrection;
    private static final long CORRECTION_VISIBLE_MS=4500;
    private static final long CORRECT_VISIBLE_MS=3200;
    long correctionShownAt;
    EditText input;
    Button check,next;
    ProgressBar manualProgress;
    private static final int MANUAL_BG=0xff111820, MANUAL_SURFACE=0xff1b2631, MANUAL_BORDER=0xff354653, MANUAL_ACCENT=0xff8be0bc, MANUAL_MUTED=0xffb5c1cd;
    Spinner spinner;
    CheckBox shuffle,auto;
    FrameLayout container,voicePanel;
    ScrollView homePanel,configPanel,guidePanel;
    TextView guideCountdown;
    ProgressBar guideProgress;
    Runnable guideTick;
    long guideDeadline,guideRemaining=7000;
    boolean guideStarting;
    int page=0; // 0 home, 1 ordinary, 2 automatic settings, 3 automatic practice, 4 voice guide
    Spinner orderChoice,fromChoice,toChoice,countChoice;
    LinearLayout rangeRow;
    TextView fromLabel,toLabel,availableLabel;
    CheckBox repeatChoice;
    boolean repeatWrong;
    ArrayList<String[]> normalDeck;
    int normalB,normalI,normalWrong,normalScore;
    boolean normalLocked,normalDone,normalCorrect;
    String normalStatus,normalAnswer,normalInput;
    int initialCount,attempted,firstTryScore,skipped,revealed;
    private static final int MAX_LIVES=3;
    // Lives are stored as half-heart units (6 = 3 full hearts).
    int lives=MAX_LIVES*2;
    TextView voiceScore;
    LinearLayout voiceHearts;
    final HeartView[] heartIcons=new HeartView[MAX_LIVES];
    LinearLayout resultPanel,resultActions;
    TextView resultStatus,resultScore,resultDetail,resultBubble,resultHint;
    ImageView resultArt;
    boolean resultNeedsEncouragement;
    final HashSet<String> firstSeen=new HashSet<>();
    final HashSet<String> mastered=new HashSet<>();
    ToneGenerator tones;
    ScrollView scroll;
    SpeechRecognizer recognizer;
    final Handler h=new Handler(Looper.getMainLooper());
    Runnable pending, voiceTask, speechTimeout;
    SharedPreferences prefs;

    private String jlptLevel,kind;
    private boolean jlpt;
    private void loadJlpt() throws IOException {
        String file="curriculum/"+kind+"/"+jlptLevel+".tsv";
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(getAssets().open(file),"UTF-8"))){
            String line;ArrayList<String[]> block=null;
            while((line=reader.readLine())!=null){
                String[] q=line.split("\\t",-1);
                if(q.length!=6||q[1].isEmpty())throw new IOException("Invalid JLPT row");
                if(block==null||block.size()==25){block=new ArrayList<>();chapters.add(block);}
                block.add(q);
            }
        }
    }
    private boolean matchesReading(String[] q,String value){
        String n=norm(value);
        if(n.isEmpty())return false;
        if(norm(q[1]).equals(n))return true;
        if(jlpt)for(String alt:q[5].split("、"))if(n.equals(norm(alt)))return true;
        return false;
    }
    private String readingText(String[] q){
        return jlpt&&kind.equals("kanji")?q[5]:hiragana(q[1]);
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        jlptLevel=getIntent().getStringExtra("jlpt");kind=getIntent().getStringExtra("kind");
        jlpt=jlptLevel!=null&&jlptLevel.matches("N[1-5]")&&("kanji".equals(kind)||"vocab".equals(kind));
        prefs=getSharedPreferences(jlpt?"jlpt_voice_"+jlptLevel+"_"+kind:"progress",0);
        if(jlpt){
            try{loadJlpt();}catch(IOException e){toast("Data JLPT tidak dapat dibuka.");finish();return;}
        }else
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
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(MANUAL_BG);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(16),dp(20),dp(28));
        root.setFocusableInTouchMode(true);
        scroll.addView(root,new ScrollView.LayoutParams(-1,-2));
        LinearLayout header=new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        Button back=new Button(this);
        back.setText("‹");back.setTextSize(28);back.setTextColor(WHITE);
        back.setContentDescription("Kembali ke pilihan mode");
        back.setBackground(bg(MANUAL_SURFACE,14,MANUAL_BORDER));back.setPadding(0,0,0,0);
        header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        back.setOnClickListener(v->onBackPressed());
        LinearLayout headings=new LinearLayout(this);
        headings.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(0,-2,1);hp.leftMargin=dp(14);
        header.addView(headings,hp);
        TextView brand=text(headings,"Kuro study",21,true);
        TextView mode=text(headings,"Latihan manual",13,false);mode.setTextColor(MANUAL_MUTED);
        space(root,22);

        TextView chapterLabel=text(root,"Pilih bab",13,true);chapterLabel.setTextColor(MANUAL_MUTED);
        space(root,7);
        spinner=new Spinner(this);
        ArrayList<String> labels=new ArrayList<>();
        for(int j=0;j<chapters.size();j++) labels.add((jlpt?"Kel. ":"Bab ")+(j+1));
        ArrayAdapter<String> chapterAdapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,labels);
        chapterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(chapterAdapter);
        spinner.setBackground(bg(MANUAL_SURFACE,14,MANUAL_BORDER));
        spinner.setPadding(dp(12),0,dp(12),0);
        LinearLayout chapterRow=new LinearLayout(this);chapterRow.setGravity(Gravity.CENTER_VERTICAL);
        chapterRow.setBackground(bg(MANUAL_SURFACE,14,MANUAL_BORDER));
        root.addView(chapterRow,new LinearLayout.LayoutParams(-1,dp(52)));
        spinner.setBackgroundColor(Color.TRANSPARENT);
        chapterRow.addView(spinner,new LinearLayout.LayoutParams(0,-1,1));
        TextView arrow=new TextView(this);arrow.setText("⌄");arrow.setTextSize(23);arrow.setGravity(Gravity.CENTER);arrow.setTextColor(MANUAL_MUTED);
        chapterRow.addView(arrow,new LinearLayout.LayoutParams(dp(42),-1));
        arrow.setOnClickListener(v->spinner.performClick());

        space(root,14);
        progress=text(root,"",14,true);progress.setTextColor(MANUAL_ACCENT);
        space(root,7);
        manualProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        manualProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(MANUAL_ACCENT));
        manualProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(MANUAL_BORDER));
        root.addView(manualProgress,new LinearLayout.LayoutParams(-1,dp(7)));
        space(root,18);

        LinearLayout question=new LinearLayout(this);
        question.setOrientation(LinearLayout.VERTICAL);question.setGravity(Gravity.CENTER_HORIZONTAL);
        question.setPadding(dp(16),dp(18),dp(16),dp(16));
        question.setBackground(bg(MANUAL_SURFACE,22,MANUAL_BORDER));
        root.addView(question,new LinearLayout.LayoutParams(-1,-2));
        TextView questionLabel=text(question,"Apa bacaan kanji ini?",14,false);
        questionLabel.setTextColor(MANUAL_MUTED);questionLabel.setGravity(Gravity.CENTER);
        word=new TextView(this);word.setTextColor(WHITE);word.setTextSize(64);word.setGravity(Gravity.CENTER);word.setMaxLines(2);
        if(Build.VERSION.SDK_INT>=26)word.setAutoSizeTextTypeUniformWithConfiguration(26,64,2,TypedValue.COMPLEX_UNIT_SP);
        question.addView(word,new LinearLayout.LayoutParams(-1,dp(108)));
        status=text(question,"",14,true);status.setTextColor(MANUAL_MUTED);status.setGravity(Gravity.CENTER);
        answer=text(question,"",20,true);answer.setTextColor(MANUAL_ACCENT);answer.setGravity(Gravity.CENTER);
        answer.setPadding(0,dp(8),0,0);answer.setVisibility(View.GONE);
        space(root,18);

        text(root,"Jawaban kamu",15,true);
        space(root,7);
        input=new EditText(this);input.setHint("Ketik hiragana");input.setSingleLine(true);
        input.setTextSize(19);input.setTextColor(WHITE);input.setHintTextColor(MANUAL_MUTED);
        input.setPadding(dp(16),dp(9),dp(16),dp(9));
        input.setBackground(bg(MANUAL_SURFACE,14,MANUAL_BORDER));
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        root.addView(input,new LinearLayout.LayoutParams(-1,dp(56)));
        space(root,10);
        check=manualButton(root,"Cek jawaban",true,v->submitManual());
        input.setOnEditorActionListener((v,action,event)->{
            if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){submitManual();return true;}
            return false;
        });
        space(root,8);
        next=manualButton(root,"Lewati",false,v->{if(locked||done)advance();else{wrong=3;lastCorrect=false;reveal("Jawaban yang benar");}});
        space(root,20);

        TextView settings=text(root,"Pengaturan latihan",13,true);settings.setTextColor(MANUAL_MUTED);
        LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);
        options.setPadding(dp(10),dp(5),dp(10),dp(5));
        options.setBackground(bg(MANUAL_SURFACE,14,MANUAL_BORDER));
        space(root,7);root.addView(options,new LinearLayout.LayoutParams(-1,-2));
        shuffle=new CheckBox(this);shuffle.setText("Acak soal");styleManualOption(shuffle);options.addView(shuffle);
        auto=new CheckBox(this);auto.setText("Lanjut bab otomatis");auto.setChecked(true);styleManualOption(auto);options.addView(auto);
        space(root,10);
        Button restart=manualButton(root,"Ulangi bab",false,v->start(b,false));
        root.requestFocus();

        voicePanel=new FrameLayout(this); voicePanel.setBackgroundColor(0xff161616);
        voiceWord=new TextView(this); voiceWord.setGravity(Gravity.CENTER);
        voiceWord.setTextColor(WHITE); voiceWord.setTextSize(76);
        voiceWord.setPadding(dp(12),dp(12),dp(12),dp(12)); voiceWord.setMaxLines(2);
        if(Build.VERSION.SDK_INT>=26) voiceWord.setAutoSizeTextTypeUniformWithConfiguration(28,76,2,TypedValue.COMPLEX_UNIT_SP);
        LinearLayout voiceContent=new LinearLayout(this);
        voiceContent.setOrientation(LinearLayout.VERTICAL);
        voiceContent.setGravity(Gravity.CENTER);
        voicePanel.addView(voiceContent,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout hud=new LinearLayout(this);
        hud.setOrientation(LinearLayout.HORIZONTAL);hud.setGravity(Gravity.CENTER_VERTICAL);
        hud.setPadding(dp(16),dp(10),dp(16),dp(8));
        voiceContent.addView(hud,new LinearLayout.LayoutParams(-1,dp(56)));
        voiceHearts=new LinearLayout(this);voiceHearts.setGravity(Gravity.CENTER_VERTICAL);
        for(int n=0;n<MAX_LIVES;n++){
            HeartView heart=new HeartView(this);
            heart.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            heartIcons[n]=heart;voiceHearts.addView(heart,new LinearLayout.LayoutParams(dp(30),-1));
        }
        hud.addView(voiceHearts,new LinearLayout.LayoutParams(-2,-1));
        voiceScore=new TextView(this);voiceScore.setTextSize(22);
        voiceScore.setTypeface(Typeface.DEFAULT,Typeface.BOLD);voiceScore.setTextColor(WHITE);
        voiceScore.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        hud.addView(voiceScore,new LinearLayout.LayoutParams(0,-1,1));
        updateVoiceHud();
        voiceContent.addView(voiceWord,new LinearLayout.LayoutParams(-1,0,1));
        voiceCorrection=new TextView(this);
        voiceCorrection.setTextColor(WHITE);voiceCorrection.setTextSize(jlpt?18:22);
        voiceCorrection.setGravity(Gravity.CENTER);
        voiceCorrection.setPadding(dp(18),dp(12),dp(18),dp(28));
        voiceCorrection.setVisibility(View.GONE);
        voiceContent.addView(voiceCorrection,new LinearLayout.LayoutParams(-1,-2));
        voicePanel.setVisibility(View.GONE);
        container.addView(voicePanel,new FrameLayout.LayoutParams(-1,-1));
        buildHome();
        buildVoiceSettings(labels);
        buildVoiceGuide();
        buildResultPanel();
        setContentView(container);
        container.requestApplyInsets();

        b=Math.min(chapters.size()-1,Math.max(0,prefs.getInt("chapter",0)));
        spinner.setSelection(b);
        start(b,true);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(pos!=b&&page==1) start(pos,false);}
        });
        shuffle.setOnCheckedChangeListener((v,c)->{if(page==1)start(b,false);});
        if(jlpt)openSettings();else showPage(0);
    }

    private void submitManual(){
        if(page==1&&!voiceMode&&!done&&!locked&&input.length()>0)
            judge(Arrays.asList(input.getText().toString()),false);
    }
    private Button manualButton(LinearLayout root,String label,boolean primary,View.OnClickListener action){
        Button button=new Button(this);button.setText(label);button.setAllCaps(false);
        button.setTextSize(16);button.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        android.content.res.ColorStateList textColors=new android.content.res.ColorStateList(
            new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},
            new int[]{0xff89949e,primary?0xff10271e:WHITE});
        button.setTextColor(textColors);
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled},bg(0xff29343e,14,0));
        states.addState(new int[]{android.R.attr.state_pressed},bg(primary?0xff65c39c:0xff354653,14,0));
        states.addState(new int[]{},bg(primary?MANUAL_ACCENT:MANUAL_SURFACE,14,primary?0:MANUAL_BORDER));
        button.setBackground(states);button.setPadding(dp(12),0,dp(12),0);
        root.addView(button,new LinearLayout.LayoutParams(-1,dp(52)));
        button.setOnClickListener(action);return button;
    }
    private void styleManualOption(CheckBox option){
        option.setTextColor(WHITE);option.setTextSize(15);option.setMinHeight(dp(48));
        option.setButtonTintList(new android.content.res.ColorStateList(
            new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},
            new int[]{MANUAL_ACCENT,MANUAL_MUTED}));
    }
    private void updateManualProgress(){
        if(voiceMode)return;
        progress.setText((done?"Bab selesai":"Soal "+(i+1)+" / "+deck.size())+"    •    Benar: "+score);
        manualProgress.setMax(deck.size());manualProgress.setProgress(done?deck.size():Math.min(deck.size(),i+(locked?1:0)));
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
        modeCard(root,"Mode manual","Belajar kanji dengan mengetik jawaban.",()->openNormal());
        modeCard(root,"Mode suara otomatis","Fokus pada kanji. Jawab tanpa menyentuh layar.",()->openSettings());
    }
    private Spinner optionSpinner(LinearLayout root,List<String> labels){
        Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);
        root.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));return s;
    }
    private void buildVoiceSettings(ArrayList<String> labels){
        configPanel=new ScrollView(this);LinearLayout root=panelRoot(configPanel,20);
        text(root,jlpt?"JLPT "+jlptLevel+" · "+(kind.equals("kanji")?"Kanji":"Kosakata"):"Mode suara otomatis",25,true);
        text(root,jlpt?"Ucapkan bacaan Jepang, “skip”, atau “reveal”. Setiap kelompok berisi hingga 25 entri.":"Pengaturan latihan",15,false);
        if(jlpt&&kind.equals("kanji"))text(root,"Satu bacaan on atau kun yang terdaftar sudah cukup.",14,false);
        space(root,20);
        text(root,"Urutan soal",15,true);
        orderChoice=optionSpinner(root,jlpt?Arrays.asList("Berurutan","Acak satu kelompok","Acak antar kelompok","Fokus soal sulit"):Arrays.asList("Berurutan","Acak dalam satu bab","Acak antar bab","Fokus kanji yang sulit"));
        orderChoice.setSelection(jlpt?0:2);
        rangeRow=new LinearLayout(this);rangeRow.setOrientation(LinearLayout.HORIZONTAL);root.addView(rangeRow);
        LinearLayout left=new LinearLayout(this);left.setOrientation(1);
        LinearLayout right=new LinearLayout(this);right.setOrientation(1);
        rangeRow.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        rangeRow.addView(right,new LinearLayout.LayoutParams(0,-2,1));
        fromLabel=text(left,"Dari bab",14,true);fromChoice=optionSpinner(left,labels);
        toLabel=text(right,"Sampai bab",14,true);toChoice=optionSpinner(right,labels);
        toChoice.setSelection(Math.min(9,chapters.size()-1));space(root,12);
        text(root,"Target jawaban benar",15,true);countChoice=optionSpinner(root,Arrays.asList("10 soal","30 soal","50 soal","Semua soal"));countChoice.setSelection(1);
        availableLabel=text(root,"",13,false);availableLabel.setTextColor(0xffbdbdbd);
        repeatChoice=new CheckBox(this);repeatChoice.setText("Prioritaskan pengulangan soal yang salah");repeatChoice.setChecked(true);root.addView(repeatChoice);
        text(root,"3 nyawa. Tiga kesalahan pada satu soal mengurangi satu nyawa. Reveal mengurangi setengah nyawa. Soal yang benar tidak diulang.",13,false);
        space(root,20);Button go=button(root,"Mulai belajar",v->openVoiceGuide());
        go.setAllCaps(false);go.setTextSize(17);go.setTextColor(Color.BLACK);go.setBackground(bg(0xffeeeeee,9,0));go.setMinHeight(dp(52));
        space(root,8);button(root,"Kembali ke menu utama",v->showPage(0));
        AdapterView.OnItemSelectedListener update=new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> p){}
            public void onItemSelected(AdapterView<?> p,View v,int pos,long id){updateSettings();}
        };
        orderChoice.setOnItemSelectedListener(update);fromChoice.setOnItemSelectedListener(update);
        toChoice.setOnItemSelectedListener(update);countChoice.setOnItemSelectedListener(update);updateSettings();
    }
    private void guideCard(LinearLayout root,String icon,String title,String japanese,String description){
        LinearLayout card=new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12),dp(10),dp(12),dp(10));
        card.setBackground(bg(0xff292929,14,0xff383838));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
        cp.topMargin=dp(9);root.addView(card,cp);
        TextView symbol=new TextView(this);
        symbol.setText(icon);symbol.setTextSize(24);symbol.setTextColor(0xff163a36);
        symbol.setGravity(Gravity.CENTER);symbol.setBackground(bg(0xffa0e0d7,10,0));
        card.addView(symbol,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout detail=new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        detail.setPadding(dp(12),0,0,0);
        card.addView(detail,new LinearLayout.LayoutParams(0,-2,1));
        text(detail,title,15,true);
        text(detail,japanese,15,false);
        TextView desc=text(detail,description,13,false);desc.setTextColor(0xffbbbbbb);
    }
    private TextView himeBubble,himeName;
    private HimeVoice himeVoice;
    private HybridVoice hybrid;
    private HybridVoice hybrid(){if(hybrid==null)hybrid=new HybridVoice(this);return hybrid;}
    private HimeVoice voice(){if(himeVoice==null)himeVoice=new HimeVoice(this);return himeVoice;}
    private int guideStep=-1;
    private boolean guideSoundWarned;
    private static final long DIALOG_MS=3500;
    private long guideSlotMs(int step){return step==5?4000:DIALOG_MS;}
    private long guideOffset(int count){
        long total=0;for(int step=0;step<count;step++)total+=guideSlotMs(step);
        return total;
    }
    private int guideStepAt(long elapsed){
        int step=0;
        while(step<himeLines.length-1&&elapsed>=guideOffset(step+1))step++;
        return step;
    }
    private final String[] himeLines={
        "Halo! Aku Kuro Hime!",
        "Jawab bacaan kanji dengan suara.",
        "Tidak perlu menyentuh layar.",
        "Ucapkan skip atau tsugi e.",
        "Soalnya akan langsung dilewati.",
        "Ucapkan reveal atau kotae misete.",
        "Aku akan tampilkan dan bacakan jawabannya.",
        "Onegaishimasu! Selamat belajar!"
    };
    private final String[] himeReactions={"","あっ！","","よしっ！","","あっ！","","がんばって！"};
    private void buildVoiceGuide(){
        guidePanel=new ScrollView(this);
        guidePanel.setBackgroundColor(0xff161616);
        LinearLayout root=panelRoot(guidePanel,16);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        // The guide fills the viewport. Taps on its non-button content advance the dialog.
        guidePanel.setOnClickListener(v->nextGuideDialog());
        root.setOnClickListener(v->nextGuideDialog());
        LinearLayout brand=new LinearLayout(this);brand.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(brand,new LinearLayout.LayoutParams(-1,-2));
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.ic_kuro);
        brand.addView(logo,new LinearLayout.LayoutParams(dp(30),dp(30)));
        TextView name=text(brand,"Kuro study",18,true);name.setPadding(dp(9),0,0,0);
        space(root,12);
        himeName=text(root,"Kuro Hime",22,true);himeName.setGravity(Gravity.CENTER);
        ImageView illustration=new ImageView(this);
        illustration.setScaleType(ImageView.ScaleType.FIT_CENTER);
        illustration.setAdjustViewBounds(true);
        illustration.setContentDescription("Kuro Hime, maskot chibi.");
        try(InputStream raw=getAssets().open("voice_guide.b64");
            android.util.Base64InputStream decoded=new android.util.Base64InputStream(raw,android.util.Base64.DEFAULT)){
            android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(decoded);
            if(bitmap!=null){
                int left=(int)(bitmap.getWidth()*0.65);
                android.graphics.Bitmap avatar=android.graphics.Bitmap.createBitmap(bitmap,left,0,bitmap.getWidth()-left,bitmap.getHeight());
                illustration.setImageBitmap(avatar);
                root.addView(illustration,new LinearLayout.LayoutParams(dp(176),dp(190)));
            }
        }catch(IOException ignored){}
        himeBubble=new TextView(this);
        himeBubble.setTextColor(0xff242424);himeBubble.setTextSize(16);himeBubble.setGravity(Gravity.CENTER);
        himeBubble.setPadding(dp(14),dp(12),dp(14),dp(12));
        himeBubble.setBackground(bg(0xfffafafa,15,0));
        himeBubble.setMaxWidth(dp(268));himeBubble.setMinHeight(dp(64));
        himeBubble.setSingleLine(false);
        root.addView(himeBubble,new LinearLayout.LayoutParams(-2,-2));
        space(root,12);
        guideCountdown=text(root,"Dialog 1 / "+himeLines.length,13,false);
        guideCountdown.setGravity(Gravity.CENTER);
        guideProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        guideProgress.setMax((int)guideOffset(himeLines.length));
        guideProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffa0e0d7));
        guideProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff484848));
        root.addView(guideProgress,new LinearLayout.LayoutParams(-1,dp(8)));
        space(root,8);
        TextView tapHint=text(root,"Ketuk di mana saja untuk lanjut",13,false);
        tapHint.setTextColor(0xffbdbdbd);tapHint.setGravity(Gravity.CENTER);
        tapHint.setPadding(dp(4),dp(4),dp(4),dp(4));
        space(root,8);
        Button skip=button(root,"Skip dialog",v->startFromGuide());
        skip.setAllCaps(false);skip.setTextColor(WHITE);skip.setBackground(bg(0xff393939,10,0));skip.setMinHeight(dp(44));
        space(root,8);
        Button back=button(root,"Kembali",v->showPage(2));
        back.setAllCaps(false);back.setTextColor(WHITE);back.setBackground(bg(0xff393939,10,0));
        back.setMinHeight(dp(44));
    }
    private void clearGuideTimer(){
        if(guideTick!=null)h.removeCallbacks(guideTick);
        guideTick=null;
    }
    private void stopHimeVoice(){
        if(himeVoice!=null)himeVoice.stop();
        if(hybrid!=null)hybrid.stop();

    }
    private void sayHimeReaction(int step){
        voice().playTutorial(step,failed->{
            if(failed&&!guideSoundWarned&&page==4){
                guideSoundWarned=true;toast("Audio tutorial Zeta belum tersedia.");
            }
        });
    }
    private void displayGuideDialog(int step){
        if(step<0||step>=himeLines.length||step==guideStep)return;
        guideStep=step;
        himeBubble.setText(himeLines[step]);
        guideCountdown.setText("Dialog "+(step+1)+" / "+himeLines.length);
        sayHimeReaction(step);
    }
    private void openVoiceGuide(){
        if(page!=2||voiceMode||waitingPermission)return;
        if(candidates().isEmpty()){toast("Tidak ada soal untuk pilihan ini.");return;}
        if(!SpeechRecognizer.isRecognitionAvailable(this)){toast("Pengenalan suara Android tidak tersedia.");return;}
        guideRemaining=guideOffset(himeLines.length);guideStarting=false;
        guideStep=-1;guideSoundWarned=false;
        showPage(4);guidePanel.scrollTo(0,0);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(foreground)resumeGuideTimer();
    }
    private void nextGuideDialog(){
        if(page!=4||!foreground||guideStarting)return;
        int next=guideStep+1;
        if(next>=himeLines.length){startFromGuide();return;}
        guideRemaining=guideOffset(himeLines.length)-guideOffset(next);
        resumeGuideTimer();
    }
    private void resumeGuideTimer(){
        clearGuideTimer();
        if(page!=4||!foreground||guideStarting)return;
        guideDeadline=SystemClock.elapsedRealtime()+guideRemaining;
        guideTick=new Runnable(){
            @Override public void run(){
                if(page!=4||!foreground||guideStarting)return;
                guideRemaining=Math.max(0,guideDeadline-SystemClock.elapsedRealtime());
                guideProgress.setProgress((int)(guideOffset(himeLines.length)-guideRemaining));
                if(guideRemaining==0){guideTick=null;startFromGuide();}
                else{
                    int step=guideStepAt(guideOffset(himeLines.length)-guideRemaining);
                    displayGuideDialog(step);
                    h.postDelayed(this,100);
                }
            }
        };
        guideTick.run();
    }
    private void startFromGuide(){
        if(page!=4||guideStarting||!foreground)return;
        guideStarting=true;clearGuideTimer();
        showPage(2);requestVoiceMode();
    }
    private void updateSettings(){
        int order=orderChoice.getSelectedItemPosition(),from=Math.max(0,fromChoice.getSelectedItemPosition());
        rangeRow.setVisibility(order==3?View.GONE:View.VISIBLE);
        fromLabel.setText(jlpt?(order==2?"Dari kelompok":"Pilih kelompok"):(order==2?"Dari bab":"Pilih bab"));if(jlpt)toLabel.setText("Sampai kelompok");
        View right=(View)toChoice.getParent();right.setVisibility(order==2?View.VISIBLE:View.GONE);
        if(toChoice.getSelectedItemPosition()<from)toChoice.setSelection(from);
        ArrayList<String[]> pool=candidates();int total=pool.size();int count=selectedCount(total);
        if(jlpt){
            int both=0,partial=0;
            for(String[] q:pool)if(!q[3].isEmpty()&&!q[4].isEmpty())both++;else if(!q[3].isEmpty()||!q[4].isEmpty())partial++;
            availableLabel.setText(total+" soal · target "+count+" benar\nZeta lengkap "+both+" · sebagian "+partial+" · teks saja "+(total-both-partial));
            return;
        }
        availableLabel.setText(total+" kanji tersedia · target "+count+" benar"+(order==3?" (prioritas riwayat kesalahan)":""));
    }
    private int selectedCount(int total){int c=countChoice.getSelectedItemPosition();return c==3?total:Math.min(total,c==0?10:c==1?30:50);}
    private String masteryKey(String[] q){return jlpt?q[0]+"|"+q[1]+"|"+q[2]:norm(q[0]);}
    private String key(String[] q){return "weak:"+q[0]+"|"+q[1];}
    private ArrayList<String[]> candidates(){
        int order=orderChoice.getSelectedItemPosition();
        int from=order==3?0:Math.max(0,fromChoice.getSelectedItemPosition());
        int to=order==3?chapters.size()-1:order==2?Math.max(from,toChoice.getSelectedItemPosition()):from;
        LinkedHashMap<String,String[]> unique=new LinkedHashMap<>();
        for(int n=from;n<=to&&n<chapters.size();n++)for(String[] q:chapters.get(n))unique.putIfAbsent(norm(q[0]),q);
        return new ArrayList<>(unique.values());
    }
    private void showPage(int p){
        if(jlpt&&p==0){stopHimeVoice();finish();return;}
        if(page==4&&p!=4){
            clearGuideTimer();
            stopHimeVoice();
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if(page==5&&p!=5)stopHimeVoice();
        page=p;
        resultPanel.setVisibility(p==5?View.VISIBLE:View.GONE);
        guidePanel.setVisibility(p==4?View.VISIBLE:View.GONE);
        homePanel.setVisibility(p==0?View.VISIBLE:View.GONE);
        scroll.setVisibility(p==1?View.VISIBLE:View.GONE);
        configPanel.setVisibility(p==2?View.VISIBLE:View.GONE);
        voicePanel.setVisibility(p==3?View.VISIBLE:View.GONE);
    }
    private void openNormal(){
        // V3.6: approved manual UI runs in a dedicated offline activity.
        // Keep the legacy hidden widgets/state for the existing voice controller.
        cancel();
        startActivity(new Intent(this, ManualActivity.class));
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
        if(locked){check.setEnabled(false);input.setEnabled(false);next.setText("Lanjut");}
        answer.setVisibility(normalAnswer.isEmpty()?View.GONE:View.VISIBLE);
        status.setTextColor(locked?(lastCorrect?MANUAL_ACCENT:RED):wrong>0?RED:MANUAL_MUTED);
        updateManualProgress();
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
    private String lifeLabel(){return (lives/2)+(lives%2==0?"":",5");}
    private static final class HeartView extends View {
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path heart=new android.graphics.Path();
        private int units=2;
        HeartView(Context c){super(c);}
        void setUnits(int n){units=Math.max(0,Math.min(2,n));invalidate();}
        @Override protected void onDraw(android.graphics.Canvas c){
            super.onDraw(c);
            float size=Math.min(getWidth(),getHeight())*0.86f;
            int state=c.save();
            c.translate((getWidth()-size)/2f,(getHeight()-size)/2f);
            c.scale(size/32f,size/32f);
            heart.reset();heart.moveTo(16,29);
            heart.cubicTo(13,26,1,18,1,9);
            heart.cubicTo(1,1,11,-1,16,6);
            heart.cubicTo(21,-1,31,1,31,9);
            heart.cubicTo(31,18,19,26,16,29);heart.close();
            paint.setStyle(android.graphics.Paint.Style.FILL);paint.setColor(0xff626268);
            c.drawPath(heart,paint);
            if(units>0){
                int clip=c.save();c.clipRect(0,0,units==1?16:32,32);
                paint.setColor(0xffff596b);c.drawPath(heart,paint);c.restoreToCount(clip);
            }
            c.restoreToCount(state);
        }
    }
    private void updateVoiceHud(){
        if(voiceScore==null)return;
        for(int n=0;n<MAX_LIVES;n++)heartIcons[n].setUnits(lives-n*2);
        voiceHearts.setContentDescription("Nyawa "+lifeLabel()+" dari "+MAX_LIVES);
        voiceScore.setText(score+"/"+initialCount);
        voiceScore.setContentDescription(score+" jawaban benar dari target "+initialCount);
    }
    private void buildResultPanel(){
        resultPanel=new LinearLayout(this);
        resultPanel.setOrientation(LinearLayout.VERTICAL);
        resultPanel.setGravity(Gravity.CENTER_HORIZONTAL);
        resultPanel.setPadding(dp(16),dp(14),dp(16),dp(12));
        resultPanel.setBackgroundColor(0xff000000);
        container.addView(resultPanel,new FrameLayout.LayoutParams(-1,-1));
        resultPanel.setVisibility(View.GONE);
        resultPanel.setOnClickListener(v->encourageAfterFail());
        resultStatus=text(resultPanel,"",23,true);resultStatus.setGravity(Gravity.CENTER);
        resultScore=text(resultPanel,"",48,true);resultScore.setGravity(Gravity.CENTER);
        resultDetail=text(resultPanel,"",14,false);resultDetail.setGravity(Gravity.CENTER);
        resultDetail.setTextColor(0xffcccccc);resultDetail.setPadding(0,0,0,dp(8));
        resultArt=new ImageView(this);
        resultArt.setScaleType(ImageView.ScaleType.FIT_CENTER);
        resultPanel.addView(resultArt,new LinearLayout.LayoutParams(-1,0,1));
        resultArt.setOnClickListener(v->encourageAfterFail());
        resultBubble=text(resultPanel,"",16,true);
        resultBubble.setVisibility(View.GONE);resultBubble.setGravity(Gravity.CENTER);
        resultBubble.setPadding(dp(16),dp(10),dp(16),dp(10));
        resultBubble.setMaxWidth(dp(280));resultBubble.setBackground(bg(0xfffafafa,15,0));
        resultBubble.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        resultBubble.setOnClickListener(v->encourageAfterFail());
        resultHint=text(resultPanel,"",12,false);resultHint.setGravity(Gravity.CENTER);
        resultHint.setTextColor(0xffaaaaaa);resultHint.setPadding(0,dp(7),0,dp(7));
        resultActions=new LinearLayout(this);resultActions.setOrientation(LinearLayout.HORIZONTAL);
        resultPanel.addView(resultActions,new LinearLayout.LayoutParams(-1,-2));
        Button again=new Button(this);again.setText("Latihan lagi");again.setAllCaps(false);
        again.setOnClickListener(v->showPage(2));
        resultActions.addView(again,new LinearLayout.LayoutParams(0,dp(48),1));
        Button home=new Button(this);home.setText("Menu utama");home.setAllCaps(false);
        home.setOnClickListener(v->showPage(0));
        resultActions.addView(home,new LinearLayout.LayoutParams(0,dp(48),1));
    }
    private void setResultArt(String pose){
        resultArt.setImageDrawable(null);
        try(InputStream in=getAssets().open("hime/result_"+pose+".png")){
            resultArt.setImageBitmap(android.graphics.BitmapFactory.decodeStream(in));
        }catch(IOException ignored){
            try(InputStream raw=getAssets().open("voice_guide.b64");
                android.util.Base64InputStream decoded=new android.util.Base64InputStream(raw,android.util.Base64.DEFAULT)){
                android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(decoded);
                if(bitmap!=null){
                    int left=(int)(bitmap.getWidth()*0.65);
                    resultArt.setImageBitmap(android.graphics.Bitmap.createBitmap(bitmap,left,0,bitmap.getWidth()-left,bitmap.getHeight()));
                }
            }catch(IOException ignoredAgain){}
        }
        resultArt.setContentDescription("Kuro Hime "+pose);
    }
    private void encourageAfterFail(){
        if(page!=5||!resultNeedsEncouragement)return;
        resultNeedsEncouragement=false;
        setResultArt("encourage");
        resultBubble.setText("Gapapa, coba lagi nanti!");
        resultHint.setText("");
        resultActions.setVisibility(View.VISIBLE);
        // The score-specific dialogue already plays on arrival; a tap only changes
        // the pose and reveals navigation. Do not interrupt or replay that dialogue.
    }
    private void finishVoiceSession(){
        if(!voiceMode)return;
        int correct=score,total=initialCount;
        String remaining=lifeLabel();
        boolean passed=total>0&&(long)correct*100>=80L*total;
        String points=total==0?"0":new java.text.DecimalFormat("0.##",new java.text.DecimalFormatSymbols(new Locale("id","ID"))).format(100.0*correct/total);
        String detail="Jawaban benar: "+correct+"/"+total+"   •   Nyawa: "+remaining+"/3\nLulus minimal 80%";
        exitVoiceMode();
        resultNeedsEncouragement=!passed;
        resultStatus.setText(passed?"LULUS":"TIDAK LULUS");
        resultStatus.setTextColor(passed?GREEN:RED);
        resultScore.setText(points+"%");
        resultDetail.setText(detail);
        setResultArt(passed?"proud":"confused");
        resultBubble.setText(passed?"Selamat! Kamu berhasil! Aku bangga padamu!":"...");
        resultHint.setText(passed?"":"Ketuk di mana saja untuk lanjut");
        resultActions.setVisibility(passed?View.VISIBLE:View.GONE);
        showPage(5);
        playResultDialogue(correct,total,passed);
    }
    private void playResultDialogue(int correct,int total,boolean passed){
        int band=ZetaResults.band(correct,total);
        String preference="zeta_result_last_"+band;
        int previous=prefs.getInt(preference,-1);
        int variation=ZetaResults.pickVariation(new Random(),previous);
        prefs.edit().putInt(preference,variation).apply();
        voice().playSequence(new String[]{ZetaResults.path(band,variation)},failed->{
            if(!failed||page!=5||!foreground)return;
            // Retain an offline V2.1 fallback only if the V2.2 clip cannot play.
            if(passed)voice().playSequence(new String[]{"hime/result_jajan.m4a","hime/results/result_proud.m4a"},null);
            else voice().playSequence(new String[]{"hime/result_etto.m4a","hime/result_daijoubu.m4a","hime/results/result_fail.m4a"},null);
        });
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
        if(voiceMode)updateVoiceHud();
        updateManualProgress();
        String text=done?"終了":deck.get(i)[0];
        word.setText(text); voiceWord.setText(text); voiceWord.setTextColor(WHITE);
        status.setText(done?"Nilai: "+(100*score/deck.size())+"%":"Sisa kesempatan: "+(3-wrong));
        status.setTextColor(MANUAL_MUTED);
        answer.setText("");answer.setVisibility(View.GONE);input.setText("");input.setEnabled(!done);
        voiceCorrection.setText("");voiceCorrection.setVisibility(View.GONE);correctionShownAt=0;voiceRevealRequested=false;
        check.setEnabled(!done);next.setText(done?"Bab berikutnya":"Lewati");
    }
    void advance(){
        cancel();clearVoiceTask();
        if(voiceMode){
            if(done){finishVoiceSession();return;}
            attempted++;
            String[] current=deck.remove(i);
            if(!lastCorrect&&!mastered.contains(masteryKey(current))){
                // Wrong items return after other questions; skipped/revealed items go to the end.
                int position=repeatWrong&&wrong>=3&&!voiceRevealRequested?Math.min(3,deck.size()):deck.size();
                deck.add(position,current);
            }
            i=0;wrong=0;locked=lastCorrect=false;
            done=score>=initialCount||lives<=0||deck.isEmpty();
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
    // Match complete commands, not arbitrary substrings of Japanese answers.
    boolean isSkipCommand(String value){
        String command=norm(value).toLowerCase(Locale.ROOT)
            .replaceAll("[\\p{P}\\p{Z}\\s]","");
        switch(command){
            case "skip": case "skipp": case "skipu": case "sukippu": case "sukipu":
            case "skipplease": case "skipit":
            case "すきっぷ": case "すきぷ": case "すきーぷ": case "すきっぷー":
            case "すきっぷして": case "すきっぷする": case "すきっぷおねがい":
            case "次へ": case "つぎへ": case "次の問題": case "つぎのもんだい":
            case "tsugie": case "tsugihe":
                return true;
            default: return false;
        }
    }
    boolean isRevealCommand(String value){
        String command=norm(value).toLowerCase(Locale.ROOT)
            .replaceAll("[\\p{P}\\p{Z}\\s]","");
        switch(command){
            case "reveal": case "revealplease": case "revealtheanswer":
            case "showanswer": case "showtheanswer":
            case "りびーる": case "りびる": case "りゔぃーる": case "りゔぃる":
            case "りべーる": case "りべる": case "れびーる": case "れびる":
            case "りびーるして": case "りゔぃーるして":
            case "答え見せて": case "答えを見せて": case "答を見せて": case "答見せて":
            case "こたえみせて": case "こたえをみせて": case "答えみせて": case "答えをみせて":
            case "こたえ見せて": case "こたえを見せて":
            case "答え教えて": case "答えを教えて": case "こたえおしえて": case "こたえをおしえて":
            case "kotaemisete": case "kotaewomisete": case "kotaeoshiete": case "kotaewooshiete":
                return true;
            default: return false;
        }
    }
    boolean handleVoiceCommand(String value){
        if(!voiceMode||!foreground||done||locked)return false;
        if(isSkipCommand(value)){skipVoiceQuestion();return true;}
        if(isRevealCommand(value)){revealVoiceQuestion();return true;}
        return false;
    }
    void revealVoiceQuestion(){
        if(!voiceMode||!foreground||done||locked)return;
        cancel();clearVoiceTask();releaseRecognizer();
        recognitionFailures=0;
        revealed++;firstSeen.add(key(deck.get(i)));
        lives=Math.max(0,lives-1);
        updateVoiceHud();
        lastCorrect=false;voiceRevealRequested=true;
        reveal("Jawaban dibuka (-0,5 nyawa)");
        showVoiceCorrection();
        // Even the last half-heart must play the revealed answer before finishing.
        later(()->speakCorrection(),150);
    }
    void skipVoiceQuestion(){
        if(!voiceMode||!foreground||done||locked)return;
        cancel();clearVoiceTask();releaseRecognizer();
        recognitionFailures=0;
        skipped++;firstSeen.add(key(deck.get(i)));
        toast("Dilewati");
        advance();
    }
    void judge(List<String> values,boolean voice){
        if(done||locked||values==null||values.isEmpty())return;
        boolean nonempty=false;for(String s:values)if(!norm(s).isEmpty())nonempty=true;if(!nonempty){if(voiceMode)scheduleListen(600);return;}
        String[] q=deck.get(i);
        if(voiceMode&&voice&&handleVoiceCommand(values.get(0)))return;
        for(String v:values) {
            if(matchesReading(q,v)||(voice&&norm(v).equals(norm(q[0])))){
                if(voiceMode){if(mastered.add(masteryKey(q)))score++;}else score++;
                lastCorrect=true;
                if(wrong==0)recordSuccess(q);
                if(voiceMode){
                    if(firstSeen.add(key(q))&&wrong==0)firstTryScore++;
                    updateVoiceHud();showCorrectAnswer();tone(true);
                }
                reveal("Benar!");
                later(()->advance(),CORRECT_VISIBLE_MS);return;
            }
        }
        if(voiceMode&&voice){for(String v:values)if(handleVoiceCommand(v))return;}
        wrong++;lastCorrect=false;recordMistake(q);
        if(voiceMode)tone(false);
        if(wrong>=3){
            if(voiceMode){
                firstSeen.add(key(q));
                lives=Math.max(0,lives-2);
                updateVoiceHud();
            }
            reveal("Kesempatan habis");
            if(voiceMode){
                showVoiceCorrection();
                // advance() ends the session at zero lives after local correction playback.
                later(()->speakCorrection(),350);
            }
        } else {
            status.setText((voiceMode?"Terdeteksi: "+values.get(0):"Belum tepat")+" • Sisa kesempatan: "+(3-wrong));
            if(!voiceMode)status.setTextColor(RED);
            if(voiceMode){voiceWord.setTextColor(RED);scheduleListen(1400);}
        }
        input.setText("");
    }
    void reveal(String s){
        locked=true;status.setText(s);String[] q=deck.get(i);
        answer.setText(hiragana(q[1])+" — "+q[2]);answer.setVisibility(View.VISIBLE);
        status.setTextColor(lastCorrect?MANUAL_ACCENT:RED);
        check.setEnabled(false);input.setEnabled(false);next.setText("Lanjut");updateManualProgress();
    }

    Intent recognitionIntent(){
        Intent x=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        x.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        x.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ja-JP");
        x.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,voiceMode?10:5);
        x.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,voiceMode);
        if(voiceMode){
            if(Build.VERSION.SDK_INT>=33){
                x.putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS,
                    new ArrayList<>(Arrays.asList("skip","スキップ","次へ","次の問題","reveal","リビール","リヴィール","答え見せて","答えを見せて","答えを教えて")));
            }
            if(Build.VERSION.SDK_INT>=34&&autoLanguageSwitch){
                ArrayList<String> languages=new ArrayList<>(Arrays.asList("ja-JP","en-US"));
                x.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,RecognizerIntent.LANGUAGE_SWITCH_QUICK_RESPONSE);
                x.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES,languages);
                x.putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,languages);
            }
        }
        return x;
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
        autoLanguageSwitch=Build.VERSION.SDK_INT>=34;
        deck=new ArrayList<>(pool);initialCount=count;i=score=wrong=attempted=firstTryScore=skipped=revealed=0;lives=MAX_LIVES*2;
        locked=done=lastCorrect=false;repeatWrong=repeatChoice.isChecked();firstSeen.clear();mastered.clear();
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
            if(lastCorrect){showCorrectAnswer();later(()->advance(),CORRECT_VISIBLE_MS);}
            else {showVoiceCorrection();speakCorrection();}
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
                    public void onPartialResults(Bundle results){
                        if(!isCurrent(session)||results==null)return;
                        ArrayList<String> partial=results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if(partial!=null&&!partial.isEmpty())handleVoiceCommand(partial.get(0));
                    }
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
        if(autoLanguageSwitch&&(error==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
                ||error==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE||error==SpeechRecognizer.ERROR_CLIENT)){
            // Preserve ordinary Japanese recognition if the speech provider
            // does not support switching or lacks an English model.
            autoLanguageSwitch=false;recognitionFailures=0;scheduleListen(500);return;
        }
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
    String hiragana(String reading){
        StringBuilder out=new StringBuilder();
        for(char c:java.text.Normalizer.normalize(reading,java.text.Normalizer.Form.NFKC).toCharArray()){
            out.append(c>='\u30a1'&&c<='\u30f6'?(char)(c-0x60):c);
        }
        return out.toString();
    }
    void showCorrectAnswer(){
        String[] q=deck.get(i);
        voiceWord.setTextColor(GREEN);
        voiceCorrection.setTextColor(WHITE);
        voiceCorrection.setText(readingText(q)+"\n"+q[2]);
        voiceCorrection.setVisibility(View.VISIBLE);
    }
    void showVoiceCorrection(){
        String[] q=deck.get(i);
        voiceWord.setTextColor(voiceRevealRequested?0xff8dc7ff:RED);
        voiceCorrection.setText((voiceRevealRequested?"Jawaban yang benar:":"Kesempatan habis. Jawaban yang benar:")+"\n"+readingText(q)+"\n"+(jlpt&&kind.equals("kanji")?"Contoh: ":"")+romaji(q[1])+"\n"+q[2]);
        voiceCorrection.setVisibility(View.VISIBLE);
        correctionShownAt=SystemClock.elapsedRealtime();
    }
    // Convert common kana spellings to readable Hepburn-style romaji.
    String romaji(String reading){
        String kana="あいうえおかきくけこがぎぐげござじずぜぞさしすせそたちつてとだぢづでどなにぬねのはひふへほばびぶべぼぱぴぷぺぽまみむめもやゆよらりるれろわをん";
        String[] latin=("a i u e o ka ki ku ke ko ga gi gu ge go za ji zu ze zo sa shi su se so ta chi tsu te to da ji zu de do na ni nu ne no ha hi fu he ho ba bi bu be bo pa pi pu pe po ma mi mu me mo ya yu yo ra ri ru re ro wa o n").split(" ");
        StringBuilder out=new StringBuilder();
        boolean doubled=false;
        String s=norm(reading);
        for(int n=0;n<s.length();n++){
            char c=s.charAt(n);
            if(c=='っ'){doubled=true;continue;}
            if(c=='ー'){
                for(int k=out.length()-1;k>=0;k--){char v=out.charAt(k);if("aiueo".indexOf(v)>=0){out.append(v);break;}}
                continue;
            }
            int index=kana.indexOf(c);
            String syllable=index<0?String.valueOf(c):latin[index];
            if(n+1<s.length()&&"ゃゅょ".indexOf(s.charAt(n+1))>=0&&syllable.endsWith("i")){
                String y=s.charAt(n+1)=='ゃ'?"a":s.charAt(n+1)=='ゅ'?"u":"o";
                if(syllable.equals("shi"))syllable="sh"+y;
                else if(syllable.equals("chi"))syllable="ch"+y;
                else if(syllable.equals("ji"))syllable="j"+y;
                else syllable=syllable.substring(0,syllable.length()-1)+"y"+y;
                n++;
            }
            if(doubled){out.append(syllable.startsWith("ch")?'t':syllable.charAt(0));doubled=false;}
            out.append(syllable);
            if(c=='ん'&&n+1<s.length()&&"あいうえおやゆよ".indexOf(s.charAt(n+1))>=0)out.append("'");
        }
        return out.toString();
    }
    void correctionComplete(boolean audioFailed){
        if(audioFailed)voiceCorrection.append("\n(Audio tidak tersedia; periksa paket TTS Android.)");
        long elapsed=SystemClock.elapsedRealtime()-correctionShownAt;
        later(()->advance(),Math.max(audioFailed?1800:700,CORRECTION_VISIBLE_MS-elapsed));
    }
    void speakCorrection(){
        if(!voiceMode||!foreground||done||!locked||lastCorrect||speaking)return;
        clearVoiceTask();cancel();releaseRecognizer();
        if(voiceCorrection.getVisibility()!=View.VISIBLE)showVoiceCorrection();
        String[] current=deck.get(i);
        String asset=jlpt?current[3]:ZetaVocabulary.path(current);
        String meaning=jlpt?current[4]:ZetaVocabulary.meaningPath(current);
        speaking=true;
        final int token=++speechToken;
        HybridVoice.Part[] word=HybridVoice.word(current,asset,meaning);
        ArrayList<HybridVoice.Part> clips=new ArrayList<>();
        clips.add(HybridVoice.part("hime/reactions/reveal_01.m4a","正解は",HybridVoice.JA));
        clips.add(word[0]);
        if(jlpt&&kind.equals("kanji")){
            for(String reading:current[5].split("、"))if(!reading.equals(current[1])&&!reading.isEmpty())clips.add(HybridVoice.say(reading,HybridVoice.JA));
        }
        clips.add(word[1]);
        hybrid().play(clips.toArray(new HybridVoice.Part[0]),failed->finishCorrection(token,failed));
    }
    void finishCorrection(int token,boolean audioFailed){
        if(!voiceMode||!foreground||!speaking||token!=speechToken)return;
        speaking=false;
        if(speechTimeout!=null){h.removeCallbacks(speechTimeout);speechTimeout=null;}
        correctionComplete(audioFailed);
    }
    void stopCorrection(){
        speaking=false;speechToken++;
        if(speechTimeout!=null){h.removeCallbacks(speechTimeout);speechTimeout=null;}
        stopHimeVoice();
    }
    @Override protected void onResume(){
        super.onResume();foreground=true;
        if(page==4)resumeGuideTimer();
        else if(voiceMode)resumeVoice();
    }
    @Override protected void onPause(){
        foreground=false;
        if(page==4){
            if(guideTick!=null){
                guideRemaining=guideOffset(himeLines.length)-guideOffset(Math.max(0,guideStep));
                guideStep=-1;
            }
            clearGuideTimer();
            stopHimeVoice();
        }
        if(page==5)stopHimeVoice();
        if(voiceMode){cancel();clearVoiceTask();releaseRecognizer();stopCorrection();if(tones!=null)tones.stopTone();}
        super.onPause();
    }
    @Override public void onBackPressed(){
        if(voiceMode){exitVoiceMode();return;}
        if(page==5){if(resultNeedsEncouragement)encourageAfterFail();else showPage(2);return;}
        if(page==4){showPage(2);return;}
        if(page==1){cancel();if(locked&&lastCorrect)advanceNormalBeforeSwitch();showPage(0);return;}
        if(page==2){showPage(0);return;}
        super.onBackPressed();
    }
    @Override protected void onDestroy(){
        foreground=false;clearGuideTimer();cancel();clearVoiceTask();releaseRecognizer();stopCorrection();stopHimeVoice();
        if(hybrid!=null)hybrid.close();
        if(tones!=null)tones.release();
        super.onDestroy();
    }
}

package id.kanjimaster;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

/** Chapter-based original companion curriculum, guided lessons and cumulative exams. */
public class BunpouActivity extends Activity {
    static final int BG=0xff111820,PANEL=0xff1b2631,BORDER=0xff354653,WHITE=0xfff1f5f9,MUTED=0xffb5c1cd,GREEN=0xff8be0bc,RED=0xffff9292;
    LinearLayout root; ScrollView scroll; SharedPreferences prefs; HybridVoice voice;
    JSONObject paths; final Map<String,JSONObject> source=new HashMap<>(); final Map<String,JSONObject> questions=new HashMap<>(), questionTopics=new HashMap<>();
    String path="Minna no Nihongo I",difficulty="Mixed",screen="",lang="id";
    boolean spoken=false,exam=false,locked=false,prioritize=true,randomOrder=true;
    int chapter=0,topic=0,stage=0,index=0,limit=30,scope=0; boolean furigana=true;
    final TreeSet<Integer> selected=new TreeSet<>();
    JSONArray units; final ArrayList<Q> queue=new ArrayList<>(); final ArrayList<String> answers=new ArrayList<>(); final ArrayList<Boolean> marks=new ArrayList<>();
    Random rng=new Random(); Handler handler=new Handler(Looper.getMainLooper()); int pageToken=0;
    EditText entry; ArrayList<Integer> choiceOrder=new ArrayList<>(); SpeechRecognizer recognizer;
    static final class Q {JSONObject q,t;int ch;String type,id;Q(JSONObject q,JSONObject t,int ch,String type){this.q=q;this.t=t;this.ch=ch;this.type=type;id=q.optString("id")+":"+type;}}
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("bunpou_v40",MODE_PRIVATE);voice=new HybridVoice(this);furigana=RubySettings.enabled(this);lang=prefs.getString("language","id");difficulty=prefs.getString("difficulty","Mixed");spoken=prefs.getBoolean("spoken",false);
        try{JSONObject data=read("courses/bunpou.json");JSONArray cs=data.getJSONArray("chapters");for(int i=0;i<cs.length();i++){JSONObject c=cs.getJSONObject(i);JSONObject t=c.getJSONArray("topics").getJSONObject(0);source.put(c.getString("id"),t);JSONArray qs=t.getJSONArray("questions");for(int n=0;n<qs.length();n++){JSONObject q=qs.getJSONObject(n);questions.put(q.getString("id"),q);questionTopics.put(q.getString("id"),t);}}paths=read("courses/bunpou_paths.json").getJSONObject("paths");}catch(Exception e){Toast.makeText(this,"Materi tidak dapat dibuka",Toast.LENGTH_LONG).show();finish();return;}home();}
    JSONObject read(String name)throws Exception{try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);return new JSONObject(out.toString("UTF-8"));}}
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int c){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(13));d.setStroke(dp(1),BORDER);return d;}
    void page(String name,String title,String subtitle){pageToken++;voice.stop();stopMic();screen=name;scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(14),dp(18),dp(28));scroll.addView(root);setContentView(scroll);scroll.requestApplyInsets();
        button("‹ Kembali",this::onBackPressed);text(title,27,WHITE,true);if(!subtitle.isEmpty())text(subtitle,14,MUTED,false);gap(15);}
    TextView text(String s,int size,int c,boolean bold){TextView t=new TextView(this);t.setTextSize(size);t.setTextColor(c);t.setText(RubyText.render(s,furigana));t.setLineSpacing(dp(5),1);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);root.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;}
    void gap(int n){root.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    Button button(String s,Runnable run){Button b=new Button(this);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(WHITE);b.setText(RubyText.render(s,furigana));b.setMinHeight(dp(52));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setBackground(shape(PANEL));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);root.addView(b,p);b.setOnClickListener(v->run.run());return b;}
    void card(String title,String desc,Runnable run){Button b=button(title+(desc.isEmpty()?"":"\n"+desc),run);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);}
    void check(String label,boolean initial,java.util.function.Consumer<Boolean> action){CheckBox c=new CheckBox(this);c.setTextColor(WHITE);c.setText(label);c.setChecked(initial);root.addView(c);c.setOnCheckedChangeListener((b,v)->action.accept(v));}
    void choose(String title,String[] labels,int initial,java.util.function.IntConsumer action){text(title,15,MUTED,true);Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(Math.max(0,initial));root.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){action.accept(pos);}});gap(8);}
    String field(JSONObject o,String name){String a=o.optString(name+"_id"),b=o.optString(name+"_ja");return "ja".equals(lang)&&!b.isEmpty()?b:"both".equals(lang)&&!b.isEmpty()&&!a.equals(b)?a+"\n"+b:a;}
    String title(JSONObject t){return field(t,"title");}
    String name(int ch){return units.optJSONObject(ch).optString("title");}
    JSONArray ids(int ch){return units.optJSONObject(ch).optJSONArray("source_ids");}
    JSONObject material(){return source.get(ids(chapter).optString(topic));}
    String key(){return path+":"+name(chapter)+":"+difficulty;}
    String topicKey(int ch,int tp){return path+":"+name(ch)+":"+ids(ch).optString(tp)+":"+difficulty;}
    int complete(int ch){int n=0;for(int i=0;i<ids(ch).length();i++)if(prefs.contains(topicKey(ch,i)))n++;return n;}
    void home(){page("home","Bunpou 文法","Pilih jalur pembelajaran");for(String p:new String[]{"Minna no Nihongo I","Minna no Nihongo II","JLPT N5","JLPT N4","JLPT N3","JLPT N2","JLPT N1"})card(p,p.startsWith("Minna")?"25 bab":"Unit pembelajaran",()->{path=p;units=paths.optJSONArray(p);menu();});
        check("Tampilkan furigana di atas kanji",furigana,v->{furigana=v;RubySettings.set(this,v);});String[] languages={"Indonesia","Bilingual","Jepang"};choose("Bahasa materi",languages,lang.equals("ja")?2:lang.equals("both")?1:0,i->{lang=new String[]{"id","both","ja"}[i];prefs.edit().putString("language",lang).apply();});}
    void menu(){page("menu",path,path.startsWith("Minna")?"Pemetaan bab pendamping · sedang divalidasi":"Unit pembelajaran internal");card("Belajar terpandu","Bab berurutan: teori → rumus → contoh → latihan",()->{exam=false;settings(false,()->chapters(false));});card("Ujian Bunpou","Satu, beberapa atau semua bab/unit",()->{exam=true;selected.clear();selected.add(0);scope=0;examSettings();});card("Ringkasan materi","Baca kembali pola dan contoh",()->chapters(true));card("Progres dan riwayat","Penguasaan materi dan riwayat nilai",this::history);}
    void settings(boolean test,Runnable next){page("settings",test?"Pengaturan ujian":"Pengaturan belajar",path);options();button("Lanjut",next);}
    void options(){String[] ds={"Easy","Normal","Hard","Mixed"};choose("Kesulitan",ds,Arrays.asList(ds).indexOf(difficulty),i->{difficulty=ds[i];prefs.edit().putString("difficulty",difficulty).apply();});choose("Mode",new String[]{"Manual","Otomatis (suara)"},spoken?1:0,i->{spoken=i==1;prefs.edit().putBoolean("spoken",spoken).apply();});check("Furigana",furigana,v->{furigana=v;RubySettings.set(this,v);});}
    int firstUnfinishedTopic(int ch){for(int i=0;i<ids(ch).length();i++)if(!prefs.contains(topicKey(ch,i)))return i;return ids(ch).length();}
    int firstUnfinishedChapter(){for(int i=0;i<units.length();i++)if(firstUnfinishedTopic(i)<ids(i).length())return i;return units.length();}
    void chapters(boolean read){
        exam=false;page(read?"readlist":"chapters",path,read?"Ringkasan materi":"Belajar terpandu · "+difficulty);
        if(!read){
            int next=firstUnfinishedChapter();
            if(next<units.length())button("Lanjut belajar · "+name(next),()->{chapter=next;resumeChapter();});
            else text("Seluruh bab/unit telah dipelajari.",16,GREEN,true);
            text("Urutan bab",17,MUTED,true);
        }
        for(int i=0;i<units.length();i++){
            final int ch=i;card(name(i),ids(i).length()+" materi · "+complete(i)+" selesai",()->{chapter=ch;topic=0;if(read)summary();else chapterMenu();});
        }
    }
    void resetGuided(){exam=false;stage=0;index=0;queue.clear();answers.clear();marks.clear();}
    void resumeChapter(){
        exam=false;int ch=chapter;
        if(restore(key()+":guided"))return;
        chapter=ch;resetGuided();topic=firstUnfinishedTopic(chapter);
        if(topic>=ids(chapter).length()){chapterDone();return;}lesson();
    }
    void chapterMenu(){
        exam=false;page("chapter",name(chapter),path+" · "+complete(chapter)+"/"+ids(chapter).length()+" selesai");
        card("Mulai / lanjut belajar","Teori, rumus, contoh, latihan dan pembahasan dalam urutan materi",this::resumeChapter);
        button("Ulangi bab dari awal",()->{resetGuided();topic=0;lesson();});
        button("Ringkasan Bunpou",this::summary);
    }
    void materialPicker(){page("picker",name(chapter),"Pilih materi secara bebas");for(int i=0;i<ids(chapter).length();i++){final int n=i;card(title(source.get(ids(chapter).optString(i))),prefs.contains(topicKey(chapter,i))?"Selesai":"Belum selesai",()->{topic=n;stage=0;queue.clear();lesson();});}}
    void summary(){page("summary",name(chapter),"Ringkasan pola dan contoh");for(int i=0;i<ids(chapter).length();i++){JSONObject t=source.get(ids(chapter).optString(i));text(title(t),20,GREEN,true);text(field(t,"theory"),16,WHITE,false);text(field(t,"example"),18,WHITE,false);gap(18);}button("Kembali",this::chapterMenu);}
    void speak(String label,String s,boolean auto,Runnable after){ArrayList<HybridVoice.Part> a=new ArrayList<>();HybridVoice.mixed(a,s,HybridVoice.ID);int token=pageToken;Runnable play=()->voice.play(a.toArray(new HybridVoice.Part[0]),bad->{if(bad)voice.warn();if(token==pageToken&&after!=null)after.run();});button(label,play);if(auto&&spoken)play.run();}
    String lessonField(JSONObject t,String k){return localized(t.optString(k+"_id"),t.optString(k+"_ja"));}
    String localized(String id,String ja){return lang.equals("ja")&&!ja.isEmpty()?ja:lang.equals("both")&&!ja.isEmpty()&&!ja.equals(id)?id+"\n\n"+ja:id;}
    String lessonTheory(JSONObject t,boolean formula){
        String[] id=t.optString("theory_id").split("(?i)\\n\\s*\\n(?=Rumus:)",2);
        String[] ja=t.optString("theory_ja").split("\\n\\s*\\n(?=接続[：:])",2);
        // Several original units describe the construction inside their prose rather than a separate formula.
        return localized(formula?(id.length>1?id[1]:id[0]):id[0],formula?(ja.length>1?ja[1]:ja[0]):ja[0]);
    }
    void lesson(){
        exam=false;queue.clear();answers.clear();marks.clear();index=0;
        if(stage<0||stage>2)stage=0;
        save(key()+":guided");JSONObject t=material();
        page("lesson","Belajar terpandu",name(chapter)+" · Materi "+(topic+1)+"/"+ids(chapter).length()+" · Tahap "+(stage+1)+"/6");
        text(title(t),23,WHITE,true);String content;
        if(stage==0){text("Teori dan penggunaan",20,GREEN,true);content=lessonTheory(t,false);}
        else if(stage==1){text("Rumus / pola kalimat",20,GREEN,true);content=lessonTheory(t,true);}
        else{text("Contoh kalimat dan arti",20,GREEN,true);content=lessonField(t,"example");}
        text(content,19,WHITE,false);speak("Dengarkan materi",content,true,null);
        String label=stage==0?"Lanjut ke rumus":stage==1?"Lanjut ke contoh":"Mulai latihan materi ini";
        button(label,()->{if(stage<2){stage++;lesson();}else startPractice(true);});
    }
    void startPractice(boolean guided){stage=guided?3:4;exam=false;queue.clear();answers.clear();marks.clear();index=0;JSONObject t=material();JSONArray qs=t.optJSONArray("questions");if(guided){for(int i=0;i<qs.length();i++)queue.add(new Q(qs.optJSONObject(i),t,chapter,"Easy"));}else if(difficulty.equals("Mixed")){for(int i=0;i<qs.length();i++){JSONObject q=qs.optJSONObject(i);String kind=q.optString("kind");queue.add(new Q(q,t,chapter,kind.equals("cloze")?"Normal":kind.equals("id_to_jp")?"Hard":"Easy"));}}else addMaterial(queue,t,chapter,difficulty);if(queue.isEmpty()){topicDone();return;}Collections.shuffle(queue,rng);ask();}
    void addMaterial(ArrayList<Q> dest,JSONObject t,int ch,String diff){JSONArray qa=t.optJSONArray("questions");for(int i=0;i<qa.length();i++){JSONObject q=qa.optJSONObject(i);String kind=q.optString("kind");if(diff.equals("Easy")||diff.equals("Mixed"))dest.add(new Q(q,t,ch,"Easy"));if((diff.equals("Normal")||diff.equals("Mixed"))&&kind.equals("cloze"))dest.add(new Q(q,t,ch,"Normal"));if((diff.equals("Hard")||diff.equals("Mixed"))&&kind.equals("id_to_jp"))dest.add(new Q(q,t,ch,"Hard"));}}
    void examSettings(){page("examsettings","Ujian Bunpou",path);String[] scopes={"Satu bab/unit","Rentang bab/unit","Pilih beberapa bab/unit","Semua bab/unit"};choose("Cakupan ujian",scopes,scope,i->{if(scope!=i){scope=i;selectionPanel();}});selectionPanel();options();choose("Urutan soal",new String[]{"Acak antar bab","Berurutan per bab"},randomOrder?0:1,i->randomOrder=i==0);int[] counts={10,20,30,50,100,-1};int pos=2;for(int i=0;i<counts.length;i++)if(counts[i]==limit)pos=i;choose("Jumlah soal",new String[]{"10","20","30","50","100","Seluruh bank soal"},pos,i->limit=counts[i]);check("Prioritaskan materi yang sering salah",prioritize,v->prioritize=v);button("Lanjutkan ujian tersimpan",()->{if(!restore(path+":exam"))Toast.makeText(this,"Tidak ada ujian tersimpan",Toast.LENGTH_SHORT).show();});button("Mulai ujian",this::startExam);}
    LinearLayout selection;
    void selectionPanel(){if(!"examsettings".equals(screen))return;if(selection!=null&&selection.getParent()==root)root.removeView(selection);selection=new LinearLayout(this);selection.setOrientation(1);int where=Math.min(root.getChildCount(),6);root.addView(selection,where);
        if(scope==3){selected.clear();for(int i=0;i<units.length();i++)selected.add(i);TextView label=new TextView(this);label.setText("Seluruh "+units.length()+" bab/unit");label.setTextColor(WHITE);selection.addView(label);return;}
        if(scope==2){for(int i=0;i<units.length();i++){final int ch=i;CheckBox cb=new CheckBox(this);cb.setText(name(i));cb.setTextColor(WHITE);cb.setChecked(selected.contains(i));selection.addView(cb);cb.setOnCheckedChangeListener((b,v)->{if(v)selected.add(ch);else selected.remove(ch);});}return;}
        int first=selected.isEmpty()?0:selected.first(),last=selected.isEmpty()?0:selected.last();selected.clear();for(int i=first;i<=(scope==0?first:last);i++)selected.add(i);
        String[] labels=new String[units.length()];for(int i=0;i<labels.length;i++)labels[i]=name(i);
        Spinner a=new Spinner(this),b=new Spinner(this);for(Spinner s:new Spinner[]{a,b}){ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(ad);}selection.addView(a);a.setSelection(first);if(scope==1){selection.addView(b);b.setSelection(last);}
        AdapterView.OnItemSelectedListener l=new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){if(!"examsettings".equals(screen)||a.getParent()!=selection)return;int start=a.getSelectedItemPosition(),end=scope==0?start:Math.max(start,b.getSelectedItemPosition());if(scope==1&&b.getSelectedItemPosition()<start)b.setSelection(start);selected.clear();for(int i=start;i<=end;i++)selected.add(i);}};a.setOnItemSelectedListener(l);b.setOnItemSelectedListener(l);}
    void startExam(){if(selected.isEmpty()){Toast.makeText(this,"Pilih minimal satu bab",Toast.LENGTH_SHORT).show();return;}exam=true;stage=0;queue.clear();answers.clear();marks.clear();index=0;ArrayList<ArrayList<Q>> groups=new ArrayList<>();for(int ch:selected){ArrayList<Q> g=new ArrayList<>();for(int i=0;i<ids(ch).length();i++){JSONObject t=source.get(ids(ch).optString(i));if(difficulty.equals("Mixed")){JSONArray qs=t.optJSONArray("questions");for(int n=0;n<qs.length();n++){JSONObject q=qs.optJSONObject(n);String kind=q.optString("kind");g.add(new Q(q,t,ch,kind.equals("cloze")?"Normal":kind.equals("id_to_jp")?"Hard":"Easy"));}}else addMaterial(g,t,ch,difficulty);}Collections.shuffle(g,rng);if(prioritize)g.sort((a,b)->Integer.compare(prefs.getInt("miss:"+b.id,0),prefs.getInt("miss:"+a.id,0)));groups.add(g);}
        Set<String> seen=new HashSet<>();int cursor=0;boolean more=true;while(more&&(limit<0||queue.size()<limit)){more=false;for(ArrayList<Q> g:groups){if(cursor<g.size()){more=true;Q q=g.get(cursor);if(seen.add(q.q.optString("id")))queue.add(q);if(limit>0&&queue.size()>=limit)break;}}cursor++;}
        if(queue.isEmpty()){Toast.makeText(this,"Bank soal belum tersedia untuk pilihan ini",Toast.LENGTH_LONG).show();return;}if(randomOrder)Collections.shuffle(queue,rng);else queue.sort(Comparator.comparingInt(q->q.ch));ask();}
    String expected(Q q){return q.q.optJSONArray("options_id").optString(q.q.optInt("answer"));}
    String option(Q q,int i){String a=q.q.optJSONArray("options_id").optString(i),b=q.q.optJSONArray("options_ja").optString(i);return lang.equals("ja")?b:lang.equals("both")&&!a.equals(b)?a+" / "+b:a;}
    String prompt(Q q){String s=field(q.q,"question");if(q.type.equals("Normal"))return s.replace("Pilih","Isi");if(q.type.equals("Hard"))return "Terjemahkan ke bahasa Jepang. Gunakan pola "+q.t.optString("title_ja")+"\n"+s.substring(s.lastIndexOf('\n')+1);return s;}
    String norm(String s){return java.text.Normalizer.normalize(RubyText.plain(s),java.text.Normalizer.Form.NFKC).replaceAll("[\\s\\p{Punct}、。！？]+","").toLowerCase(Locale.ROOT);}
    String kana(String s){return RubyText.plain(s.replaceAll("\\{([^|{}]+)\\|([^{}]+)\\}","$2").replaceAll("[\\p{IsHan}々]+[（(]([\\p{IsHiragana}\\p{IsKatakana}ー・]+)[）)]","$1"));}
    boolean matches(Q q,String value){String answer=expected(q),n=norm(value);if(n.isEmpty())return false;return n.equals(norm(answer))||n.equals(norm(kana(answer)))||n.equals(norm(q.q.optJSONArray("options_ja").optString(q.q.optInt("answer"))));}
    void ask(){if(index>=queue.size()){if(exam)result(true);else if(stage==3)startPractice(false);else topicDone();return;}locked=false;entry=null;choiceOrder.clear();save(exam?path+":exam":key()+":guided");Q q=queue.get(index);page("question",exam?"Ujian Bunpou":stage==3?"Belajar terpandu · Latihan dengan petunjuk":"Belajar terpandu · Latihan mandiri",name(q.ch)+" · "+q.type+" · Soal "+(index+1)+"/"+queue.size());ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(queue.size());p.setProgress(index);p.setProgressTintList(ColorStateList.valueOf(GREEN));root.addView(p,new LinearLayout.LayoutParams(-1,dp(7)));gap(16);text(prompt(q),21,WHITE,true);gap(14);
        StringBuilder audio=new StringBuilder(prompt(q)); if(q.type.equals("Easy")){for(int i=0;i<q.q.optJSONArray("options_id").length();i++)choiceOrder.add(i);Collections.shuffle(choiceOrder,rng);for(int i=0;i<choiceOrder.size();i++){int opt=choiceOrder.get(i);String s=option(q,opt);button((i+1)+". "+s,()->submit(s,opt==q.q.optInt("answer")));audio.append("\nPilihan ").append(i+1).append(". ").append(s);}}
        else{entry=new EditText(this);entry.setTextColor(WHITE);entry.setHintTextColor(MUTED);entry.setHint("Ketik jawaban Jepang");entry.setSingleLine(false);root.addView(entry,new LinearLayout.LayoutParams(-1,-2));button("Kirim jawaban",()->{String v=entry.getText().toString();if(!v.trim().isEmpty())submit(v,matches(q,v));});}
        if(!exam&&stage==3)button("Petunjuk",()->new AlertDialog.Builder(this).setMessage(RubyText.plain(field(q.t,"theory"))).setPositiveButton("Tutup",null).show());
        if(spoken)button("🎙 Jawab dengan suara",this::listen);speak("Dengarkan soal",audio.toString(),true,spoken?this::listen:null);button("Lewati",()->submit("—",false));}
    void listen(){if(!spoken||locked||!screen.equals("question"))return;if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},44);return;}if(!SpeechRecognizer.isRecognitionAvailable(this)){Toast.makeText(this,"Pengenalan suara tidak tersedia; gunakan layar",Toast.LENGTH_SHORT).show();return;}stopMic();int token=pageToken;try{recognizer=SpeechRecognizer.createSpeechRecognizer(this);recognizer.setRecognitionListener(new RecognitionListener(){public void onReadyForSpeech(Bundle b){}public void onBeginningOfSpeech(){}public void onRmsChanged(float f){}public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){}public void onError(int e){if(token==pageToken)Toast.makeText(BunpouActivity.this,"Suara belum dikenali; coba lagi",Toast.LENGTH_SHORT).show();}public void onPartialResults(Bundle b){}public void onEvent(int e,Bundle b){}public void onResults(Bundle b){if(token!=pageToken||locked)return;ArrayList<String> r=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(r==null||r.isEmpty())return;Q q=queue.get(index);for(String v:r){if(q.type.equals("Easy")){String n=v.toLowerCase(Locale.ROOT).replace("pilihan","").trim();int num=Arrays.asList("satu","dua","tiga","empat").indexOf(n)+1;try{num=Integer.parseInt(n);}catch(Exception ignored){}if(num>0&&num<=choiceOrder.size()){int opt=choiceOrder.get(num-1);submit(option(q,opt),opt==q.q.optInt("answer"));return;}}else if(matches(q,v)){submit(v,true);return;}}if(!q.type.equals("Easy")){entry.setText(r.get(0));Toast.makeText(BunpouActivity.this,"Periksa hasil suara atau kirim jawaban",Toast.LENGTH_SHORT).show();}else Toast.makeText(BunpouActivity.this,"Ucapkan nomor pilihan",Toast.LENGTH_SHORT).show();}});Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,queue.get(index).type.equals("Easy")?"id-ID":"ja-JP");i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,5);recognizer.startListening(i);}catch(Exception e){Toast.makeText(this,"Mikrofon tidak tersedia",Toast.LENGTH_SHORT).show();}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==44&&g.length>0&&g[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)listen();}
    void stopMic(){if(recognizer!=null){recognizer.cancel();recognizer.destroy();recognizer=null;}}
    void submit(String answer,boolean ok){if(locked)return;locked=true;voice.stop();stopMic();Q q=queue.get(index);answers.add(answer);marks.add(ok);if(!ok)prefs.edit().putInt("miss:"+q.id,prefs.getInt("miss:"+q.id,0)+1).apply();index++;save(exam?path+":exam":key()+":guided");if(exam){ask();return;}page("feedback",ok?"Benar!":"Belum tepat",name(q.ch));text("Jawaban: "+expected(q),21,ok?GREEN:RED,true);text(field(q.q,"explanation"),17,WHITE,false);
        if(q.type.equals("Hard")&&!ok){text("Jika kalimatmu benar dengan variasi yang berbeda, bandingkan dengan contoh. Pemeriksaan otomatis masih terbatas.",14,MUTED,false);}
        Runnable next=this::ask;button("Lanjut",next);speak("Dengarkan pembahasan",expected(q)+"\n"+field(q.q,"explanation"),true,spoken?next:null);}
    void topicDone(){
        exam=false;int correct=0;for(boolean b:marks)if(b)correct++;
        int score=marks.isEmpty()?0:100*correct/marks.size();
        prefs.edit().putInt(topicKey(chapter,topic),score).putInt(key()+":next",topic+1).remove(key()+":guided").apply();
        int finished=topic;stage=5;
        page("reinforce","Materi selesai",name(chapter)+" · "+score+"%");
        text(field(material(),"theory"),17,WHITE,false);
        if(score<80)text("Kamu bisa mengulang materi untuk memperkuat pemahaman.",15,MUTED,false);
        button("Ulangi materi",()->{topic=finished;resetGuided();lesson();});
        button(finished+1<ids(chapter).length()?"Materi berikutnya":"Selesaikan bab",()->{
            if(finished+1<ids(chapter).length()){topic=finished+1;resetGuided();lesson();}
            else chapterDone();
        });
        speak("Dengarkan penguatan",field(material(),"theory"),true,null);
    }
    void chapterDone(){
        exam=false;prefs.edit().remove(key()+":guided").apply();
        int completed=complete(chapter),total=ids(chapter).length();
        page("guided_done",completed==total?"Bab selesai dipelajari":"Ringkasan belajar",name(chapter)+" · "+completed+"/"+total+" materi selesai");
        int sum=0;for(int i=0;i<total;i++){
            String k=topicKey(chapter,i);boolean done=prefs.contains(k);int score=prefs.getInt(k,0);
            if(done)sum+=score;
            text(title(source.get(ids(chapter).optString(i)))+" · "+(done?score+"%":"Belum dipelajari"),16,done?GREEN:MUTED,false);
        }
        if(completed>0)text("Rata-rata latihan: "+(sum/completed)+"%",22,GREEN,true);
        if(completed<total)button("Lanjutkan materi yang belum dipelajari",this::resumeChapter);
        else if(chapter+1<units.length())button("Lanjut bab berikutnya · "+name(chapter+1),()->{chapter++;resetGuided();topic=0;lesson();});
        else text("Kamu telah mencapai bab terakhir jalur ini.",17,GREEN,true);
        button("Ulangi bab",()->{resetGuided();topic=0;lesson();});
        button("Daftar bab",()->chapters(false));
    }
    void result(boolean saveHistory){int right=0;for(boolean b:marks)if(b)right++;final int pct=queue.isEmpty()?0:100*right/queue.size();prefs.edit().remove(path+":exam").apply();if(saveHistory)record(pct);page("result",pct>=80?"LULUS":"TIDAK LULUS",path+" · "+difficulty);text(pct+"%",56,pct>=80?GREEN:RED,true);text(right+" dari "+queue.size()+" benar",18,WHITE,false);String pose=pct>=80?"proud":"confused";ImageView art=new ImageView(this);art.setAdjustViewBounds(true);art.setScaleType(ImageView.ScaleType.FIT_CENTER);try(InputStream in=getAssets().open("hime/result_"+pose+".png")){art.setImageBitmap(BitmapFactory.decodeStream(in));}catch(IOException ignored){try(InputStream in=new android.util.Base64InputStream(getAssets().open("voice_guide.b64"),android.util.Base64.DEFAULT)){art.setImageBitmap(BitmapFactory.decodeStream(in));}catch(IOException e){}}art.setContentDescription("Kuro Hime "+pose);root.addView(art,new LinearLayout.LayoutParams(-1,dp(220)));String message=pct==100?"Sempurna!":pct>=80?"Selamat! Aku bangga padamu!":"Jangan menyerah. Kita belajar lagi, ya!";text(message,19,WHITE,true);
        if(pct<80)art.setOnClickListener(v->{try(InputStream in=getAssets().open("hime/result_encourage.png")){art.setImageBitmap(BitmapFactory.decodeStream(in));}catch(IOException ignored){}});int band=ZetaResults.band(right,queue.size()),variation=ZetaResults.pickVariation(rng,prefs.getInt("result:"+band,0));prefs.edit().putInt("result:"+band,variation).apply();HybridVoice.Part clip=HybridVoice.part(ZetaResults.path(band,variation),message,HybridVoice.ID);button("Dengarkan Kuro Hime",()->voice.play(clip));if(spoken&&saveHistory)voice.play(clip);
        TreeMap<Integer,int[]> breakdown=new TreeMap<>();for(int i=0;i<queue.size();i++){Q q=queue.get(i);int[] a=breakdown.computeIfAbsent(q.ch,k->new int[2]);a[1]++;if(marks.get(i))a[0]++;}for(Map.Entry<Integer,int[]> e:breakdown.entrySet())text(name(e.getKey())+": "+e.getValue()[0]+"/"+e.getValue()[1],18,e.getValue()[0]*100>=80*e.getValue()[1]?GREEN:RED,false);
        button("Lihat pembahasan",this::review);button("Ulangi soal yang salah",()->{ArrayList<Q> wrong=new ArrayList<>();for(int i=0;i<queue.size();i++)if(!marks.get(i))wrong.add(queue.get(i));if(wrong.isEmpty()){Toast.makeText(this,"Tidak ada kesalahan",Toast.LENGTH_SHORT).show();return;}queue.clear();queue.addAll(wrong);marks.clear();answers.clear();index=0;ask();});button("Ujian ulang (acak)",this::startExam);button("Kembali ke menu",this::menu);}
    void review(){page("review","Pembahasan",path);for(int i=0;i<queue.size();i++){Q q=queue.get(i);text((i+1)+". "+name(q.ch)+" — "+title(q.t),17,marks.get(i)?GREEN:RED,true);text(prompt(q)+"\nJawabanmu: "+answers.get(i)+"\nJawaban: "+expected(q)+"\n"+field(q.q,"explanation"),16,WHITE,false);if(!marks.get(i))button("Pelajari kembali pola ini",()->{new AlertDialog.Builder(this).setTitle(RubyText.plain(title(q.t))).setMessage(RubyText.plain(field(q.t,"theory")+"\n\n"+field(q.t,"example"))).setPositiveButton("Tutup",null).show();});gap(16);}button("Kembali ke hasil",()->result(false));}
    void resultView(){page("resultback","Pembahasan selesai",path);button("Lihat pembahasan",this::review);button("Ujian ulang",this::startExam);button("Menu",this::menu);}
    void record(int pct){try{JSONArray a=new JSONArray(prefs.getString(path+":history","[]"));JSONObject r=new JSONObject();r.put("date",System.currentTimeMillis());r.put("score",pct);r.put("difficulty",difficulty);r.put("questions",queue.size());a.put(r);prefs.edit().putString(path+":history",a.toString()).apply();}catch(Exception ignored){}}
    void history(){page("history","Progres dan riwayat",path);for(int ch=0;ch<units.length();ch++)text(name(ch)+": "+complete(ch)+"/"+ids(ch).length()+" materi ("+difficulty+")",15,WHITE,false);gap(15);text("Riwayat ujian",21,GREEN,true);try{JSONArray a=new JSONArray(prefs.getString(path+":history","[]"));for(int i=a.length()-1;i>=0;i--){JSONObject r=a.getJSONObject(i);text(android.text.format.DateFormat.format("dd MMM yyyy HH:mm",r.getLong("date"))+" · "+r.optString("difficulty")+" · "+r.optInt("score")+"% · "+r.optInt("questions")+" soal",15,WHITE,false);}}catch(Exception ignored){}}
    void save(String k){try{JSONObject st=new JSONObject();st.put("chapter",chapter);st.put("topic",topic);st.put("stage",stage);st.put("exam",exam);st.put("difficulty",difficulty);st.put("spoken",spoken);st.put("index",index);JSONArray items=new JSONArray();for(Q q:queue){JSONObject o=new JSONObject();o.put("qid",q.q.optString("id"));o.put("ch",q.ch);o.put("type",q.type);items.put(o);}st.put("queue",items);st.put("answers",new JSONArray(answers));st.put("marks",new JSONArray(marks));st.put("selected",new JSONArray(selected));prefs.edit().putString(k,st.toString()).apply();}catch(Exception ignored){}}
    boolean restore(String k){String raw=prefs.getString(k,"");if(raw.isEmpty())return false;try{JSONObject st=new JSONObject(raw);boolean guided=k.endsWith(":guided");if(guided&&(st.optBoolean("exam",true)||st.optInt("chapter",-1)!=chapter||st.optInt("topic",-1)<0||st.optInt("topic",-1)>=ids(chapter).length()||st.optInt("stage",-1)<0||st.optInt("stage",-1)>4))return false;chapter=st.getInt("chapter");topic=st.getInt("topic");stage=st.getInt("stage");exam=st.getBoolean("exam");difficulty=st.getString("difficulty");spoken=st.getBoolean("spoken");index=st.getInt("index");queue.clear();answers.clear();marks.clear();selected.clear();JSONArray u=st.getJSONArray("selected");for(int i=0;i<u.length();i++)selected.add(u.getInt(i));JSONArray a=st.getJSONArray("queue");for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);String qid=o.getString("qid");if(!questions.containsKey(qid))return false;if(guided&&(o.getInt("ch")!=chapter||questionTopics.get(qid)!=material()||stage<3))return false;queue.add(new Q(questions.get(qid),questionTopics.get(qid),o.getInt("ch"),o.getString("type")));}a=st.getJSONArray("answers");for(int i=0;i<a.length();i++)answers.add(a.getString(i));a=st.getJSONArray("marks");for(int i=0;i<a.length();i++)marks.add(a.getBoolean(i));if(index<0||index>queue.size()||answers.size()!=index||marks.size()!=index)return false;if(queue.isEmpty()){if(!guided||stage>2)return false;lesson();}else ask();return true;}catch(Exception e){return false;}}
    @Override public void onBackPressed(){pageToken++;voice.stop();stopMic();switch(screen){case "home":finish();break;case "menu":home();break;case "chapter":case "summary":case "picker":chapters(false);break;case "lesson":case "feedback":case "reinforce":case "guided_done":chapterMenu();break;case "question":if(exam)examSettings();else chapterMenu();break;case "review":result(false);break;default:menu();}}
    @Override protected void onPause(){pageToken++;voice.stop();stopMic();super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);voice.close();stopMic();super.onDestroy();}
}

package id.kanjimaster;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

public class CourseActivity extends Activity {
    private static final int BG=0xff111820,PANEL=0xff1b2631,BORDER=0xff354653,WHITE=0xfff1f5f9,MUTED=0xffb5c1cd,GREEN=0xff8be0bc,RED=0xffff9292;
    private LinearLayout root; private ScrollView scroll; private SharedPreferences prefs;
    private JSONArray chapters; private String course, lang="id", path="", mode="guided", screen="menu"; private boolean furigana=true;
    private JSONObject chapter; private int subIndex,questionIndex,correct,total; private boolean evaluation;
    private final ArrayList<JSONObject> queue=new ArrayList<>();
    private final Random random=new Random(); private String activeKey="";
    private boolean answered,spokenMode;
    private HybridVoice voice;
    @Override public void onCreate(Bundle state){super.onCreate(state);voice=new HybridVoice(this);course="ssw".equals(getIntent().getStringExtra("course"))?"ssw":"bunpou";prefs=getSharedPreferences("course_progress_phase9_v1",MODE_PRIVATE);
        lang=prefs.getString(course+":lang","id");furigana=prefs.getBoolean(course+":furigana",true);
        try(BufferedReader b=new BufferedReader(new InputStreamReader(getAssets().open("courses/"+course+".json"),"UTF-8"))){StringBuilder a=new StringBuilder();String line;while((line=b.readLine())!=null)a.append(line);chapters=new JSONObject(a.toString()).getJSONArray("chapters");}catch(Exception e){Toast.makeText(this,"Materi tidak dapat dibuka",Toast.LENGTH_LONG).show();finish();return;}menu();}
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int c,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(15));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
    void page(String name,String title,String desc){voice.stop();screen=name;scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(15),dp(20),dp(30));scroll.addView(root);setContentView(scroll);scroll.requestApplyInsets();
        Button back=new Button(this);back.setText("‹ Kembali");back.setAllCaps(false);back.setTextColor(MUTED);back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);back.setBackground(bg(PANEL,BORDER));root.addView(back,new LinearLayout.LayoutParams(-1,dp(44)));back.setOnClickListener(v->onBackPressed());gap(20);text(root,title,28,WHITE,true);if(!desc.isEmpty())text(root,desc,14,MUTED,false);gap(18);}
    TextView text(LinearLayout dst,String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(3),1);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);dst.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;}
    void gap(int n){root.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    Button button(String title,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextColor(WHITE);b.setTextSize(15);b.setMinHeight(dp(50));b.setPadding(dp(13),dp(12),dp(13),dp(12));b.setBackground(bg(PANEL,BORDER));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(10);root.addView(b,l);b.setOnClickListener(v->action.run());return b;}
    void card(String title,String body,Runnable action){LinearLayout item=new LinearLayout(this);item.setOrientation(1);item.setPadding(dp(16),dp(17),dp(16),dp(17));item.setBackground(bg(PANEL,BORDER));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(11);root.addView(item,p);text(item,title,19,WHITE,true);text(item,body,14,MUTED,false);if(action!=null){item.setClickable(true);item.setFocusable(true);item.setOnClickListener(v->action.run());}}
    void menu(){page("menu",course.equals("ssw")?"SSW — Pengolahan makanan":"Bunpou 文法","Phase 9 · Materi pendamping (preview)");if(course.equals("ssw")){card("Belajar Terpandu","Teori → latihan → pembahasan → evaluasi akhir",()->selectMode("guided"));card("Pelajari Modul","Baca seluruh submateri dalam bab",()->selectMode("read"));card("Latihan per Bab","Latihan soal acak dan pembahasan",()->selectMode("quiz"));card("Kosakata kerja","Istilah Jepang dan arti Indonesia",()->glossary());button("Referensi resmi OTAFF",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://otaff.or.jp/tokutei/insyoku-1/materials/")));}catch(Exception e){Toast.makeText(this,"Buka situs OTAFF dari browser.",Toast.LENGTH_LONG).show();}});}else{card("Pelajari pola kalimat","Contoh Jepang, bacaan, arti, dan latihan",()->selectMode("guided"));card("Baca materi","Pola dan contoh tanpa ujian",()->selectMode("read"));card("Latihan grammar","Soal pilihan ganda dan penjelasan",()->selectMode("quiz"));}
        gap(8);text(root,"Pengaturan bahasa",17,GREEN,true);
        Spinner language=new Spinner(this);String[] labels={"Indonesia","Bilingual","Jepang"};ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,labels);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);language.setAdapter(a);root.addView(language,new LinearLayout.LayoutParams(-1,dp(48)));language.setSelection(lang.equals("ja")?2:lang.equals("both")?1:0);language.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int pos,long id){lang=new String[]{"id","both","ja"}[pos];prefs.edit().putString(course+":lang",lang).apply();}});
        CheckBox f=new CheckBox(this);f.setText("Tampilkan bacaan (furigana dalam kurung)");f.setTextColor(WHITE);f.setChecked(furigana);root.addView(f);f.setOnCheckedChangeListener((b,c)->{furigana=c;prefs.edit().putBoolean(course+":furigana",c).apply();});}
    void selectMode(String m){mode=m;page("mode","Pilih mode belajar","Atur sebelum memulai sesi.");card("Manual","Baca dan jawab melalui layar; tidak ada batas waktu/nyawa.",()->{spokenMode=false;choosePath();});card("Mode Voice","Dengarkan teori, soal, pilihan dan pembahasan dengan hybrid Zeta / TTS. Pilih jawaban di layar.",()->{spokenMode=true;choosePath();});}
    void choosePath(){if(course.equals("ssw")){path="SSW";listChapters();return;}page("paths","Pilih referensi","Materi orisinal pendamping, bukan salinan buku atau daftar resmi.");for(String p:new String[]{"Minna no Nihongo I","Minna no Nihongo II","JLPT N5","JLPT N4","JLPT N3","JLPT N2","JLPT N1"})card(p,p.startsWith("Minna")?"Pola yang relevan (bukan urutan bab buku)":"Materi tingkat "+p.substring(5),()->{path=p;listChapters();});}
    boolean visible(JSONObject c){if(course.equals("ssw"))return true;String level=c.optString("level");return path.equals("JLPT "+level)||(path.endsWith(" I")&&level.equals("N5"))||(path.endsWith(" II")&&level.equals("N4"));}
    String local(JSONObject ob,String k){String id=ob.optString(k+"_id"),ja=ob.optString(k+"_ja");if(!furigana)ja=ja.replaceAll("（[^）]*）","");if(ja.isEmpty())return id;return lang.equals("ja")?ja:lang.equals("both")?id+"\n"+ja:id;}
    void addField(List<HybridVoice.Part> out,JSONObject row,String field){
        if(!lang.equals("ja")||row.optString(field+"_ja").isEmpty())HybridVoice.mixed(out,row.optString(field+"_id"),HybridVoice.ID);
        if(!lang.equals("id"))HybridVoice.mixed(out,row.optString(field+"_ja"),HybridVoice.JA);
    }
    void addChoice(List<HybridVoice.Part> out,JSONObject row,int i){
        JSONArray id=row.optJSONArray("options_id"),ja=row.optJSONArray("options_ja");
        String a=id==null?"":id.optString(i),b=ja==null?"":ja.optString(i);
        if(!lang.equals("ja")||b.isEmpty())HybridVoice.mixed(out,a,HybridVoice.ID);
        if(!lang.equals("id")&&!b.isEmpty()&&(!a.equals(b)||lang.equals("ja")))HybridVoice.mixed(out,b,HybridVoice.JA);
    }
    void listenButton(String title,List<HybridVoice.Part> sequence,boolean auto){
        if(sequence.isEmpty())return;
        HybridVoice.Part[] parts=sequence.toArray(new HybridVoice.Part[0]);
        button(title,()->voice.play(parts));
        if(auto&&spokenMode)voice.play(parts);
    }
    ArrayList<HybridVoice.Part> theoryAudio(JSONObject t){
        ArrayList<HybridVoice.Part> out=new ArrayList<>();addField(out,t,"title");addField(out,t,"theory");addField(out,t,"example");return out;
    }
    String key(JSONObject c){return course+":"+c.optString("id")+":"+mode;}
    void listChapters(){page("chapters",course.equals("ssw")?"Pilih bab":path,mode.equals("guided")?"Belajar terpandu":mode.equals("read")?"Pelajari materi":"Latihan per bab");
        for(int i=0;i<chapters.length();i++){JSONObject c=chapters.optJSONObject(i);if(c==null||!visible(c))continue;String k=key(c);String desc=c.optJSONArray("topics").length()+" submateri";if(prefs.getBoolean(k+":complete",false))desc+="  ·  Selesai";else if(prefs.contains(k+":sub")||prefs.contains(k+":checkpoint"))desc+="  ·  Ada progres";card(local(c,"title"),desc,()->openChapter(c));}}
    JSONArray topics(){return chapter.optJSONArray("topics");}
    JSONObject topic(){return topics().optJSONObject(subIndex);}
    void openChapter(JSONObject c){chapter=c;activeKey=key(c);subIndex=0;questionIndex=correct=total=0;evaluation=false;queue.clear();if(mode.equals("read")){read();return;}
        int saved=prefs.getInt(activeKey+":sub",0);String checkpoint=prefs.getString(activeKey+":checkpoint","");
        if((!checkpoint.isEmpty()||saved>0)&&!prefs.getBoolean(activeKey+":complete",false)){
            new AlertDialog.Builder(this).setTitle("Lanjutkan belajar?").setMessage("Progres terakhir tersimpan.").setPositiveButton("Lanjut",(d,w)->{if(!checkpoint.isEmpty()&&restoreCheckpoint(checkpoint))return;if(mode.equals("quiz")||saved>=topics().length()){beginEvaluation(true);return;}subIndex=Math.max(0,saved);theory();}).setNegativeButton("Ulang dari awal",(d,w)->{prefs.edit().remove(activeKey+":sub").remove(activeKey+":checkpoint").apply();startFresh();}).setOnCancelListener(d->listChapters()).show();
        }else startFresh();}
    void startFresh(){if(mode.equals("quiz")){beginEvaluation(false);return;}subIndex=0;theory();}
    void checkpoint(int next){try{JSONObject state=new JSONObject();state.put("sub",subIndex);state.put("evaluation",evaluation);state.put("index",next);state.put("correct",correct);JSONArray items=new JSONArray();for(JSONObject q:queue)items.put(q);state.put("queue",items);prefs.edit().putBoolean(activeKey+":complete",false).putString(activeKey+":checkpoint",state.toString()).apply();}catch(JSONException ignored){}}
    boolean restoreCheckpoint(String saved){try{JSONObject state=new JSONObject(saved);JSONArray items=state.getJSONArray("queue");queue.clear();for(int i=0;i<items.length();i++)queue.add(items.getJSONObject(i));if(queue.isEmpty())return false;subIndex=state.getInt("sub");evaluation=state.getBoolean("evaluation");questionIndex=state.getInt("index");correct=state.getInt("correct");total=questionIndex;if(questionIndex<0||questionIndex>queue.size()||subIndex<0||subIndex>=topics().length())return false;ask();return true;}catch(Exception e){return false;}}
    void read(){page("read",local(chapter,"title"),"Pelajari modul · "+topics().length()+" submateri");ArrayList<HybridVoice.Part> all=new ArrayList<>();for(int n=0;n<topics().length();n++)all.addAll(theoryAudio(topics().optJSONObject(n)));listenButton("Dengarkan seluruh bab",all,true);for(int i=0;i<topics().length();i++){JSONObject t=topics().optJSONObject(i);card(local(t,"title"),local(t,"theory"),null);if(!t.optString("example_id").isEmpty())text(root,local(t,"example"),15,GREEN,false);listenButton("Dengarkan submateri",theoryAudio(t),false);gap(13);}button("Tandai selesai",()->{prefs.edit().putBoolean(activeKey+":complete",true).apply();listChapters();});}
    void theory(){prefs.edit().putInt(activeKey+":sub",subIndex).putBoolean(activeKey+":complete",false).remove(activeKey+":checkpoint").apply();JSONObject t=topic();page("theory",local(t,"title"),"Submateri "+(subIndex+1)+"/"+topics().length()+" · "+local(chapter,"title"));card("Teori",local(t,"theory"),null);if(!t.optString("example_id").isEmpty())card("Contoh",local(t,"example"),null);listenButton("Dengarkan teori dan contoh",theoryAudio(t),true);button("Mulai latihan submateri",()->{evaluation=false;queue.clear();addQuestions(t);Collections.shuffle(queue,random);questionIndex=correct=total=0;ask();});}
    void addQuestions(JSONObject t){JSONArray q=t.optJSONArray("questions");for(int i=0;i<q.length();i++)queue.add(q.optJSONObject(i));}
    void beginEvaluation(boolean fromGuided){
        evaluation=true;queue.clear();
        JSONObject eval=chapter.optJSONObject("evaluation");
        if(course.equals("ssw") && fromGuided && eval!=null){
            HashSet<String> allowed=new HashSet<>();
            JSONArray ids=eval.optJSONArray("review_pool_topic_ids");
            if(ids!=null)for(int i=0;i<ids.length();i++)allowed.add(ids.optString(i));
            for(int i=0;i<topics().length();i++){
                JSONObject t=topics().optJSONObject(i);
                if(allowed.isEmpty()||allowed.contains(t.optString("id")))addQuestions(t);
            }
            Collections.shuffle(queue,random);
            int sample=Math.min(queue.size(),Math.max(0,eval.optInt("review_sample_count",5)));
            while(queue.size()>sample)queue.remove(queue.size()-1);
            JSONArray extra=eval.optJSONArray("questions");
            if(extra!=null)for(int i=0;i<extra.length();i++)queue.add(extra.optJSONObject(i));
        }else{
            for(int i=0;i<topics().length();i++)addQuestions(topics().optJSONObject(i));
        }
        Collections.shuffle(queue,random);questionIndex=correct=total=0;ask();
    }
    String choiceText(JSONObject q,int i){JSONArray id=q.optJSONArray("options_id"),ja=q.optJSONArray("options_ja");String a=id.optString(i),b=ja==null?"":ja.optString(i);if(!furigana)b=b.replaceAll("（[^）]*）","");return b.isEmpty()?a:lang.equals("ja")?b:lang.equals("both")?(a.equals(b)?a:a+" / "+b):a;}
    void ask(){if(questionIndex>=queue.size()){if(evaluation)result();else nextTopic();return;}checkpoint(questionIndex);answered=false;JSONObject q=queue.get(questionIndex);page("question",evaluation?"Evaluasi bab":"Latihan submateri","Soal "+(questionIndex+1)+"/"+queue.size());ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(queue.size());p.setProgress(questionIndex);p.setProgressTintList(ColorStateList.valueOf(GREEN));root.addView(p,new LinearLayout.LayoutParams(-1,dp(7)));gap(18);card(local(q,"question"),"",null);
        int right=q.optInt("answer");ArrayList<Integer> order=new ArrayList<>();for(int i=0;i<q.optJSONArray("options_id").length();i++)order.add(i);Collections.shuffle(order,random);ArrayList<Button> buttons=new ArrayList<>();for(int i:order){Button b=button(choiceText(q,i),()->{if(answered)return;answered=true;total++;if(i==right)correct++;checkpoint(questionIndex+1);for(Button other:buttons)other.setEnabled(false);feedback(q,i==right,right);});buttons.add(b);}ArrayList<HybridVoice.Part> spoken=new ArrayList<>();addField(spoken,q,"question");
        int label=1;for(int i:order){spoken.add(HybridVoice.say((lang.equals("ja")?"選択肢 ":"Pilihan ")+(label++),lang.equals("ja")?HybridVoice.JA:HybridVoice.ID));addChoice(spoken,q,i);}
        listenButton("Dengarkan soal dan pilihan",spoken,true);text(root,"Tidak ada batas waktu atau nyawa.",12,MUTED,false);}
    void feedback(JSONObject q,boolean ok,int answer){voice.stop();gap(12);text(root,ok?"Benar!":"Belum tepat",21,ok?GREEN:RED,true);card("Jawaban: "+choiceText(q,answer),local(q,"explanation"),null);
        ArrayList<HybridVoice.Part> spoken=new ArrayList<>();
        spoken.add(HybridVoice.part(ok?"hime/reactions/correct_01.m4a":"hime/reactions/reveal_01.m4a",ok?"正解！":"正解は",HybridVoice.JA));
        addChoice(spoken,q,answer);addField(spoken,q,"explanation");listenButton("Dengarkan pembahasan",spoken,true);
        button(questionIndex+1==queue.size()?"Selesai latihan":"Soal berikutnya",()->{questionIndex++;ask();});scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
    void nextTopic(){int score=queue.isEmpty()?0:Math.round(correct*100f/queue.size());prefs.edit().putInt(activeKey+":topic:"+subIndex,score).putInt(activeKey+":sub",subIndex+1).remove(activeKey+":checkpoint").apply();page("topicdone","Submateri selesai",correct+"/"+queue.size()+" jawaban benar");text(root,"Pembahasan telah ditampilkan pada setiap soal.",16,WHITE,false);gap(18);button("Ulangi submateri",()->theory());if(subIndex+1<topics().length())button("Submateri berikutnya",()->{subIndex++;theory();});else button("Evaluasi akhir bab",()->beginEvaluation(true));}
    void result(){int pct=queue.isEmpty()?0:Math.round(correct*100f/queue.size());prefs.edit().putBoolean(activeKey+":complete",true).putInt(activeKey+":best",Math.max(prefs.getInt(activeKey+":best",0),pct)).remove(activeKey+":sub").remove(activeKey+":checkpoint").apply();page("result","Evaluasi selesai",local(chapter,"title"));text(root,pct+"%",56,GREEN,true);text(root,correct+" dari "+queue.size()+" benar",18,WHITE,false);text(root,"Skor terbaik: "+prefs.getInt(activeKey+":best",0)+"%",15,MUTED,false);gap(20);button("Ulangi evaluasi",()->beginEvaluation(true));button("Kembali ke daftar bab",()->listChapters());}
    void glossary(){page("glossary","Kosakata kerja","Istilah dasar pengolahan makanan");for(int i=0;i<chapters.length();i++){JSONObject c=chapters.optJSONObject(i);JSONArray ts=c.optJSONArray("topics");for(int j=0;j<ts.length();j++){JSONObject t=ts.optJSONObject(j);String terms=t.optString("terms");if(!terms.isEmpty()){card(local(t,"title"),terms,null);ArrayList<HybridVoice.Part> audio=new ArrayList<>();HybridVoice.mixed(audio,terms,HybridVoice.ID);listenButton("Dengarkan istilah",audio,false);}}}}
    @Override protected void onPause(){voice.stop();super.onPause();}
    @Override protected void onDestroy(){if(voice!=null)voice.close();super.onDestroy();}
    @Override public void onBackPressed(){voice.stop();switch(screen){case "menu":finish();break;case "mode":case "glossary":menu();break;case "paths":selectMode(mode);break;case "chapters":if(course.equals("ssw"))selectMode(mode);else choosePath();break;case "read":case "theory":case "result":listChapters();break;case "question":case "topicdone":new AlertDialog.Builder(this).setTitle("Keluar dari latihan?").setMessage("Progres jawaban tersimpan. Lanjutkan dari soal berikutnya saat membuka bab ini lagi.").setPositiveButton("Keluar",(d,w)->listChapters()).setNegativeButton("Lanjut",null).show();break;default:menu();}}
}

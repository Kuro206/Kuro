package id.kanjimaster;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class StudyHomeActivity extends Activity {
    static final int BG=0xff111820, PANEL=0xff1b2631, BORDER=0xff354653, WHITE=0xfff1f5f9, MUTED=0xffb5c1cd, GREEN=0xff8be0bc;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));d.setStroke(dp(1),stroke);return d;}
    @Override public void onCreate(Bundle b){super.onCreate(b);show();}
    void show(){
        ScrollView s=new ScrollView(this);s.setFillViewport(true);s.setBackgroundColor(BG);
        s.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        LinearLayout r=new LinearLayout(this);r.setOrientation(1);r.setPadding(dp(22),dp(32),dp(22),dp(28));s.addView(r);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.ic_kuro);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(82),dp(82));lp.gravity=Gravity.CENTER_HORIZONTAL;r.addView(logo,lp);
        TextView h=label("Kuro Study",32,WHITE,true);h.setGravity(Gravity.CENTER);r.addView(h);
        TextView sub=label("Pilih kategori belajar",15,MUTED,false);sub.setGravity(Gravity.CENTER);r.addView(sub);space(r,30);
        card(r,"漢字","Kanji","Minna I & II · Kanji dan kosakata JLPT N5–N1",0xffa78bfa,()->startActivity(new Intent(this,JlptActivity.class)));
        card(r,"文法","Bunpou","Pola kalimat · Materi dan latihan JLPT",0xff60a5fa,()->course("bunpou"));
        card(r,"食品","SSW — Tokutei Ginou","Pengolahan makanan dan minuman",GREEN,()->course("ssw"));
        space(r,18);TextView foot=label("V4.0 Preview · Bunpou",12,MUTED,false);foot.setGravity(Gravity.CENTER);r.addView(foot);
        setContentView(s);s.requestApplyInsets();
    }
    void course(String c){startActivity(new Intent(this,"bunpou".equals(c)?BunpouActivity.class:CourseActivity.class).putExtra("course",c));}
    TextView label(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextColor(color);v.setTextSize(size);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    void space(LinearLayout r,int n){r.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
    void card(LinearLayout r,String icon,String title,String desc,int accent,Runnable click){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(16),dp(20),dp(14),dp(20));row.setBackground(shape(PANEL,BORDER));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(13);r.addView(row,p);
        TextView mark=label(icon,25,accent,true);mark.setGravity(Gravity.CENTER);row.addView(mark,new LinearLayout.LayoutParams(dp(58),dp(60)));
        LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(10),0,dp(8),0);row.addView(body,new LinearLayout.LayoutParams(0,-2,1));body.addView(label(title,21,WHITE,true));body.addView(label(desc,14,MUTED,false));
        row.addView(label("›",30,accent,true));row.setFocusable(true);row.setClickable(true);row.setContentDescription(title+", "+desc);row.setOnClickListener(v->click.run());
    }
}

package id.kanjimaster;
import android.graphics.*;
import android.text.*;
import android.text.style.ReplacementSpan;
import java.util.regex.*;

/** Inline ruby only when a reading exists in the source; no guessed readings. */
final class RubyText {
    private static final Pattern TOKEN=Pattern.compile("\\{([^|{}]+)\\|([\\p{IsHiragana}\\p{IsKatakana}ー・]+)\\}|([\\p{IsHan}々]+)[（(]([\\p{IsHiragana}\\p{IsKatakana}ー・]+)[）)]");
    static CharSequence render(String text,boolean enabled){
        if(text==null)return "";
        Matcher m=TOKEN.matcher(text);SpannableStringBuilder b=new SpannableStringBuilder();int end=0;
        while(m.find()){
            b.append(text.substring(end,m.start()));String base=m.group(1)!=null?m.group(1):m.group(3),ruby=m.group(2)!=null?m.group(2):m.group(4);
            int start=b.length();b.append(base);if(enabled)b.setSpan(new Above(ruby),start,b.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);end=m.end();
        }
        b.append(text.substring(end));return b;
    }
    static String plain(String text){return render(text,false).toString();}
    private static final class Above extends ReplacementSpan{
        final String ruby; Above(String r){ruby=r;}
        Paint small(Paint p){Paint s=new Paint(p);s.setTextSize(p.getTextSize()*0.48f);return s;}
        @Override public int getSize(Paint p,CharSequence t,int start,int end,Paint.FontMetricsInt fm){
            Paint s=small(p);if(fm!=null){p.getFontMetricsInt(fm);int more=(int)Math.ceil(s.getFontMetrics().descent-s.getFontMetrics().ascent+p.getTextSize()*0.10f);fm.ascent-=more;fm.top-=more;}
            return (int)Math.ceil(Math.max(p.measureText(t,start,end),s.measureText(ruby)));
        }
        @Override public void draw(Canvas c,CharSequence t,int start,int end,float x,int top,int y,int bottom,Paint p){
            Paint s=small(p);float base=p.measureText(t,start,end),r=s.measureText(ruby),w=Math.max(base,r);
            c.drawText(t,start,end,x+(w-base)/2,y,p);
            c.drawText(ruby,x+(w-r)/2,y+p.ascent()-s.descent()-p.getTextSize()*0.10f,s);
        }
    }
}

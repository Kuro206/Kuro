package id.kanjimaster;
import android.content.Context;
final class RubySettings {
    static boolean enabled(Context c){return c.getSharedPreferences("ruby_global",0).getBoolean("enabled",true);}
    static void set(Context c,boolean value){c.getSharedPreferences("ruby_global",0).edit().putBoolean("enabled",value).apply();}
}

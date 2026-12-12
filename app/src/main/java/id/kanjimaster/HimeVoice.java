package id.kanjimaster;
import android.app.Activity;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;
import android.media.AudioAttributes;
import android.widget.Toast;
import java.io.*;

final class HimeVoice {
    static final String[] NAMES={"etto","ohh","uhh","scream","onegai"};
    final Activity a;
    MediaPlayer player;
    HimeVoice(Activity a){this.a=a;}
    String path(String name){return "hime/"+name+".m4a";}
    boolean ready(){
        for(String n:NAMES){
            try(AssetFileDescriptor fd=a.getAssets().openFd(path(n))){
                if(fd.getLength()<64)return false;
            }catch(IOException e){return false;}
        }
        return true;
    }
    void stop(){
        MediaPlayer old=player;player=null;
        if(old!=null)try{old.release();}catch(Exception ignored){}
    }
    void play(int step){
        stop();
        int idx=step==0?0:step==2?1:step==4?2:step==6?3:step==7?4:-1;
        if(idx<0)return;
        playNamed(NAMES[idx]);
    }
    void playNamed(String name){
        stop();
        try(AssetFileDescriptor fd=a.getAssets().openFd(path(name))){
            MediaPlayer p=new MediaPlayer();player=p;
            p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            p.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
            p.setOnPreparedListener(m->{if(player==m)m.start();});
            p.setOnCompletionListener(m->{if(player==m)stop();});
            p.setOnErrorListener((m,w,x)->{if(player==m)stop();return true;});
            p.prepareAsync();
        }catch(Exception e){stop();Toast.makeText(a,"Klip suara tidak tersedia",Toast.LENGTH_SHORT).show();}
    }
}

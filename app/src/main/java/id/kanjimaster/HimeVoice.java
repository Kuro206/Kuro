package id.kanjimaster;

import android.app.Activity;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.widget.Toast;
import java.io.IOException;
import java.util.Locale;

/** Single-player local Zeta playback. Cancellation invalidates all stale callbacks. */
final class HimeVoice {
    interface Completion { void finished(boolean failed); }
    private final Activity a;
    private MediaPlayer player;
    private long generation;

    HimeVoice(Activity a) { this.a=a; }
    private String path(String name) { return "hime/"+name+".m4a"; }

    private void releasePlayer() {
        MediaPlayer old=player;
        player=null;
        if(old!=null)try{old.release();}catch(Exception ignored){}
    }
    void stop() {
        generation++;
        releasePlayer();
    }
    void playNamed(String name) {
        playSequence(new String[]{path(name)},failed->{
            if(failed)Toast.makeText(a,"Klip suara Zeta tidak tersedia",Toast.LENGTH_SHORT).show();
        });
    }
    void playTutorial(int step,Completion completion) {
        if(step<0||step>=8){if(completion!=null)completion.finished(true);return;}
        playSequence(new String[]{String.format(Locale.ROOT,"hime/tutorial/guide_%02d.m4a",step+1)},completion);
    }
    void playSequence(String[] paths,Completion completion) {
        stop();
        if(paths==null||paths.length==0){if(completion!=null)completion.finished(true);return;}
        playAt(paths.clone(),0,generation,completion);
    }
    private void finish(long token,boolean failed,Completion completion) {
        if(token!=generation)return;
        stop();
        if(completion!=null)completion.finished(failed);
    }
    private void playAt(String[] paths,int index,long token,Completion completion) {
        if(token!=generation)return;
        if(index>=paths.length){finish(token,false,completion);return;}
        String asset=paths[index];
        if(asset==null||!asset.startsWith("hime/")||!asset.endsWith(".m4a")){
            finish(token,true,completion);return;
        }
        try(AssetFileDescriptor fd=a.getAssets().openFd(asset)) {
            if(fd.getLength()<64)throw new IOException("Empty voice clip");
            MediaPlayer p=new MediaPlayer();
            player=p;
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            p.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
            p.setOnPreparedListener(m->{
                if(token!=generation||player!=m)return;
                try{m.start();}catch(RuntimeException e){finish(token,true,completion);}
            });
            p.setOnCompletionListener(m->{
                if(token!=generation||player!=m)return;
                releasePlayer();
                playAt(paths,index+1,token,completion);
            });
            p.setOnErrorListener((m,w,x)->{
                if(token==generation&&player==m)finish(token,true,completion);
                return true;
            });
            p.prepareAsync();
        } catch(IOException|RuntimeException e) {
            finish(token,true,completion);
        }
    }
}

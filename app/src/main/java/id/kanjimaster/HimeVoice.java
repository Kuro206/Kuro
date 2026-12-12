package id.kanjimaster;
import android.app.Activity;
import android.content.Intent;
import android.media.MediaPlayer;
import android.widget.Toast;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.zip.*;

final class HimeVoice {
    static final int REQUEST=12;
    static final String[] NAMES={"gaes","ah","uh","miaw"};
    final Activity a;
    MediaPlayer player;
    HimeVoice(Activity a){this.a=a;}
    File file(String name){return new File(a.getFilesDir(),"hime_v27_"+name+".m4a");}
    boolean ready(){for(String n:NAMES)if(file(n).length()<64)return false;return true;}
    void pick(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);
        a.startActivityForResult(i,REQUEST);
    }
    boolean install(Uri uri){
        Map<String,byte[]> clips=new HashMap<>();
        try(InputStream raw=a.getContentResolver().openInputStream(uri);
            ZipInputStream z=new ZipInputStream(raw)){
            ZipEntry e;int entries=0;
            while((e=z.getNextEntry())!=null){
                if(++entries>4)throw new IOException();
                String n=e.getName();
                if(!n.endsWith(".m4a"))throw new IOException();
                n=n.substring(0,n.length()-4);
                if(!Arrays.asList(NAMES).contains(n)||clips.containsKey(n))throw new IOException();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] b=new byte[4096];int count;
                while((count=z.read(b))!=-1){
                    if(out.size()+count>1000000)throw new IOException();
                    out.write(b,0,count);
                }
                byte[] data=out.toByteArray();
                if(data.length<64||data[4]!='f'||data[5]!='t'||data[6]!='y'||data[7]!='p')throw new IOException();
                clips.put(n,data);z.closeEntry();
            }
            if(clips.size()!=4)throw new IOException();
            for(String n:NAMES){
                android.util.AtomicFile atomic=new android.util.AtomicFile(file(n));
                FileOutputStream out=null;
                try{out=atomic.startWrite();out.write(clips.get(n));atomic.finishWrite(out);}
                catch(IOException ex){if(out!=null)atomic.failWrite(out);throw ex;}
            }
            return true;
        }catch(Exception ex){return false;}
    }
    void stop(){MediaPlayer old=player;player=null;if(old!=null)try{old.release();}catch(Exception ignored){}}
    void play(int step){
        stop();int idx=step==0?0:step==2?1:step==4?2:step==7?3:-1;
        if(idx<0||!ready())return;
        try{
            MediaPlayer p=new MediaPlayer();player=p;
            p.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build());
            p.setDataSource(file(NAMES[idx]).getAbsolutePath());
            p.setOnPreparedListener(m->{if(player==m)m.start();});
            p.setOnCompletionListener(m->{if(player==m)stop();});
            p.setOnErrorListener((m,w,x)->{if(player==m)stop();return true;});
            p.prepareAsync();
        }catch(Exception e){stop();Toast.makeText(a,"Klip tidak bisa diputar",Toast.LENGTH_SHORT).show();}
    }
}

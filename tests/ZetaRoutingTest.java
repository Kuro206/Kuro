package id.kanjimaster;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Exercise the exact production Java helpers, independent of Android runtime. */
public final class ZetaRoutingTest {
    public static void main(String[] args) throws Exception {
        Path assets=Path.of("app/src/main/assets");
        int count=0;
        Set<String> paths=new HashSet<>();
        for(String line:Files.readAllLines(assets.resolve("words.txt"))){
            for(String word:line.split(";")){
                String[] fields=word.split("\\|");
                if(fields.length<3)continue;
                String jp=ZetaVocabulary.path(fields);
                String id=ZetaVocabulary.meaningPath(fields);
                if(jp==null||id==null||!Files.isRegularFile(assets.resolve(jp))
                        ||!Files.isRegularFile(assets.resolve(id))
                        ||!id.equals(jp.replace("/vocabulary/","/meanings/"))
                        ||!paths.add(id))throw new AssertionError(word);
                count++;
            }
        }
        if(count!=250||ZetaVocabulary.meaningPath(new String[]{"未登録","みとうろく","Not mapped"})!=null)
            throw new AssertionError("Vocabulary count or unknown-word routing");
        Random random=new Random(22);
        Set<String> resultPaths=new HashSet<>();
        for(int band=0;band<5;band++){
            int previous=-1;
            Set<Integer> seen=new HashSet<>();
            for(int n=0;n<1000;n++){
                int choice=ZetaResults.pickVariation(random,previous);
                if(choice==previous||choice<1||choice>3)throw new AssertionError("Repeated result");
                previous=choice;
                seen.add(choice);
                String path=ZetaResults.path(band,choice);
                if(!Files.isRegularFile(assets.resolve(path)))throw new AssertionError(path);
                resultPaths.add(path);
            }
            if(seen.size()!=3)throw new AssertionError("Not all variations used");
        }
        for(int total=1;total<=250;total++){
            for(int correct=0;correct<=total;correct++){
                int expected=correct==total?4:100L*correct>=80L*total?3:
                    100L*correct>=60L*total?2:100L*correct>=40L*total?1:0;
                if(expected!=ZetaResults.band(correct,total))throw new AssertionError("Score band");
            }
        }
        if(resultPaths.size()!=15||ZetaResults.band(0,0)!=0)throw new AssertionError("Results count");
        System.out.println("PASS Java: 250 bilingual mappings, 15 result clips, 5000 nonrepeating selections, all 31625 score combinations.");
    }
}

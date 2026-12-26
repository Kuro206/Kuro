package id.kanjimaster;

import java.util.Locale;
import java.util.Random;

/** Score-specific offline result dialogues; three alternatives in each band. */
final class ZetaResults {
    private static final String[] PREFIXES={
        "result_fail_00_39","result_fail_40_59","result_fail_60_79",
        "result_pass_80_99","result_perfect_100"
    };

    static int band(int correct,int total){
        // Floor the percentage instead of rounding across a grading boundary.
        long pct=total<=0?0:Math.max(0,Math.min(100,100L*correct/total));
        if(pct<40)return 0;
        if(pct<60)return 1;
        if(pct<80)return 2;
        if(pct<100)return 3;
        return 4;
    }

    static int pickVariation(Random random,int previous){
        // Pick 1..3, excluding the last played variant in this score band.
        if(previous<1||previous>3)return random.nextInt(3)+1;
        int chosen=random.nextInt(2)+1;
        return chosen>=previous?chosen+1:chosen;
    }

    static String path(int band,int variation){
        if(band<0||band>=PREFIXES.length||variation<1||variation>3)
            throw new IllegalArgumentException("Invalid Zeta result");
        return String.format(Locale.ROOT,"hime/result_variants/%s_%02d.m4a",PREFIXES[band],variation);
    }

    private ZetaResults(){}
}

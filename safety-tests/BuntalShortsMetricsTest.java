import com.liskovsoft.smartyoutubetv2.tv.ui.playback.other.BuntalShortsMetrics;
import java.util.Arrays;
public class BuntalShortsMetricsTest {
    private static int checks;
    private static void check(String name, boolean result) {
        if (!result) throw new AssertionError(name);
        checks++;
        System.out.println("PASS " + name);
    }
    private static int[] layout(int w, int h, int l, int r) {
        return BuntalShortsMetrics.gutters(w, h, l, r, 24, 18, 150, 310, 300);
    }
    public static void main(String[] args) {
        check("1080p centered portrait", Arrays.equals(layout(1920,1080,656,1264),new int[]{310,310}));
        check("compact TV portrait", Arrays.equals(layout(854,480,292,562),new int[]{250,250}));
        check("asymmetric gutters", Arrays.equals(layout(900,500,220,500),new int[]{178,310}));
        check("wide video no space", layout(854,480,20,834)==null);
        check("portrait screen no overlay", layout(480,854,100,380)==null);
        check("small viewport", layout(600,240,220,380)==null);
        check("invalid surface bounds", layout(900,500,-10,500)==null);
        check("one insufficient gutter", layout(900,500,100,600)==null);
        check("half timeline", BuntalShortsMetrics.progress(15000,30000)==500);
        check("clamped end", BuntalShortsMetrics.progress(40000,30000)==1000);
        check("unknown duration", BuntalShortsMetrics.progress(1,-1)==0);
        check("negative position", BuntalShortsMetrics.progress(-1,1000)==0);
        System.out.println(checks+" checks passed.");
    }
}

import com.liskovsoft.smartyoutubetv2.tv.ui.adaptive.AdaptiveDevicePolicy;
import com.liskovsoft.smartyoutubetv2.tv.ui.adaptive.AdaptiveDevicePolicy.Mode;

public class AdaptiveDevicePolicyTest {
    private static int count;
    private static void check(Mode expected, boolean tv, boolean leanback, boolean tvFeature, boolean touch, int width) {
        Mode result = AdaptiveDevicePolicy.classify(tv, leanback, tvFeature, touch, width);
        if (result != expected) throw new AssertionError(expected + " != " + result);
        count++;
    }
    public static void main(String[] args) {
        check(Mode.TV, true, false, false, true, 360);
        check(Mode.TV, false, true, false, true, 800);
        check(Mode.TV, false, false, true, true, 800);
        check(Mode.TV, false, false, false, false, 360);
        check(Mode.TV, true, true, true, false, 1080);
        check(Mode.MOBILE, false, false, false, true, 360);
        check(Mode.MOBILE, false, false, false, true, 599);
        check(Mode.TABLET, false, false, false, true, 600);
        check(Mode.TABLET, false, false, false, true, 800);
        check(Mode.MOBILE, false, false, false, true, 0);
        check(Mode.MOBILE, false, false, false, true, -1);
        check(Mode.TV, false, true, false, false, 0);
        System.out.println(count + "/" + count + " adaptive classification tests PASS");
    }
}

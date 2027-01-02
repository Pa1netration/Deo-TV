import com.liskovsoft.smartyoutubetv2.tv.ui.adaptive.MobileGridPolicy;
public class MobileGridPolicyTest {
    public static void main(String[] args) {
        int[][] cases = {{0,1},{360,1},{559,1},{560,2},{839,2},{840,3},{1199,3},{1200,4},{1600,4}};
        for (int[] c : cases) if (MobileGridPolicy.columns(c[0]) != c[1]) throw new AssertionError(c[0]);
        int[][] resume = {{360,184},{559,184},{560,216},{839,216},{840,240},{1600,240}};
        for (int[] c : resume) if (MobileGridPolicy.resumeWidth(c[0]) != c[1]) throw new AssertionError(c[0]);
        System.out.println("MobileGridPolicy: 15/15 PASS");
    }
}

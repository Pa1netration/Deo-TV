import com.liskovsoft.smartyoutubetv2.tv.ui.playback.MobileShortGesture;
public class MobileShortGestureTest {
 public static void main(String[] args) {
  int[][] cases={{0,100,200,2},{0,-100,200,3},{5,5,100,1},{0,0,700,4},{100,0,200,0},{80,80,200,0},{0,40,200,0},{0,100,1600,0},{0,0,450,0},{0,0,-1,0},{0,64,200,2},{0,-64,200,3}};
  for(int[] c:cases) if(MobileShortGesture.classify(c[0],c[1],c[2])!=c[3]) throw new AssertionError(java.util.Arrays.toString(c));
  System.out.println(cases.length+"/"+cases.length+" PASS");
 }
}

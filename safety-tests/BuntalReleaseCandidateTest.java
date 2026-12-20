import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import com.google.android.exoplayer2.C;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.BuntalAudioLevel;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.BuntalAudioLevelProcessor;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BuntalResumePolicy;

public class BuntalReleaseCandidateTest {
    private static int tests;
    static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        tests++;
    }
    static ByteBuffer samples(int frames, int channels, int amplitude) {
        ByteBuffer data = ByteBuffer.allocateDirect(frames * channels * 2).order(ByteOrder.nativeOrder());
        for (int i = 0; i < frames; i++) {
            for (int ch = 0; ch < channels; ch++) data.putShort((short)((i % 2 == 0 ? 1 : -1) * amplitude));
        }
        data.flip();
        return data;
    }
    static double process(BuntalAudioLevelProcessor p, int amp) {
        ByteBuffer input = samples(960, 2, amp);
        p.queueInput(input);
        ByteBuffer out = p.getOutput();
        if (out.remaining() != 3840 || input.hasRemaining()) throw new AssertionError("PCM byte count");
        double sum = 0;
        while (out.hasRemaining()) {
            short a = out.getShort(), b = out.getShort();
            if (a != b || Math.abs((int)a) > BuntalAudioLevel.CEILING) throw new AssertionError("stereo/peak limit");
            sum += (double) a * a;
        }
        return Math.sqrt(sum / 960);
    }
    public static void main(String[] args) {
        check(BuntalResumePolicy.isEligible(45_000,120_000), "partial");
        check(!BuntalResumePolicy.isEligible(2_000,120_000), "brief");
        check(!BuntalResumePolicy.isEligible(119_000,120_000), "nearly complete");
        check(!BuntalResumePolicy.isEligible(120_000,120_000), "complete");
        check(!BuntalResumePolicy.isEligible(0,-1), "unknown duration");
        check(!BuntalResumePolicy.isEligible(15_000,30_000), "short clip");
        check(!BuntalResumePolicy.isEligible(-1,120_000), "negative position");
        check(!BuntalResumePolicy.isEligible(120_001,120_000), "beyond duration");
        check(!BuntalResumePolicy.isEligible(190_000,200_000), "95 percent");
        check(BuntalResumePolicy.isEligible(10_000,60_000), "lower threshold");
        check(BuntalAudioLevel.desiredGain(0,0)==1.0, "silence unity");
        check(BuntalAudioLevel.desiredGain(.002,90)==1.0, "noise gate");
        check(BuntalAudioLevel.desiredGain(.03,1000)<=1.4, "max gain");
        check(BuntalAudioLevel.desiredGain(.8,32768)<1.0, "loud attenuation");
        BuntalAudioLevelProcessor p = new BuntalAudioLevelProcessor();
        check(p.configure(48000,2,C.ENCODING_PCM_16BIT) && p.isActive(), "PCM stereo configure");
        p.flush();
        double quiet=0; for(int i=0;i<120;i++) quiet=process(p,1000);
        check(quiet>1050 && quiet<=1401, "quiet leveling and cap");
        double loud=0; for(int i=0;i<20;i++) loud=process(p,30000);
        check(loud<9000 && loud>1000, "loud leveling");
        check(process(p,0)==0,"silence remains zero");
        p.flush(); check(process(p,32767)<=26000,"peak protection after flush");
        p.queueEndOfStream(); check(p.isEnded(),"end of stream");
        p.reset(); check(!p.isActive(),"reset");
        p.configure(48000,6,C.ENCODING_PCM_16BIT); check(!p.isActive(),"surround bypass");
        p.configure(48000,2,4); check(!p.isActive(),"non PCM16 bypass");
        p.configure(44100,1,C.ENCODING_PCM_16BIT); check(p.isActive(),"mono supported");
        p.flush(); ByteBuffer mono=samples(882,1,5000); p.queueInput(mono); check(p.getOutput().remaining()==1764,"mono byte count");
        System.out.println("Release candidate: " + tests + "/" + tests + " checks passed");
    }
}

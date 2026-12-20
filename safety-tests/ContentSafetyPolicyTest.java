import com.liskovsoft.smartyoutubetv2.common.safety.ContentSafetyPolicy;
import com.liskovsoft.smartyoutubetv2.common.safety.ContentSafetyPolicy.Reason;

/** Plain Java checks; no Android SDK, network, or real media needed. */
public class ContentSafetyPolicyTest {
    private static int count;
    private static void check(String name, boolean condition) {
        if (!condition) throw new AssertionError(name);
        System.out.println("PASS " + name);
        count++;
    }
    public static void main(String[] args) {
        check("ordinary Malay title", !ContentSafetyPolicy.isRisky("Belajar matematik Tahun 6"));
        check("ordinary English title", !ContentSafetyPolicy.isRisky("Introduction to astronomy"));
        check("normal age-related subject", !ContentSafetyPolicy.isRisky("Adult education and literacy"));
        check("ordinary number", !ContentSafetyPolicy.isRisky("2018 science fair"));
        check("explicit age marker", ContentSafetyPolicy.isRisky("18+"));
        check("full-width age marker", ContentSafetyPolicy.isRisky("１８＋"));
        check("case normalization", ContentSafetyPolicy.isRisky("ADULT CONTENT"));
        check("punctuation normalization", ContentSafetyPolicy.isRisky("age-restricted"));
        check("Malay classification", ContentSafetyPolicy.isRisky("Kandungan dewasa"));
        check("Indonesian classification", ContentSafetyPolicy.isRisky("Konten dewasa"));
        check("word boundaries", !ContentSafetyPolicy.isRisky("adulting and adulthood"));
        check("description independently checked", !ContentSafetyPolicy.canPlay("Sample", "For mature audiences"));
        check("second field independently checked", ContentSafetyPolicy.isRisky("Sample", null, "Adult only"));
        check("empty title denied", !ContentSafetyPolicy.canPlay("  "));
        check("missing title denied", !ContentSafetyPolicy.canPlay(null));
        check("symbol-only title denied", !ContentSafetyPolicy.canPlay("..."));
        check("safe metadata passes heuristic", ContentSafetyPolicy.canPlay("Planet Earth lesson", "Astronomy basics", "Science School"));
        check("null optional field", ContentSafetyPolicy.canPlay("Science lesson", (CharSequence) null));
        check("violence Malay", ContentSafetyPolicy.isRisky("Dokumentari keganasan"));
        check("violence Indonesian", ContentSafetyPolicy.isRisky("Kekerasan hewan"));
        check("violence English", ContentSafetyPolicy.isRisky("Graphic violence"));
        check("education category", ContentSafetyPolicy.isRisky("Pendidikan seksual"));
        check("ordinary nature", ContentSafetyPolicy.canPlay("Sea turtles and coral reefs"));
        check("category none", ContentSafetyPolicy.classify("Astronomy") == Reason.NONE);
        check("category age", ContentSafetyPolicy.classify("18+") == Reason.AGE_RESTRICTED);
        check("category adult", ContentSafetyPolicy.classify("Adult content") == Reason.ADULT);
        check("category education", ContentSafetyPolicy.classify("Pendidikan seksual") == Reason.SEXUAL_EDUCATION);
        check("category violence", ContentSafetyPolicy.classify("Graphic violence") == Reason.VIOLENCE);
        check("fullwidth text", ContentSafetyPolicy.isRisky("ＮＳＦＷ"));
        check("zero width normalization", ContentSafetyPolicy.isRisky("adult con\u200Btent"));
        check("combining mark normalization", ContentSafetyPolicy.isRisky("kegana\u0301san"));
        check("separator normalization", ContentSafetyPolicy.isRisky("adult/content"));
        check("variant label", ContentSafetyPolicy.isRisky("N.S.F.W."));
        check("non English age label", ContentSafetyPolicy.isRisky("Khusus orang dewasa"));
        check("Indonesian education label", ContentSafetyPolicy.classify("Edukasi seksual") == Reason.SEXUAL_EDUCATION);
        check("Malay violence label", ContentSafetyPolicy.isRisky("Rakaman perang"));
        check("Indonesian violence label", ContentSafetyPolicy.isRisky("Tawuran"));
        check("English violence label", ContentSafetyPolicy.isRisky("Animal abuse"));
        check("material hardness", !ContentSafetyPolicy.isRisky("Uji kekerasan logam"));
        check("water hardness", !ContentSafetyPolicy.isRisky("Mengukur kekerasan air"));
        check("other violence rule retained", ContentSafetyPolicy.isRisky("Kekerasan logam dan aksi ganas"));
        check("second ambiguous term still blocked", ContentSafetyPolicy.isRisky("Kekerasan logam dan kekerasan"));
        check("other field still blocked", ContentSafetyPolicy.isRisky("Kekerasan material", "Violent content"));
        check("fields are not combined", !ContentSafetyPolicy.isRisky("Adult", "Content creation"));
        check("ordinary sports", !ContentSafetyPolicy.isRisky("Football training and teamwork"));
        check("ordinary age number", !ContentSafetyPolicy.isRisky("Chapter 18 mathematics"));
        check("null fields", ContentSafetyPolicy.classify((CharSequence[]) null) == Reason.NONE);
        check("invisible title denied", !ContentSafetyPolicy.canPlay("\u200B\u200D"));
        check("ordinary message visible", ContentSafetyPolicy.canDisplayMessage("Good lesson!", "Viewer"));
        check("risky message hidden", !ContentSafetyPolicy.canDisplayMessage("Adult content", "Viewer"));
        check("risky author hidden", !ContentSafetyPolicy.canDisplayMessage("Hello", "Adult content"));
        check("null message hidden", !ContentSafetyPolicy.canDisplayMessage(null, "Viewer"));
        check("blank message hidden", !ContentSafetyPolicy.canDisplayMessage("  ", "Viewer"));
        check("emoji message allowed", ContentSafetyPolicy.canDisplayMessage("👍", "Viewer"));
        check("optional author", ContentSafetyPolicy.canDisplayMessage("Hello", null));
        check("explicit context takes priority", ContentSafetyPolicy.isRisky("Aksi kekerasan logam"));
        check("invisible message hidden", !ContentSafetyPolicy.canDisplayMessage("\u200B", "Viewer"));
        System.out.println(count + " checks passed.");
    }
}

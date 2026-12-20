import com.liskovsoft.smartyoutubetv2.common.safety.ContentSafetyPolicy;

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
        System.out.println(count + " checks passed.");
    }
}

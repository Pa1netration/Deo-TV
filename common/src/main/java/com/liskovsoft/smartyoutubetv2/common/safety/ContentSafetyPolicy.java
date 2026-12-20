package com.liskovsoft.smartyoutubetv2.common.safety;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Always-on local text heuristic. Not a visual or audio classifier. */
public final class ContentSafetyPolicy {
    public enum Reason { NONE, AGE_RESTRICTED, ADULT, SEXUAL_EDUCATION, VIOLENCE }

    private static Pattern words(String alternatives) {
        return Pattern.compile("(?:^| )(?:" + alternatives + ")(?= |$)");
    }

    private static final Pattern AGE_PLUS = Pattern.compile("(?:^|[^\\p{L}\\p{N}])(?:18|21)\\s*\\+");
    private static final Pattern AGE = words(
            "18 plus|18 only|18 and over|18 tahun ke atas|18 tahun sahaja|21 plus|age restricted|" +
            "adult only|adults only|mature audiences|khusus dewasa|untuk dewasa sahaja|khusus 18|" +
            "bukan untuk kanak kanak|bukan untuk anak anak|khusus orang dewasa|khusus usia 18|" +
            "restricted to adults|not suitable for children|for adults only|18 tahun keatas|usia 18 ke atas");
    private static final Pattern ADULT = words(
            "adult content|adult entertainment|mature content|adult themes|sexually suggestive|provocative content|" +
            "nsfw|xxx|porn\\p{L}*|explicit sexual content|sexual content|nudity|nude|erotic\\p{L}*|sexually explicit|" +
            "kandungan dewasa|konten dewasa|video dewasa|filem dewasa|film dewasa|lucah|bogel|telanjang|seks eksplisit|" +
            "konten eksplisit|kandungan tidak senonoh|konten tidak senonoh|konten seksual|kandungan seksual|" +
            "video tidak senonoh|konten vulgar|adult video|explicit adult material|explicit nudity");
    private static final Pattern EDUCATION = words(
            "pendidikan seksual|sex education|sexual education|kesihatan reproduktif|kesehatan reproduksi|" +
            "pendidikan seks|edukasi seksual|edukasi seks|sexual health education");
    private static final Pattern VIOLENCE = words(
            "graphic violence|violent content|physical assault|animal cruelty|violent crime|war footage|street fight|" +
            "keganasan|pergaduhan|perkelahian|penderaan haiwan|kekerasan hewan|jenayah ganas|kejahatan kekerasan|" +
            "violent footage|real violence|physical violence|violent attack|violent assault|school fight|street brawl|" +
            "animal abuse|domestic violence|child abuse|penderaan fizikal|penderaan kanak kanak|kekejaman haiwan|" +
            "rakaman keganasan|rakaman perang|aksi kekerasan|penganiayaan hewan|penganiayaan anak|tawuran|aksi ganas");
    // Indonesian "kekerasan" also denotes material hardness. Exempt only the ambiguous word
    // in narrowly defined engineering expressions, never an entire field or another rule.
    private static final Pattern AMBIGUOUS_VIOLENCE = words("kekerasan");
    private static final Pattern MATERIAL_HARDNESS = Pattern.compile(
            "(?:^| )kekerasan(?= (?:material|logam|baja|bahan|air|mineral|batuan|brinell|rockwell|vickers|mohs)(?: |$))");
    private static final Pattern MARKS = Pattern.compile("[\\p{M}\\p{Cf}]");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern LABEL_VARIANTS = words("n s f w|x x x");

    private ContentSafetyPolicy() {}

    private static String normalize(CharSequence field) {
        return MARKS.matcher(Normalizer.normalize(field, Normalizer.Form.NFKD)
                .toLowerCase(Locale.ROOT)).replaceAll("");
    }

    private static String tokenize(String text) {
        return SEPARATORS.matcher(text).replaceAll(" ").trim();
    }

    /** Evaluates each field separately: unrelated fields cannot create a false phrase match. */
    public static Reason classify(CharSequence... fields) {
        if (fields == null) return Reason.NONE;
        for (CharSequence field : fields) {
            if (field == null || field.length() == 0) continue;
            String text = normalize(field);
            String tokens = tokenize(text);
            if (AGE_PLUS.matcher(text).find() || AGE.matcher(tokens).find()) return Reason.AGE_RESTRICTED;
            if (ADULT.matcher(tokens).find() || LABEL_VARIANTS.matcher(tokens).find()) return Reason.ADULT;
            if (EDUCATION.matcher(tokens).find()) return Reason.SEXUAL_EDUCATION;
            if (VIOLENCE.matcher(tokens).find() ||
                    AMBIGUOUS_VIOLENCE.matcher(MATERIAL_HARDNESS.matcher(tokens).replaceAll(" ")).find()) return Reason.VIOLENCE;
        }
        return Reason.NONE;
    }

    public static boolean isRisky(CharSequence... fields) {
        return classify(fields) != Reason.NONE;
    }

    /** Text chat and comments with missing/empty text are not rendered. */
    public static boolean canDisplayMessage(CharSequence message, CharSequence author) {
        return message != null && !normalize(message).trim().isEmpty() && !isRisky(message, author);
    }

    /** Missing title means the playback preflight cannot establish basic metadata. */
    public static boolean canPlay(CharSequence title, CharSequence... otherFields) {
        return title != null && !tokenize(normalize(title)).isEmpty()
                && !isRisky(title) && !isRisky(otherFields);
    }
}

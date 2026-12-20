package com.liskovsoft.smartyoutubetv2.common.safety;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Always-on local heuristic. No network, no tracking, no claim of age classification. */
public final class ContentSafetyPolicy {
    private static final Pattern RISK = Pattern.compile(
            "(?:^| )(?:18 plus|18 only|18 and over|18 tahun ke atas|18 tahun sahaja|" +
            "21 plus|age restricted|adult content|adult only|adults only|adult entertainment|" +
            "mature content|mature audiences|adult themes|sexually suggestive|provocative content|nsfw|xxx|porn\\p{L}*|explicit sexual content|" +
            "sexual content|nudity|nude|erotic\\p{L}*|sexually explicit|" +
            "kandungan dewasa|khusus dewasa|untuk dewasa sahaja|konten dewasa|" +
            "video dewasa|filem dewasa|film dewasa|lucah|bogel|telanjang|seks eksplisit|" +
            "konten eksplisit|kandungan tidak senonoh|bukan untuk kanak kanak|khusus 18|graphic violence|violent content|physical assault|animal cruelty|violent crime|war footage|street fight|keganasan|kekerasan|pergaduhan|perkelahian|penderaan haiwan|kekerasan hewan|jenayah ganas|kejahatan kekerasan|pendidikan seksual|sex education|sexual education|kesihatan reproduktif|kesehatan reproduksi)(?= |$)");
    private static final Pattern AGE_PLUS = Pattern.compile("(?:^|[^\\p{L}\\p{N}])(?:18|21)\\s*\\+");
    private static final Pattern MARKS = Pattern.compile("[\\p{M}\\p{Cf}]");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{N}]+");

    private ContentSafetyPolicy() {}

    public static boolean isRisky(CharSequence... fields) {
        if (fields == null) return false;
        for (CharSequence field : fields) {
            if (field == null) continue;
            String text = MARKS.matcher(Normalizer.normalize(field, Normalizer.Form.NFKD)
                    .toLowerCase(Locale.ROOT)).replaceAll("");
            if (AGE_PLUS.matcher(text).find() ||
                    RISK.matcher(SEPARATORS.matcher(text).replaceAll(" ").trim()).find()) return true;
        }
        return false;
    }

    /** Missing title means the playback preflight cannot establish basic metadata. */
    public static boolean canPlay(CharSequence title, CharSequence... otherFields) {
        return title != null && !SEPARATORS.matcher(title).replaceAll("").isEmpty()
                && !isRisky(title) && !isRisky(otherFields);
    }
}

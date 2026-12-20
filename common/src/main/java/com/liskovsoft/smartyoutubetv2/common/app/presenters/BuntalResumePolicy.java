package com.liskovsoft.smartyoutubetv2.common.app.presenters;

/** Bounded local row eligibility: exclude brief, completed and invalid playback states. */
public final class BuntalResumePolicy {
    private BuntalResumePolicy() {}
    public static boolean isEligible(long positionMs, long durationMs) {
        return durationMs >= 60_000 && positionMs >= 10_000 && positionMs < durationMs &&
                durationMs - positionMs >= 10_000 && positionMs / (double) durationMs < .95;
    }
}

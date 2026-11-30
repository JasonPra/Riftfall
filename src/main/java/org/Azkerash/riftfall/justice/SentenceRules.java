package org.Azkerash.riftfall.justice;

/**
 * Half a Minecraft day for the first conviction, increasing by a quarter-day for repeat offenders.
 */
public final class SentenceRules {
    public static long ticks(int priorSentences) {
        return 12000L + Math.clamp(priorSentences, 0, 5) * 6000L;
    }

    private SentenceRules() {}
}

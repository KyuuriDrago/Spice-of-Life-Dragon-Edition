package dev.soldragon;

import com.cazsius.solcarrot.tracking.ProgressInfo;

/** Snapshot attached to Carrot's cached ProgressInfo. Never written to player data. */
public record Score(SpeciesRules.Rule rule, int points, int achieved) {
    public interface Access { Score soldragon$score(); }

    public static Score of(ProgressInfo info) {
        return ((Access)(Object)info).soldragon$score();
    }

    public static Score calculate(SpeciesRules.Rule rule, long points) {
        int value = (int)Math.min(points, Integer.MAX_VALUE);
        return new Score(rule, value, rule.achieved(value));
    }

    public boolean complete() { return achieved == rule.thresholds().size(); }
    public int next() { return complete() ? -1 : rule.thresholds().get(achieved); }
    public int hearts() { return rule.bonus(achieved); }
}

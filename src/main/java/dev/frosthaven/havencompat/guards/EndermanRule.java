package dev.frosthaven.havencompat.guards;

/**
 * Whether a MineColonies guard starts (or keeps) a fight with an enderman, from the building's two switches. Pure, unit
 * tested. Self-defence is not decided here: MineColonies' {@code TargetAI.isEntityValidTarget} accepts the guard's own
 * attacker before it asks the mob list.
 */
public final class EndermanRule {
    private EndermanRule() {}

    /**
     * @param provoked   the enderman has a target, is angry or creepy, or was hit recently
     * @param hostile    "Enderman (Hostile)" is on (MineColonies' own Enderman switch)
     * @param unprovoked "Enderman (Unprovoked)" is on
     * @param fighting   the guard already has this enderman as its target: a fight the guard was allowed to start
     *                   goes on when the enderman changes between calm and provoked
     */
    public static boolean attack(boolean provoked, boolean hostile, boolean unprovoked, boolean fighting) {
        if (provoked) return hostile || (unprovoked && fighting);
        return unprovoked || (hostile && fighting);
    }
}

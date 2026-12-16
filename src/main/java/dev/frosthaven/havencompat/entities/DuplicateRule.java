package dev.frosthaven.havencompat.entities;

/** Which copy {@link DuplicateEntity} removes; no game classes, so it runs in unit tests. */
final class DuplicateRule {
    private DuplicateRule() {}

    enum Action { NONE, KEEP_LOCAL, REMOVE_OLD }

    static Action decide(boolean sameInstance, boolean sameId, boolean oldIsLocalPlayerOrItsVehicle, boolean newIsLocalPlayer) {
        if (sameInstance || sameId) return Action.NONE;   // nothing, or vanilla removes the same id itself
        if (oldIsLocalPlayerOrItsVehicle || newIsLocalPlayer) return Action.KEEP_LOCAL;
        return Action.REMOVE_OLD;
    }
}

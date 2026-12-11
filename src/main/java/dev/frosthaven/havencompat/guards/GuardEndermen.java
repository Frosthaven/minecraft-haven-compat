package dev.frosthaven.havencompat.guards;

import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.core.colony.buildings.modules.EntityListModule;
import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.mixin.CompatMixinPlugin;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;

/**
 * Two enderman switches in the mob list of MineColonies' guard buildings (guard tower, barracks tower, gatehouse,
 * stable: every building with {@code BuildingModules.GUARD_ENTITY_LIST}, module id {@code hostiles}).
 * <p>
 * That list is an ignore list (its view is inverted): an entity id in the set is a mob the guards leave alone, and the
 * window shows ON for ids not in the set. "Enderman (Hostile)" is MineColonies' own {@code minecraft:enderman} entry
 * (same storage, same default: on). "Enderman (Unprovoked)" is {@link #UNPROVOKED}, an id in the same set that means
 * the opposite: present = guards attack calm endermen. It is absent in every building until a player turns it on, so
 * the default is off with no migration. MineColonies saves, syncs and assigns the set's ids without looking them up;
 * only its NBT load drops ids that are not entity types (kept by {@code GuardEndermenListMixin}).
 */
public final class GuardEndermen {
    static final Log LOG = new Log("[guard endermen] ");
    public static final String LIST_ID = "hostiles";
    public static final ResourceLocation ENDERMAN = ResourceLocation.withDefaultNamespace("enderman");
    public static final ResourceLocation UNPROVOKED = ResourceLocation.fromNamespaceAndPath("haven_compat", "enderman_unprovoked");

    static final List<String> SERVER_TARGETS = List.of(
            "com.minecolonies.core.entity.ai.workers.guard.AbstractEntityAIGuard",
            "com.minecolonies.core.colony.buildings.modules.EntityListModule");
    static final List<String> CLIENT_TARGETS = List.of(
            "com.minecolonies.core.client.gui.modules.building.EntityListModuleWindow",
            "com.minecolonies.core.client.gui.modules.building.EntityListModuleWindow$1");

    private GuardEndermen() {}

    /** An enderman is provoked when it has a target, is angry or creepy (stared at), or was hit recently. */
    public static boolean provoked(EnderMan e) {
        return e.getTarget() != null || e.isCreepy() || e.isAngry() || e.getLastHurtByMob() != null;
    }

    /**
     * {@code AbstractEntityAIGuard.isAttackableTarget} for an enderman: the answer, or null to leave it to MineColonies
     * (not an enderman, endermen not in MineColonies' monster list, no guard building or list).
     */
    public static Boolean attack(AbstractEntityCitizen user, LivingEntity entity) {
        if (entity.getType() != EntityType.ENDERMAN || !(entity instanceof EnderMan enderman)) return null;
        try {
            if (!IColonyManager.getInstance().getCompatibilityManager().getAllMonsters().contains(ENDERMAN)) return null;
            if (user.getCitizenData() == null) return null;
            IBuilding building = user.getCitizenData().getWorkBuilding();
            if (building == null) return null;
            EntityListModule list = building.getModuleMatching(EntityListModule.class, m -> LIST_ID.equals(m.getId()));
            if (list == null) return null;
            boolean provoked = provoked(enderman);
            boolean hostile = !list.isEntityInList(ENDERMAN);
            boolean unprovoked = list.isEntityInList(UNPROVOKED);
            boolean result = EndermanRule.attack(provoked, hostile, unprovoked, user.getTarget() == enderman);
            LOG.once("first", "first enderman check: {} provoked {}, Hostile {}, Unprovoked {} -> {}", building.getBuildingType().getRegistryName(),
                    provoked, hostile, unprovoked, result ? "attack" : "leave alone");
            return result;
        } catch (RuntimeException e) {
            LOG.error("attack", "enderman check failed, MineColonies decides", e);
            return null;
        }
    }

    /**
     * Once at start: are the mixins in place? Loads (does not initialise) each target class so its mixins apply now;
     * the client list only on a client.
     */
    public static void report(boolean client) {
        List<String> targets = new java.util.ArrayList<>(SERVER_TARGETS);
        if (client) targets.addAll(CLIENT_TARGETS);
        List<String> missing = new java.util.ArrayList<>();
        for (String t : targets) {
            try {
                Class.forName(t, false, GuardEndermen.class.getClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                missing.add(t + " (class not found)");
                continue;
            }
            if (!CompatMixinPlugin.applied(t)) missing.add(t);
        }
        if (missing.isEmpty()) {
            LOG.info("patch applied ({}): guard mob lists show Enderman (Hostile) and Enderman (Unprovoked), calm endermen"
                    + " are attacked only with Unprovoked on", client ? "server and window" : "server");
        } else {
            LOG.warnOnce("missing", "patch NOT applied to {} (MineColonies changed?): guards use MineColonies' single Enderman switch", missing);
        }
    }
}

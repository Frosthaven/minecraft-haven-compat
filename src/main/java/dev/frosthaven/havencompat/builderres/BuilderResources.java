package dev.frosthaven.havencompat.builderres;

import com.minecolonies.core.colony.buildings.modules.BuildingResourcesModule;
import com.minecolonies.core.colony.buildings.utils.BuildingBuilderResource;
import com.minecolonies.core.entity.ai.workers.AbstractEntityAIStructure;
import com.minecolonies.core.entity.ai.workers.production.EntityAIQuarrier;
import dev.frosthaven.havencompat.Log;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * MineColonies 1.1.1368's builder hut page "Required Resources" (BuildingResourcesModule) after a server restart or a
 * colony load: the module saves only its step numbers, never the list (neededResources), so the list is empty until the
 * builder's AI counts the blueprint again; a builder that is not working (eating, sleeping, stuck at a Dining Hall) never
 * does. And the step: every time the builder's AI loads its blueprint (after each load of the builder) it sets the total
 * and the current step to 0 (setTotalStages), then puts the blueprint at the saved stage without moving the step, so the
 * page reads "Step 0/6" in the middle of a build and stays one or more steps behind until the build ends.
 * <p>
 * Here the list is saved with the module (tag {@link #TAG}) and read back at load; the builder's own recount replaces it
 * as before when it starts work. The step is the index of the stage the blueprint is put at, which is what MineColonies'
 * counter holds in a build without a load. The request buckets are not saved: requests are made as before.
 */
public final class BuilderResources {
    static final Log LOG = new Log("[builder resources] ");
    public static final String TAG = "havenNeeded";

    static final java.util.List<String> TARGETS = java.util.List.of(
            "com.minecolonies.core.colony.buildings.modules.BuildingResourcesModule",
            "com.minecolonies.core.entity.ai.workers.util.BuildingStructureHandler");

    private BuilderResources() {}

    /** The start-up line: are both mixins in place. */
    public static void report() {
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (String t : TARGETS) {
            try {
                Class.forName(t, false, BuilderResources.class.getClassLoader());
                if (!dev.frosthaven.havencompat.mixin.CompatMixinPlugin.applied(t)) missing.add(t);
            } catch (ClassNotFoundException | LinkageError e) {
                missing.add(t + " (class not found)");
            }
        }
        if (missing.isEmpty()) LOG.info("patch applied: the builder's Required Resources list is saved, its step follows the builder's stage");
        else LOG.warnOnce("missing", "patch NOT applied to {} (MineColonies changed?): the list is empty after a load until the builder works", missing);
    }

    /** Haven Compat's way into the module's private state (BuilderResourcesMixin). */
    public interface Access {
        void havenCompat$setCurrentStage(int stage);
        int havenCompat$currentStage();
    }

    public static void save(Map<String, BuildingBuilderResource> needed, HolderLookup.Provider provider, CompoundTag out) {
        ListTag list = new ListTag();
        for (BuildingBuilderResource r : needed.values()) {
            if (r.getItemStack().isEmpty() || r.getAmount() <= 0) continue;
            CompoundTag t = new CompoundTag();
            t.put("stack", r.getItemStack().copyWithCount(1).save(provider));
            t.putInt("amount", r.getAmount());
            list.add(t);
        }
        out.put(TAG, list);
    }

    /** The saved list into the module's (empty) map, keyed as BuildingResourcesModule.addNeededResource keys it. */
    public static void load(Map<String, BuildingBuilderResource> needed, HolderLookup.Provider provider, CompoundTag in) {
        if (!in.contains(TAG, Tag.TAG_LIST)) return;
        ListTag list = in.getList(TAG, Tag.TAG_COMPOUND);
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(provider, t.getCompound("stack"));
            int amount = t.getInt("amount");
            if (stack.isEmpty() || amount <= 0) continue;
            needed.put(stack.getDescriptionId() + "-" + stack.getComponentsPatch().hashCode(), new BuildingBuilderResource(stack, amount));
            n++;
        }
        if (n > 0) LOG.once("load", "a builder's Required Resources list kept through the load ({} materials)", n);
    }

    /**
     * BuildingStructureHandler.setStage: the blueprint is at stage index {@code index} of the builder's stage list. The
     * quarrier counts its layered stages its own way and is left alone.
     */
    public static void stageSet(AbstractEntityAIStructure<?, ?> ai, int index) {
        if (ai == null || ai instanceof EntityAIQuarrier || ai.building == null) return;
        BuildingResourcesModule module = ai.building.getFirstModuleOccurance(BuildingResourcesModule.class);
        if (!(module instanceof Access a)) return;
        int was = a.havenCompat$currentStage();
        if (was == index) return;
        a.havenCompat$setCurrentStage(index);
        module.markDirty();
        LOG.once("step", "a builder's step set to the stage it resumes at: {} (was {})", index, was);
    }
}

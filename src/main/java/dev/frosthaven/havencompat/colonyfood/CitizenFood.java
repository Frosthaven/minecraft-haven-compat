package dev.frosthaven.havencompat.colonyfood;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.interactionhandling.ChatPriority;
import com.minecolonies.api.colony.interactionhandling.InteractionValidatorRegistry;
import com.minecolonies.api.crafting.ItemStorage;
import com.minecolonies.api.inventory.InventoryCitizen;
import com.minecolonies.api.util.FoodUtils;
import com.minecolonies.api.util.InventoryUtils;
import com.minecolonies.api.util.constant.CitizenConstants;
import com.minecolonies.core.colony.buildings.modules.BuildingModules;
import com.minecolonies.core.colony.buildings.workerbuildings.BuildingCook;
import com.minecolonies.core.colony.interactionhandling.StandardInteraction;
import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.mixin.CompatMixinPlugin;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * MineColonies 1.1.1368's eat task (EntityAIEatTask): once a hungry citizen has picked a Dining Hall, it eats only food on
 * that hall's Menu, from the hall's racks and from its own inventory alike, and it stays in the task until its saturation
 * reaches 60. A hall with an empty Menu, or with none of its Menu's food in stock, is a dead end: the citizen waits there
 * forever and never works again, even with other food in its hands. MineColonies' own hint for carried food ("betterfood")
 * never shows: its validator (CitizenData.needsBetterFood) tests the same predicate twice and is always false.
 * <p>
 * Here: only chat lines. What, when and whether a citizen eats stays MineColonies' own; a citizen at a hall that gives it
 * nothing says why and what the player can do (its chat window, the blocking icon over its head, the colony map).
 */
public final class CitizenFood {
    static final Log LOG = new Log("[citizen food] ");
    static final String EAT_TASK = "com.minecolonies.core.entity.ai.minimal.EntityAIEatTask";

    public static final Component MENU_EMPTY = Component.translatable("haven_compat.citizen_food.menu_empty");
    public static final Component MENU_UNSTOCKED = Component.translatable("haven_compat.citizen_food.menu_unstocked");
    public static final Component OFF_MENU = Component.translatable("haven_compat.citizen_food.off_menu");

    private CitizenFood() {}

    /** The validators: a message stays while the citizen is still hungry and the hall is still as it was. */
    public static void register() {
        InteractionValidatorRegistry.registerStandardPredicate(MENU_EMPTY, c -> hungry(c) && hall(c) instanceof BuildingCook h && menu(h).isEmpty());
        InteractionValidatorRegistry.registerStandardPredicate(MENU_UNSTOCKED,
                c -> hungry(c) && hall(c) instanceof BuildingCook h && !menu(h).isEmpty() && !stocked(h));
        InteractionValidatorRegistry.registerStandardPredicate(OFF_MENU,
                c -> hungry(c) && hall(c) instanceof BuildingCook h && offMenuSlot(c, menu(h)) != -1 && !onMenuInHand(c, menu(h)));
        boolean applied;
        try {
            Class.forName(EAT_TASK, false, CitizenFood.class.getClassLoader());
            applied = CompatMixinPlugin.applied(EAT_TASK);
        } catch (ClassNotFoundException | LinkageError e) {
            applied = false;
        }
        if (applied) LOG.info("patch applied: a Dining Hall that feeds no one says why in the citizen's chat (eating unchanged)");
        else LOG.warnOnce("missing", "patch NOT applied to {} (MineColonies changed?): no Dining Hall chat lines", EAT_TASK);
    }

    /**
     * hasFood() found no Menu food in the citizen's hands ({@code found} -1, a hall chosen) but it carries other food it
     * could eat: tell the player. Only a chat line; MineColonies' answer is not changed (the caller returns found).
     */
    public static void noted(int found, ICitizenData citizen, InventoryCitizen inventory, IBuilding restaurant) {
        if (found != -1 || restaurant == null) return;
        if (offMenuSlot(citizen, inventory, menu(restaurant)) != -1) say(citizen, OFF_MENU, ChatPriority.IMPORTANT);
    }

    /** getFoodYourself found nothing on the Menu in the hall: tell the player when the Menu is empty or out of stock. */
    public static void nothingAtHall(ICitizenData citizen, IBuilding hall) {
        if (!(hall instanceof BuildingCook)) return;
        Set<ItemStorage> menu = menu(hall);
        if (menu.isEmpty()) say(citizen, MENU_EMPTY, ChatPriority.BLOCKING);
        else if (!stocked(hall)) say(citizen, MENU_UNSTOCKED, ChatPriority.BLOCKING);
    }

    static void say(ICitizenData citizen, Component text, ChatPriority priority) {
        citizen.triggerInteraction(new StandardInteraction(text, priority));
        LOG.once("say:" + ((net.minecraft.network.chat.contents.TranslatableContents) text.getContents()).getKey(),
                "{} at a Dining Hall: {}", citizen.getName(), text.getString());
    }

    static boolean hungry(ICitizenData c) {
        return c.getSaturation() < CitizenConstants.AVERAGE_SATURATION;
    }

    /** The hall the eat task picks (EntityAIEatTask.waitForFood): the best one from the work building, else the citizen. */
    static IBuilding hall(ICitizenData c) {
        if (c.getColony() == null) return null;
        BlockPos from = c.getWorkBuilding() != null ? c.getWorkBuilding().getPosition()
                : c.getEntity().map(e -> e.blockPosition()).orElse(null);
        if (from == null) return null;
        BlockPos at = c.getColony().getServerBuildingManager().getBestBuilding(from, BuildingCook.class);
        return at == null ? null : c.getColony().getServerBuildingManager().getBuilding(at);
    }

    static Set<ItemStorage> menu(IBuilding hall) {
        return hall.getModule(BuildingModules.RESTAURANT_MENU).getMenu();
    }

    /** Some food of the Menu lies in the hall (its racks and hut block). */
    static boolean stocked(IBuilding hall) {
        Set<ItemStorage> menu = menu(hall);
        return !menu.isEmpty() && InventoryUtils.getCountFromBuilding(hall, new ArrayList<>(menu)) > 0;
    }

    static int offMenuSlot(ICitizenData c, Set<ItemStorage> menu) {
        return offMenuSlot(c, c.getInventory(), menu);
    }

    /** The carried food slot a citizen may eat (FoodUtils.canEat) that is not on the Menu, the most filling first. */
    static int offMenuSlot(ICitizenData c, InventoryCitizen inv, Set<ItemStorage> menu) {
        int best = -1, bestFood = -1;
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s.isEmpty() || menu.contains(new ItemStorage(s)) || !FoodUtils.canEat(s, c.getHomeBuilding(), c.getWorkBuilding())) continue;
            var food = s.getFoodProperties(null);
            int n = food == null ? 0 : food.nutrition();
            if (n > bestFood) { best = i; bestFood = n; }
        }
        return best;
    }

    static boolean onMenuInHand(ICitizenData c, Set<ItemStorage> menu) {
        InventoryCitizen inv = c.getInventory();
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (!s.isEmpty() && menu.contains(new ItemStorage(s)) && FoodUtils.canEat(s, c.getHomeBuilding(), c.getWorkBuilding())) return true;
        }
        return false;
    }
}

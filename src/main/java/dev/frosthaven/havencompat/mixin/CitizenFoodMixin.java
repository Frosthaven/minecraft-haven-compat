package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.crafting.ItemStorage;
import com.minecolonies.core.entity.citizen.EntityCitizen;
import dev.frosthaven.havencompat.colonyfood.CitizenFood;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * EntityAIEatTask: a hall that feeds no one says why in the citizen's chat (see CitizenFood). Both hooks return
 * MineColonies' own value unchanged: eating stays exactly as MineColonies made it.
 */
@Mixin(targets = "com.minecolonies.core.entity.ai.minimal.EntityAIEatTask", remap = false)
public abstract class CitizenFoodMixin {
    @Shadow @Final private EntityCitizen citizen;
    @Shadow private IBuilding restaurant;

    @ModifyExpressionValue(method = "hasFood", at = @At(value = "INVOKE",
        target = "Lcom/minecolonies/api/util/FoodUtils;getBestFoodForCitizen(Lcom/minecolonies/api/inventory/InventoryCitizen;Lcom/minecolonies/api/colony/ICitizenData;Ljava/util/Set;)I"))
    private int havenCompat$offMenuNote(int found) {
        CitizenFood.noted(found, citizen.getCitizenData(), citizen.getInventoryCitizen(), restaurant);
        return found;
    }

    @WrapOperation(method = "getFoodYourself", at = @At(value = "INVOKE",
        target = "Lcom/minecolonies/api/util/FoodUtils;checkForFoodInBuilding(Lcom/minecolonies/api/colony/ICitizenData;Ljava/util/Set;Lcom/minecolonies/api/colony/buildings/IBuilding;)Lcom/minecolonies/api/crafting/ItemStorage;"))
    private ItemStorage havenCompat$nothingAtHall(ICitizenData data, Set<ItemStorage> menu, IBuilding hall, Operation<ItemStorage> original) {
        ItemStorage found = original.call(data, menu, hall);
        if (found == null) CitizenFood.nothingAtHall(data, hall);
        return found;
    }
}

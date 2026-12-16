package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.entities.DuplicateEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.TransientEntitySectionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A new copy of an entity replaces the old copy with the same UUID in this level; see {@link DuplicateEntity}. */
@Mixin(ClientLevel.class)
public abstract class DuplicateEntityMixin {
    @Shadow @Final private TransientEntitySectionManager<Entity> entityStorage;

    @Inject(method = "addEntity", at = @At("HEAD"))
    private void haven_compat$replaceOldCopy(Entity entity, CallbackInfo ci) {
        DuplicateEntity.beforeAdd((ClientLevel) (Object) this, entityStorage.getEntityGetter().get(entity.getUUID()), entity);
    }
}

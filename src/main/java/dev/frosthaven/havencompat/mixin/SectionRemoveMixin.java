package dev.frosthaven.havencompat.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.frosthaven.havencompat.entities.SectionRemove;
import java.util.List;
import net.minecraft.util.ClassInstanceMultiMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An entity section drops the entity itself, not the first one equal to it; see {@link SectionRemove}. */
@Mixin(ClassInstanceMultiMap.class)
public abstract class SectionRemoveMixin {
    @WrapOperation(method = "remove", at = @At(value = "INVOKE", target = "Ljava/util/List;remove(Ljava/lang/Object;)Z"))
    private boolean haven_compat$removeSame(List<?> list, Object key, Operation<Boolean> original) {
        return SectionRemove.removeSame(list, key);
    }
}

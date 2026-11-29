package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.schematics.StateTurn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Create Ore Excavation's machine parts (the hidden blocks around a Drilling Machine or Fluid Extractor, its item and
 * fluid ports and its rotation input) had no {@code rotate}/{@code mirror}. Each part's {@code facing} points at the
 * neighbour it hangs on and falls away without one there, and the input's {@code shaft} is the side its shaft is on: a
 * turned schematic kept both, so 11 of a printed Drilling Machine's 17 blocks fell away, the input among them ("speed
 * issue" on the machine; Shane's ore excavator, 2026-11-29). The core block already turned.
 */
@Pseudo
@Mixin(targets = {"com.tom.createores.block.MultiblockBlock", "com.tom.createores.block.IOBlock", "com.tom.createores.block.KineticInputBlock"}, remap = false)
public abstract class DrillPartTurnMixin extends Block {
    private DrillPartTurnMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return StateTurn.namedDirection(StateTurn.namedDirection(state, "facing", rotation::rotate), "shaft", rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return StateTurn.namedDirection(StateTurn.namedDirection(state, "facing", mirror::mirror), "shaft", mirror::mirror);
    }
}

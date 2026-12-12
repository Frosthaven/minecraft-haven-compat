package dev.frosthaven.havencompat.leaks;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import dev.frosthaven.havencompat.Log;
import java.lang.ref.WeakReference;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Create queues every contraption entity that joins a level ({@code ContraptionHandler.queuedAdditions}, strong
 * references) and moves the queue into its weak collision map in {@code ContraptionHandler.tick}. On the client that tick
 * runs for {@code Minecraft.level} only. Immersive Portals keeps a client level for each dimension a portal shows; a
 * contraption or train carriage that joins one of those stays in that level's queue until the player goes there, with its
 * contraption, block entities and Flywheel visuals (heap dump of a 3 hour session, 2026-12-12: 503 carriage entities for 4
 * carriages, 552 bearing contraptions for 8, growing by about 3 a minute each).
 * {@code mixin/ContraptionQueueMixin} puts such an entity straight into the weak map, which is where the tick would put it.
 */
public final class ContraptionQueues {
    private static final Log LOG = new Log("[contraption queue] ");
    /** the weak map of a level Create does not tick gets its dead entries removed at this size */
    static final int PRUNE_AT = 256;

    private ContraptionQueues() {}

    /** From the mixin, client only: true when the entity went into the weak map and Create's queue must not get it */
    public static boolean offLevel(Entity entity, Level world) {
        if (!world.isClientSide || !(entity instanceof AbstractContraptionEntity contraption)) return false;
        // Create's own tick empties the queue of the player's level. Not Minecraft.level: Immersive Portals sets that to the
        // portal's level while it handles that level's packets (ClientWorldLoader.withSwitchedWorld), so it is wrong here.
        Minecraft mc = Minecraft.getInstance();
        Level ticked = mc.player != null ? mc.player.level() : mc.level;
        if (world == ticked) return false;
        Map<Integer, WeakReference<AbstractContraptionEntity>> loaded = ContraptionHandler.loadedContraptions.get(world);
        if (loaded.size() >= PRUNE_AT) {
            loaded.values().removeIf(r -> {
                AbstractContraptionEntity e = r.get();
                return e == null || !e.isAliveOrStale();
            });
        }
        loaded.put(contraption.getId(), new WeakReference<>(contraption));
        LOG.once("weak", "contraptions in a dimension seen through a portal are held weakly ({} first)", world.dimension().location());
        return true;
    }
}

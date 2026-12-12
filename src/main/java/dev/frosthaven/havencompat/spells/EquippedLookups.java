package dev.frosthaven.havencompat.spells;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.frosthaven.havencompat.Log;
import dev.frosthaven.havencompat.mixin.CompatMixinPlugin;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Iron's Spellbooks 3.16.3 hooks {@code Entity.isInvisibleTo(Player)} (its {@code EntityMixin}): for every entity it asks
 * {@code CurioBaseItem.isEquippedBy(viewer)} whether the viewer wears the Ring of Visibility
 * ({@code irons_spellbooks:invisibility_ring}). JourneyMap's minimap icons, mob health bars and name tags ask that for
 * every entity in every frame (study 2026-12-12: 7 % of the render thread at Shane's shop, 57 animals). Each ask goes
 * through {@code CuriosApi.getCuriosInventory} and {@code findFirstCurio(Item)}, which builds its cache key as text
 * ({@code Curios.itemCacheKey}: the item id plus every default component) and then answers from Curios 9.5.1's own
 * cache for the same game tick (an entry at most 1 s old). So inside one frame the answer cannot change: no packet runs
 * during a frame, and Curios would give its cached answer anyway.
 * <p>
 * Here the first answer for the local player is kept until the frame ends, per item: one Curios lookup per item per
 * frame instead of one per entity. Only on the render thread, only between {@code RenderFrameEvent.Pre} and
 * {@code Post}, only for {@code Minecraft.player} and the same game time; every other call goes to Iron's and Curios
 * unchanged. The per-entity part of {@code isInvisibleTo} (spectator, invisibility, team rules) is vanilla's and runs
 * as before. Curios has no cheaper query: {@code findFirstCurio(Predicate)} skips the key but scans every slot uncached.
 */
public final class EquippedLookups {
    private static final Log LOG = new Log("[curio lookups] ");
    static final String TARGET = "io.redspace.ironsspellbooks.item.curios.CurioBaseItem";

    private static final Map<Object, Boolean> ANSWERS = new IdentityHashMap<>();
    private static boolean inFrame;
    private static LivingEntity player;
    private static long gameTime;

    private EquippedLookups() {}

    public static void register(IEventBus bus) {
        bus.addListener((RenderFrameEvent.Pre e) -> { clear(); inFrame = true; });
        bus.addListener((RenderFrameEvent.Post e) -> { inFrame = false; clear(); });   // holds no player between frames
    }

    private static void clear() {
        ANSWERS.clear();
        player = null;
    }

    /** The answer kept for this frame, or null: ask Iron's (then {@link #store}). */
    public static Boolean cached(Object item, LivingEntity entity) {
        if (!usable(entity)) return null;
        if (entity != player || entity.level().getGameTime() != gameTime) return null;
        return ANSWERS.get(item);
    }

    /** Keeps Iron's own answer for the rest of this frame. */
    public static void store(Object item, LivingEntity entity, boolean equipped) {
        if (!usable(entity)) return;
        long now = entity.level().getGameTime();
        if (entity != player || now != gameTime) {
            ANSWERS.clear();
            player = entity;
            gameTime = now;
        }
        ANSWERS.put(item, equipped);
        LOG.once("on", "Iron's Spellbooks' curio checks for the local player: one Curios lookup per item per frame (first: {} -> {})",
                item, equipped);
    }

    private static boolean usable(LivingEntity entity) {
        return inFrame && entity != null && RenderSystem.isOnRenderThread() && entity == Minecraft.getInstance().player;
    }

    /** Once at client setup: is the mixin on Iron's {@code CurioBaseItem.isEquippedBy} in place? */
    public static void report() {
        try {
            Class<?> c = Class.forName(TARGET, false, EquippedLookups.class.getClassLoader());
            c.getDeclaredMethod("isEquippedBy", LivingEntity.class);
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError e) {
            LOG.warnOnce("missing", "Iron's Spellbooks has no CurioBaseItem.isEquippedBy(LivingEntity) ({}): its curio checks stay as they are", e.toString());
            return;
        }
        if (!CompatMixinPlugin.applied(TARGET)) {
            LOG.warnOnce("missing", "patch NOT applied to {}: Iron's Spellbooks' curio checks stay as they are", TARGET);
        }
    }
}

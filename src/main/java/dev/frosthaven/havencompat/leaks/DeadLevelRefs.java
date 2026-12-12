package dev.frosthaven.havencompat.leaks;

import dev.frosthaven.havencompat.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Client levels that are dropped (a dimension change by command or waystone, Immersive Portals' levels at that change)
 * stayed in memory through static maps of other mods (heap dump 2026-12-12, 5 command teleports out and back: 20 client
 * levels, 11 local players, 89 bearing contraptions, 83 Flywheel visualization managers; shortest paths):
 * <ul>
 * <li>Flywheel's {@code VisualizationManagerImpl.MANAGERS} (a {@code LevelAttached} with strong keys) holds a manager for each
 * Create contraption's render level ({@code VirtualRenderWorld}, which wraps the real level). Flywheel removes an entry only
 * at that exact level's unload, which a render level never has. Its render levels go with the real level's unload here.</li>
 * <li>Immersive Portals' Create train integration keeps the last portal or driver entity per carriage
 * ({@code IPCreateCarriageCrossing.APPROACHES}, {@code PORTALS}, {@code LAST}; {@code IPCreateClientCarriageDriver.CLAIMS});
 * the carriage keys live for the session, so a value from a dropped level kept that level. Such entries go at its unload.</li>
 * </ul>
 * NTGL's player map is {@link NtglPlayers}. Runs on {@link LevelEvent.Unload} of a client level: vanilla's for the player's
 * old level, {@link LevelUnloads} for Immersive Portals' others.
 */
public final class DeadLevelRefs {
    private static final Log LOG = new Log("[dead level refs] ");
    private static final String[][] IP_MAPS = {
            {"qouteall.imm_ptl.core.compat.create_integration.IPCreateCarriageCrossing", "APPROACHES"},
            {"qouteall.imm_ptl.core.compat.create_integration.IPCreateCarriageCrossing", "PORTALS"},
            {"qouteall.imm_ptl.core.compat.create_integration.IPCreateCarriageCrossing", "LAST"},
            {"qouteall.imm_ptl.core.compat.create_integration.IPCreateClientCarriageDriver", "CLAIMS"}};

    private static boolean flywheelBroken;
    private static Map<LevelAccessor, ?> managers;
    private static Field renderLevelParent;
    private static Method invalidateLevel;
    private static List<Map<?, ?>> ipMaps;

    private DeadLevelRefs() {}

    public static void register(IEventBus bus) {
        bus.addListener((LevelEvent.Unload e) -> {
            if (e.getLevel() instanceof ClientLevel level) dropped(level);
        });
    }

    private static void dropped(ClientLevel level) {
        int views = 0, ip = 0;
        try {
            views = renderLevels(level);
        } catch (RuntimeException | LinkageError e) {
            LOG.error("flywheel", "the render levels of a dropped client level could not be let go", e);
        }
        try {
            ip = portalEntries(level);
        } catch (RuntimeException | LinkageError e) {
            LOG.error("ip", "Immersive Portals' train entries of a dropped client level could not be let go", e);
        }
        if (views + ip > 0) LOG.once("first", "a dropped client level is let go: {} contraption render levels, {} portal train entries (first time; {})",
                views, ip, level.dimension().location());
    }

    /** Flywheel managers of Create render levels that wrap the dropped level */
    private static int renderLevels(ClientLevel level) {
        if (!flywheelReady()) return 0;
        List<LevelAccessor> dead = new ArrayList<>();
        for (LevelAccessor key : List.copyOf(managers.keySet())) {
            try {
                if (renderLevelParent.getDeclaringClass().isInstance(key) && renderLevelParent.get(key) == level) dead.add(key);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        for (LevelAccessor key : dead) {
            try {
                invalidateLevel.invoke(null, key);   // every LevelAttached, as Flywheel does at a level's unload
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return dead.size();
    }

    @SuppressWarnings("unchecked")
    private static boolean flywheelReady() {
        if (managers != null || flywheelBroken) return managers != null;
        try {
            Class<?> attached = Class.forName("dev.engine_room.flywheel.lib.util.LevelAttached");
            Field mf = Class.forName("dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl").getDeclaredField("MANAGERS");
            mf.setAccessible(true);
            Field cf = attached.getDeclaredField("cache");
            cf.setAccessible(true);
            Object cache = cf.get(mf.get(null));
            managers = ((com.google.common.cache.Cache<LevelAccessor, ?>) cache).asMap();
            renderLevelParent = Class.forName("com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld").getDeclaredField("level");
            renderLevelParent.setAccessible(true);
            invalidateLevel = attached.getMethod("invalidateLevel", LevelAccessor.class);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            flywheelBroken = true;
            managers = null;
            LOG.warnOnce("flywheel-fields", "Flywheel's or Create's fields are not where they were; render levels of dropped levels are kept as before: {}", e.toString());
        }
        return managers != null;
    }

    /** Immersive Portals' Create train entries whose portal or carriage entity is in the dropped level */
    private static int portalEntries(ClientLevel level) {
        if (ipMaps == null) ipMaps = net.neoforged.fml.ModList.get().isLoaded("immersive_portals_core") ? ipMaps() : List.of();
        int n = 0;
        for (Map<?, ?> map : ipMaps) {
            synchronized (map) {   // Collections.synchronizedMap locks on itself; the plain WeakHashMap is used on this thread only
                int before = map.size();
                map.values().removeIf(v -> levelOf(v) == level);
                n += before - map.size();
            }
        }
        return n;
    }

    private static List<Map<?, ?>> ipMaps() {
        List<Map<?, ?>> out = new ArrayList<>();
        for (String[] m : IP_MAPS) {
            try {
                Field f = Class.forName(m[0]).getDeclaredField(m[1]);
                f.setAccessible(true);
                out.add((Map<?, ?>) f.get(null));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                LOG.warnOnce("ip-" + m[1], "Immersive Portals' {} is not where it was; its entries of dropped levels are kept as before: {}", m[1], e.toString());
            }
        }
        return out;
    }

    /** the level of the entity an entry value holds: a field of entity type, or one inside a field (Crossing.via.portal) */
    private static Object levelOf(Object value) {
        if (value == null) return null;
        for (Field f : fields(value.getClass())) {
            Object o = get(f, value);
            if (o instanceof Entity e) return e.level();
            if (o != null && o.getClass().getName().startsWith("qouteall.")) {
                for (Field g : fields(o.getClass())) if (get(g, o) instanceof Entity e) return e.level();
            }
        }
        return null;
    }

    private static final Map<Class<?>, List<Field>> FIELDS = new java.util.concurrent.ConcurrentHashMap<>();

    private static List<Field> fields(Class<?> c) {
        return FIELDS.computeIfAbsent(c, k -> {
            List<Field> out = new ArrayList<>();
            for (Field f : k.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                try {
                    f.setAccessible(true);
                    out.add(f);
                } catch (RuntimeException e) {
                    // not readable: skipped
                }
            }
            return out;
        });
    }

    private static Object get(Field f, Object o) {
        try {
            return f.get(o);
        } catch (IllegalAccessException e) {
            return null;
        }
    }
}

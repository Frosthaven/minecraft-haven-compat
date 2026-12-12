package dev.frosthaven.havencompat.sounds;

import dev.frosthaven.havencompat.Log;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.world.phys.Vec3;

/**
 * The client starts every positional sound it is asked to play, also far beyond the distance at which it can be heard:
 * {@code SoundEngine.play} creates a channel (it waits for the sound thread, where Sound Physics Remastered traces
 * rays for each new sound) and the sound plays at zero volume. At Shane's shop (frame study 2026-12-12) about 90 a
 * second were {@code item.bucket.fill} from six Create hose pulleys 46 to 50 blocks away (server packets: Sound Physics'
 * {@code sound_distance_allowance} 4.0 sends sounds to players up to 4 times vanilla's 16 blocks), and more were Create
 * funnel flaps and steam 130 to 144 blocks away (made by the client itself).
 * <p>
 * Here a sound is not started when the listener is farther from it than the engine's own audible range plus
 * {@link #MARGIN_BLOCKS}: {@code max(volume, 1) x attenuation_distance} (sounds.json, default 16), divided by Sound
 * Physics' {@code attenuation_factor}, exactly what the engine gives OpenAL as the distance where the volume reaches 0.
 * So every sound keeps its own designed range (whistles 64, trains 128, explosions 16 x volume, thunder at volume
 * 10,000) with no list. Never filtered: relative and non-attenuated sounds (music, UI, global events), sounds that
 * update themselves ({@link TickableSoundInstance}: moving or looping sounds the player may walk into), looping
 * sounds and streamed sounds (records).
 */
public final class FarSounds {
    private static final Log LOG = new Log("[far sounds] ");
    /** Room for a player who moves toward a one-shot sound while it plays. */
    public static final double MARGIN_BLOCKS = 8;
    private static float factor = Float.NaN;

    private FarSounds() {}

    /** Once at client setup: is the mixin on {@code SoundEngine.play} in place? */
    public static void report() {
        try {
            Class.forName("net.minecraft.client.sounds.SoundEngine", false, FarSounds.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return;
        }
        if (!dev.frosthaven.havencompat.mixin.CompatMixinPlugin.applied("net.minecraft.client.sounds.SoundEngine")) {
            LOG.warnOnce("missing", "patch NOT applied to SoundEngine.play: far sounds start as before");
        }
    }

    /** True when this sound cannot be heard from the listener's position: do not start it. */
    public static boolean skip(SoundInstance instance, Sound sound, Vec3 listener) {
        if (instance == null || sound == null || listener == null) return false;
        if (instance.isRelative() || instance.getAttenuation() != SoundInstance.Attenuation.LINEAR) return false;
        if (instance instanceof TickableSoundInstance || instance.isLooping() || sound.shouldStream()) return false;
        double range = Math.max(instance.getVolume(), 1.0F) * sound.getAttenuationDistance() / attenuationFactor() + MARGIN_BLOCKS;
        double dx = instance.getX() - listener.x, dy = instance.getY() - listener.y, dz = instance.getZ() - listener.z;
        if (dx * dx + dy * dy + dz * dz <= range * range) return false;
        LOG.once("on", "sounds beyond their own audible range (+{} blocks) are not started (first: {} at {} blocks, range {})",
                (int) MARGIN_BLOCKS, instance.getLocation(), (int) Math.sqrt(dx * dx + dy * dy + dz * dz), (int) range);
        return true;
    }

    /** Sound Physics Remastered's attenuation_factor (it divides the engine's attenuation distance by it), else 1. */
    static float attenuationFactor() {
        if (Float.isNaN(factor)) {
            factor = 1.0F;
            try {
                Object config = Class.forName("com.sonicether.soundphysics.SoundPhysicsMod").getField("CONFIG").get(null);
                Object enabled = config.getClass().getField("enabled").get(config);
                Object entry = config.getClass().getField("attenuationFactor").get(config);
                boolean on = (Boolean) enabled.getClass().getMethod("get").invoke(enabled);
                float f = ((Number) entry.getClass().getMethod("get").invoke(entry)).floatValue();
                if (on && f > 0) factor = f;
                LOG.once("factor", "Sound Physics attenuation_factor {} (enabled {})", f, on);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                LOG.once("factor", "no Sound Physics config ({}): attenuation factor 1", e.toString());
            }
        }
        return factor;
    }
}

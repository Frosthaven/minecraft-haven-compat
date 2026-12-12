package dev.frosthaven.havencompat;

import dev.frosthaven.havencompat.defaults.ShaderOptions;
import dev.frosthaven.havencompat.defaults.TitleDefaults;
import dev.frosthaven.havencompat.jade.JadeNotch;
import dev.frosthaven.havencompat.keys.MacInputLogs;
import dev.frosthaven.havencompat.keys.MacInputOptions;
import dev.frosthaven.havencompat.portals.PortalShaderGuard;
import dev.frosthaven.havencompat.servers.ServerListSync;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Fixes between mods of the Haven pack that belong to none of them, one package per fix, each one off when the mods
 * it is about are absent. Client side, except {@code mekanism} (a server mixin; on a dedicated server this class is not
 * built, only the mixins in the "mixins" list apply):
 *  - {@code portals}: Immersive Portals with Iris shaders on a driver without OpenGL 4.3 (macOS): the main framebuffer
 *    keeps its stencil so the depth blit is legal, and the 4.3-only copy is replaced by a blit (the mixins); if those
 *    patches are not in place, {@link PortalShaderGuard} holds Immersive Portals off while shaders are on instead of
 *    letting the JVM abort. {@link dev.frosthaven.havencompat.portals.PipelinePrewarm} (through a mixin on Iris's
 *    PipelineManager) builds the other dimensions' shader pipelines behind the loading screen, so the first look
 *    through a portal does not link shaders and rebuild every chunk.
 *  - {@code servers}: the pack's server entries stay current in the player's server list (address changes reach
 *    instances that already had the list, which Default Options' first-launch copy never does).
 *  - {@code updates}: mods' own "update available" screens are off (Create Deep Seas): the pack manages mod versions.
 *  - {@code jade}: on macOS, Jade's box moves below the camera notch (the pack's {@code jade} defaults), unless the
 *    player moved it themselves.
 *  - {@code keys}: on macOS, Control + the drop key drops the whole stack (two macOS-only mixins); MacOS Input Fixes'
 *    per-scroll INFO logging is set to WARN, and its options get the pack's values once (Cmd for shortcuts).
 *  - {@code mekanism} (server): Mekanism's block update packets (a fluid tank's level, a machine's state) reach the
 *    players again under Immersive Portals' chunk tracking ({@link dev.frosthaven.havencompat.mekanism.ChunkWatchers}).
 *  - {@code mekanism} (client): while a shader pack is in use, the chemical contents of Mekanism multiblocks take full
 *    block light so they show in dark rooms ({@link dev.frosthaven.havencompat.mekanism.ChemicalGlow}; a mixin, nothing
 *    registered here).
 *  - {@code packs}: resource packs made for another pack format count as compatible (no warning, no confirmation,
 *    kept when enabled by the pack defaults); see {@link dev.frosthaven.havencompat.packs.OldPacks}.
 *  - {@code trash}: TrashSlot's trash slot stays visible on the screens the pack lists ({@code trashSlot} in the pack
 *    defaults); its toggle key no longer hides it there (two mixins, no class of ours registered here).
 *  - {@code binder}: Easy Mob Farm's card binder gets a search box (client only) and a remembered sort that moves the real cards; see
 *    {@link dev.frosthaven.havencompat.binder.BinderFix}.
 *  - {@code portals}: the Immersive Portal Rendering setting (mod list, Config): Normal, or Disabled for a purple plane
 *    with no view through it ({@link dev.frosthaven.havencompat.portals.PortalView}).
 *  - {@code journeymap}: a second key for the fullscreen map (default M, beside JourneyMap's J), see
 *    {@link dev.frosthaven.havencompat.journeymap.MapSecondKey}.
 *  - {@code signs}: Unlocked Typing's row on the sign screen moves off Big Sign Writer's row when both are installed.
 *  - {@code defaults}: the pack's one-time defaults (moved here from haven-create-ui-ux, an optional mod): the listed
 *    resource packs enabled once and order fixes, before the first resource load (no extra reload), the loading
 *    screens black (Monochrome Logo, once), key binding moves off clashing defaults (once), the first-run shader pack per OS, and per-OS shader pack options (macOS: Complementary
 *    at Block Reflection Quality Low, so Apple's 16 texture units hold Deep Seas' hull sampler too).
 */
@Mod(value = HavenCompat.ID, dist = Dist.CLIENT)
public final class HavenCompat {
    public static final String ID = "haven_compat";

    public HavenCompat(IEventBus modBus, ModContainer container) {
        dev.frosthaven.havencompat.contraptions.ScreensAtCrossings.register();   /* an open container screen closes when the player changes level (Immersive Portals keeps the player) */
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            dev.frosthaven.havencompat.contraptions.SeatMaps.register();   /* a Create seat list for a carriage in another level (a portal) is used, not dropped */
            dev.frosthaven.havencompat.bleach.BleachClient.register(modBus);
            dev.frosthaven.havencompat.contraptions.ElevatorFloorsClient.register();  /* a cabin here with no floors asks for them ("No Floors" after a portal) */
        }
        if (net.neoforged.fml.ModList.get().isLoaded("create") && net.neoforged.fml.ModList.get().isLoaded("createoxidized")) {
            dev.frosthaven.havencompat.oxidation.AgedParts.init();   // aged moving parts of the extra copper blocks
        }
        if (net.neoforged.fml.ModList.get().isLoaded("create") && net.neoforged.fml.ModList.get().isLoaded("create_connected")
                && net.neoforged.fml.ModList.get().isLoaded("create_dragons_plus")) {
            dev.frosthaven.havencompat.dyeing.NozzleValueBox.register(NeoForge.EVENT_BUS);
        }
        if (net.neoforged.fml.ModList.get().isLoaded("torchmaster") && net.neoforged.fml.ModList.get().isLoaded("journeymap")) {
            dev.frosthaven.havencompat.megatorch.MegatorchAreasClient.register();
        }
        if (net.neoforged.fml.ModList.get().isLoaded("journeymap")) {
            dev.frosthaven.havencompat.journeymap.MapSecondKey.register(modBus, NeoForge.EVENT_BUS);
        }
        if (net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks") && net.neoforged.fml.ModList.get().isLoaded("curios")) {
            dev.frosthaven.havencompat.spells.EquippedLookups.register(NeoForge.EVENT_BUS);   /* Iron's ring check once per frame, not per entity */
            modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, e -> dev.frosthaven.havencompat.spells.EquippedLookups.report());
        }
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, e -> dev.frosthaven.havencompat.deployers.HeldItemDistance.report());
        }
        modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, e -> dev.frosthaven.havencompat.sounds.FarSounds.report());   /* sounds nobody can hear are not started */
        dev.frosthaven.havencompat.hud.HudPoseGuard.register(NeoForge.EVENT_BUS);
        PortalShaderGuard.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.portals.WarmQueue.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.portals.PortalWarm.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.portals.StartupWarm.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.portals.LatePassengers.register(NeoForge.EVENT_BUS);
        if (net.neoforged.fml.ModList.get().isLoaded("create") || net.neoforged.fml.ModList.get().isLoaded("sophisticatedcore")) dev.frosthaven.havencompat.contraptions.StorageMenus.register(NeoForge.EVENT_BUS);
        if (net.neoforged.fml.ModList.get().isLoaded("immersive_portals_core")) dev.frosthaven.havencompat.leaks.LevelUnloads.register(NeoForge.EVENT_BUS);
        if (net.neoforged.fml.ModList.get().isLoaded("ntgl")) dev.frosthaven.havencompat.leaks.NtglPlayers.register(NeoForge.EVENT_BUS);
        if (net.neoforged.fml.ModList.get().isLoaded("create")) dev.frosthaven.havencompat.leaks.DeadLevelRefs.register(NeoForge.EVENT_BUS);
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {   /* steam engine and blaze burner effects: off far away, burner particles on a budget near */
            modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, e -> dev.frosthaven.havencompat.steam.SteamEffects.report());
        }
        ServerListSync.register(NeoForge.EVENT_BUS);
        JadeNotch.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.binder.BinderFix.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.signs.SignEditorLayout.register(NeoForge.EVENT_BUS);
        dev.frosthaven.havencompat.portals.PortalView.SETTING.load();
        dev.frosthaven.havencompat.portals.PortalView.DISTANCE.load();
        dev.frosthaven.havencompat.createdistance.CreateAnimationDistance.SETTING.load();
        dev.frosthaven.havencompat.createdistance.CreateEffectsNearby.SETTING.load();
        dev.frosthaven.havencompat.animations.PlayerAnimationData.SETTING.load();
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, (mod, parent) -> new dev.frosthaven.havencompat.settings.HavenSettingsScreen(parent));
        ShaderOptions.apply();   // before Iris loads its pack
        TitleDefaults.register(NeoForge.EVENT_BUS);
        MacInputLogs.quiet();
        MacInputOptions.apply();   // before MacOS Input Fixes reads its options at client setup
    }
}

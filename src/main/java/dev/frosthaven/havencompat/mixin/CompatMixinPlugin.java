package dev.frosthaven.havencompat.mixin;

import dev.frosthaven.havencompat.Os;
import dev.frosthaven.havencompat.portals.PortalDepth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Each mixin applies only when the mods it is about are installed (their mod ids in the loading mod list), so the jar
 * is safe in any pack. The Immersive Portals ones are also recorded in {@link PortalDepth#patched(String)} so
 * {@code PortalShaderGuard} knows whether that fix is in place or it must fall back to holding portals off.
 */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
    /** Mixin class (simple name) -> the mod ids it needs, all of them. */
    private static final Map<String, List<String>> MODS_OF = Map.ofEntries(
            Map.entry("PortalStencilHoldMixin", List.of("immersive_portals_core")),
            Map.entry("PortalDepthCopyMixin", List.of("immersive_portals_core")),
            Map.entry("DeepSeasUpdateCheckMixin", List.of("create_submarine")),
            Map.entry("IrisPipelinePrewarmMixin", List.of("iris")),
            Map.entry("VeilIrisBindMixin", List.of("veil", "iris")),
            Map.entry("ShadowPassScreenGuardMixin", List.of("iris")),
            Map.entry("OxidationRegisterIdMixin", List.of("createoxidized")),
            Map.entry("OxidationRegistrateIdMixin", List.of("createoxidized", "create")),
            Map.entry("OxidationPropertiesMixin", List.of("createoxidized")),
            Map.entry("OxidationTexturesMixin", List.of("createoxidized")),
            Map.entry("AgedPartsStorageMixin", List.of("createoxidized", "create")),
            Map.entry("AgedPartsContraptionMixin", List.of("createoxidized", "create")),
            Map.entry("AgedPartsModelsMixin", List.of("createoxidized", "create")),
            Map.entry("VeilIrisClearMixin", List.of("veil", "iris")),
            Map.entry("IrisKeepPipelinesMixin", List.of("iris")),
            Map.entry("IrisCurrentDimensionMixin", List.of("iris")),
            Map.entry("PrewarmScreenMixin", List.of("iris")),
            Map.entry("ConnectAfterCompileMixin", List.of("iris")),
            Map.entry("LatePassengersMixin", List.of()),
            Map.entry("DuplicateEntityMixin", List.of()),   // vanilla only
            Map.entry("SectionRemoveMixin", List.of()),   // vanilla only
            Map.entry("ChunkMapEntitiesAccess", List.of()),
            Map.entry("TrackedEntityAccess", List.of()),
            Map.entry("VehicleCrossingMixin", List.of("immersive_portals_core")),
            Map.entry("PortalEyeMixin", List.of("immersive_portals_core", "create")),
            Map.entry("SeatDrawMixin", List.of("create")),
            Map.entry("RiderViewMixin", List.of("create")),
            Map.entry("RiderViewSodiumMixin", List.of("sodium", "create")),
            Map.entry("SeatTurnMixin", List.of("create")),
            Map.entry("PortalLookAroundMixin", List.of("immersive_portals_core")),
            Map.entry("MissingResourceMixin", List.of()),
            Map.entry("AnimalTrimCacheMixin", List.of("animal_armor_trims")),
            Map.entry("VeilShaderEventMixin", List.of("veil")),
            Map.entry("MekanismChunkTrackingMixin", List.of("mekanism", "immersive_portals_core")),
            Map.entry("OldPacksOptionsMixin", List.of()),   // vanilla only
            Map.entry("OldPacksEntryMixin", List.of()),
            Map.entry("LoadDefaultsMixin", List.of()),
            Map.entry("MacDropStackMixin", List.of()),
            Map.entry("MacDropStackScreenMixin", List.of()),
            Map.entry("TooltipOnTopMixin", List.of()),   // vanilla only
            Map.entry("RefusedCrossingMixin", List.of("immersive_portals_core")),
            Map.entry("MountCrossingMixin", List.of("immersive_portals_core")),
            Map.entry("PortalPipesTfmgMixin", List.of("immersive_portals_core", "tfmg", "create")),
            Map.entry("NtglProjectileSyncMixin", List.of("ntgl")),
            Map.entry("AeBlockTurnMixin", List.of("ae2")),
            Map.entry("StructureTemplateAccessor", List.of("create")),
            Map.entry("SchematicExportMixin", List.of("create")),
            Map.entry("StructurePlaceMixin", List.of("create")),
            Map.entry("SchematicQuillSaveMixin", List.of("create")),
            Map.entry("PipezPipeTurnMixin", List.of("pipez", "create")),
            Map.entry("MagnetCoilTurnMixin", List.of("simplemagnets", "create")),
            Map.entry("DrillPartTurnMixin", List.of("createoreexcavation")),
            Map.entry("OreVeinOverlayMixin", List.of("createoreexcavation", "journeymap")),
            Map.entry("RsDirectionTurnMixin", List.of("refinedstorage", "create")),
            Map.entry("TrashSlotVisibleMixin", List.of("trashslot")),
            Map.entry("TrashSlotToggleMixin", List.of("trashslot")),
            Map.entry("MekanismChemicalGlowMixin", List.of("mekanism", "iris")),
            Map.entry("MekanismModeHandMixin", List.of("mekanism")),
            Map.entry("NtglKeyQueueMixin", List.of("ntgl")),
            Map.entry("NtglAltHandMixin", List.of("ntgl")),
            Map.entry("NtglReloadWheelMixin", List.of("ntgl")),
            Map.entry("NtglAmmoSelectHandMixin", List.of("ntgl")),
            Map.entry("AnimSpeedGuardMixin", List.of("playeranimator")),
            Map.entry("BinderSlotMixin", List.of("easy_mob_farm")),
            Map.entry("BinderPagesMixin", List.of("easy_mob_farm")),
            Map.entry("BinderSlotAccessor", List.of("easy_mob_farm")),
            Map.entry("PortalViewSkipMixin", List.of("immersive_portals_core")),
            Map.entry("PortalStagnateMessageMixin", List.of("immersive_portals_core")),
            Map.entry("PortalVisibilityMixin", List.of("immersive_portals_core")),
            Map.entry("PortalVisibilityEntryMixin", List.of("immersive_portals_core")),
            Map.entry("PortalQueryMixin", List.of("immersive_portals_core")),
            Map.entry("JourneyMapResetMixin", List.of("journeymap")),
            Map.entry("JourneyMapThemeMixin", List.of("journeymap")),
            Map.entry("JourneyMapMiniMapMixin", List.of("journeymap")),
            Map.entry("JourneyMapCacheMixin", List.of("journeymap")),
            Map.entry("JourneyMapIconMixin", List.of("journeymap")),
            Map.entry("JourneyMapIconButtonMixin", List.of("journeymap")),
            Map.entry("JourneyMapSplashMixin", List.of("journeymap")),
            Map.entry("IpLevelUnloadMixin", List.of("immersive_portals_core")),
            Map.entry("ContraptionQueueMixin", List.of("create")),
            Map.entry("SteamEngineEffectsMixin", List.of("create")),
            Map.entry("BurnerEffectsMixin", List.of("create")),
            Map.entry("BoilerSoundMixin", List.of("create")),
            Map.entry("FlywheelBlockEntityVisualAccessor", List.of("flywheel")),
            Map.entry("FlywheelFrameVisualsMixin", List.of("flywheel")),
            Map.entry("PortalViewPlaneMixin", List.of("immersive_portals_core")),
            Map.entry("PlayerAnimationDataMixin", List.of("entity_texture_features")),
            Map.entry("ContraptionSpawnPositionMixin", List.of("create")),
            Map.entry("ContraptionMenuMixin", List.of("create")),
            Map.entry("ContraptionAgingMixin", List.of("create")),
            Map.entry("CarriageCopyMixin", List.of("create")),
            Map.entry("ContraptionAxisMixin", List.of("create")),
            Map.entry("ElevatorTargetMixin", List.of("create")),
            Map.entry("RiderSpawnPositionMixin", List.of("create")),
            Map.entry("CarriageSnapMixin", List.of("create")),
            Map.entry("SeatMapsMixin", List.of("create")),
            Map.entry("DecoContainerAxisMixin", List.of("createdeco")),
            Map.entry("CarriedStorageLookMixin", List.of("create")),
            Map.entry("CarriagePlaceMixin", List.of("create")),
            Map.entry("RiderPlaceMixin", List.of("create")),
            Map.entry("DismountPlaceMixin", List.of("create")),
            Map.entry("CarriedRidersMixin", List.of("create", "immersive_portals_core")),
            Map.entry("SeatsAtPortalsMixin", List.of("create", "immersive_portals_core")),
            Map.entry("PortalWallRidersMixin", List.of("create", "immersive_portals_core")),
            Map.entry("CarrySlotMixin", List.of("carryon")),
            Map.entry("ZeroMoveCollideMixin", List.of("immersive_portals_core")),
            Map.entry("FancyMenuScaleMixin", List.of("fancymenu")),
            Map.entry("ElephantPhysicsMixin", List.of("livingthings")),
            Map.entry("BackpackNameMixin", List.of("sophisticatedbackpacks")),
            Map.entry("MountedBackpackColourMixin", List.of("sophisticatedbackpackscreateintegration")),
            Map.entry("TrashSlotOversizeMixin", List.of("trashslot")),
            Map.entry("BackpackRmbDragMixin", List.of("mousetweaks", "sophisticatedbackpacks")),
            Map.entry("ArsTouchAimMixin", List.of("ars_nouveau")),
            Map.entry("ArsTouchHintMixin", List.of("ars_nouveau")),
            Map.entry("ArsCastOverMobMixin", List.of("ars_nouveau")),
            Map.entry("ContraptionMotionMixin", List.of("create")),
            Map.entry("MovePlayerGroundMixin", List.of("create")),
            Map.entry("ServerEntityGroundMixin", List.of("create")),
            Map.entry("CannonPrintStarterMixin", List.of("create")),
            Map.entry("CannonDeployerOwnerMixin", List.of("create")),
            Map.entry("CannonPartRestoreMixin", List.of("create")),
            Map.entry("SchematicPrinterAccessor", List.of("create")),
            Map.entry("SchematicPlacerMixin", List.of("create")),
            Map.entry("ArsTreeCutMixin", List.of("create", "ars_nouveau")),
            Map.entry("SettingsStacksSyncMixin", List.of("sophisticatedcore")),
            Map.entry("CopperLookHolderMixin", List.of("sophisticatedstorage", "haven_backports")),
            Map.entry("CopperLookChestMixin", List.of("sophisticatedstorage", "haven_backports")),
            Map.entry("CopperLookTabMixin", List.of("sophisticatedstorage", "haven_backports")),
            Map.entry("RepositoryCatalogMixin", List.of("ars_nouveau", "sophisticatedstorage")),
            Map.entry("RepositoryTileMixin", List.of("ars_nouveau", "sophisticatedstorage")),
            Map.entry("RepositoryStorageMixin", List.of("ars_nouveau", "sophisticatedstorage")),
            Map.entry("RailwaysSetupMixin", List.of("railways", "haven_backports")),
            Map.entry("RailsPhantomSpriteMixin", List.of("railways")),
            Map.entry("ColorwheelCompileMixin", List.of("colorwheel", "immersive_portals_core")),
            Map.entry("ColorwheelEngineMixin", List.of("colorwheel", "immersive_portals_core")),
            Map.entry("ColorwheelEnvironmentMixin", List.of("colorwheel", "immersive_portals_core")),
            Map.entry("ColorwheelCarriageMixin", List.of("colorwheel", "immersive_portals_core", "create")),
            Map.entry("ColorwheelCullMixin", List.of("colorwheel", "iris", "immersive_portals_core")),
            Map.entry("ColorwheelSpareMixin", List.of("colorwheel", "iris")),
            Map.entry("ColorwheelLinkerMixin", List.of("colorwheel", "iris")),
            Map.entry("ColorwheelFrameMixin", List.of("colorwheel", "iris", "immersive_portals_core")),
            Map.entry("ColorwheelFrameUniformsMixin", List.of("colorwheel", "iris", "immersive_portals_core")),
            Map.entry("ColorwheelPassUniformsMixin", List.of("colorwheel", "iris", "immersive_portals_core")),
            Map.entry("ColorwheelSourcesMixin", List.of("colorwheel")),
            Map.entry("ColorwheelProgramsMixin", List.of("colorwheel")),
            Map.entry("ColorwheelProgramMixin", List.of("colorwheel", "iris")),
            Map.entry("FlywheelTextureBufferMixin", List.of("flywheel")),
            Map.entry("OxidationScrapeToolMixin", List.of("createoxidized")),
            Map.entry("StylePacksMixin", List.of("structurize")),
            Map.entry("StyleHoverMixin", List.of("structurize", "blockui")),
            Map.entry("GuardEndermenTargetMixin", List.of("minecolonies")),
            Map.entry("GuardEndermenListMixin", List.of("minecolonies")),
            Map.entry("GuardEndermenWindowMixin", List.of("minecolonies")),
            Map.entry("GuardEndermenRowMixin", List.of("minecolonies")),
            Map.entry("QuarryStageEndMixin", List.of("minecolonies")),
            Map.entry("CitizenFoodMixin", List.of("minecolonies")),
            Map.entry("BuilderResourcesMixin", List.of("minecolonies")),
            Map.entry("BuilderStageMixin", List.of("minecolonies")),
            Map.entry("GateBuildWalkMixin", List.of("minecolonies")),
            Map.entry("GateBuildStandAccessor", List.of("minecolonies")),
            Map.entry("PathStepMixin", List.of("minecolonies")),
            Map.entry("CitizenNavMixin", List.of("minecolonies")),
            Map.entry("StuckStepAccessor", List.of("minecolonies")),
            Map.entry("ColonyEventRowMixin", List.of("minecolonies", "blockui")),
            Map.entry("FarSoundsMixin", List.of()),
            Map.entry("IronsEquippedMixin", List.of("irons_spellbooks", "curios")),
            Map.entry("DeployerItemDistanceMixin", List.of("create")));
    /** Mixins that apply on macOS only ({@link Os#macOS()}): on Windows and Linux the target classes stay unchanged. */
    private static final Set<String> MAC_ONLY = Set.of("MacDropStackMixin", "MacDropStackScreenMixin");

    @Override public void onLoad(String mixinPackage) {}

    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String name = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (MAC_ONLY.contains(name) && !Os.macOS()) {
            return false;
        }
        List<String> mods = MODS_OF.get(name);
        if (mods == null || !mods.stream().allMatch(mod -> LoadingModList.get().getModFileById(mod) != null)) {
            return false;
        }
        // TFMG 1.2 replaced Create's pipe model (Immersive Portals' own pipe mixin then fails and this one does its
        // work); TFMG Community Edition 1.3 dropped that mixin, Immersive Portals' applies again and this one must not.
        if (name.equals("PortalPipesTfmgMixin")) {
            return tfmgReplacesPipeModel();
        }
        return true;
    }

    private static boolean tfmgReplacesPipeModel() {
        try {
            var tfmg = LoadingModList.get().getModFileById("tfmg");
            return java.nio.file.Files.exists(tfmg.getFile().findResource("com/drmangotea/tfmg/mixin/PipeAttachmentModelMixin.class"));
        } catch (RuntimeException e) {
            return false;   // unknown TFMG layout: leave Immersive Portals' own mixin alone
        }
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override public List<String> getMixins() { return null; }

    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    /** Target classes (binary names) that at least one of our mixins was applied to. */
    private static final Set<String> APPLIED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** A mixin of ours was applied to this class (binary name, e.g. {@code a.b.Outer$1}); for the start-up reports. */
    public static boolean applied(String targetClass) { return APPLIED.contains(targetClass); }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        PortalDepth.patched(targetClassName);   // records any target; patched() asks for the two portal ones
        APPLIED.add(targetClassName.replace('/', '.'));
    }
}

package dev.frosthaven.havencompat;

import dev.frosthaven.havencompat.binder.BinderSortMessage;
import dev.frosthaven.havencompat.schematics.SchematicFixes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

/**
 * The fixes that run on both sides (a dedicated server builds this class, not {@link HavenCompat}):
 *  - {@code schematics}: Create schematics keep other mods' block settings and upgrades, charge for them, turn them
 *    and move their links with the print; AE2 cables print again ({@link SchematicFixes}).
 *  - {@code spells}: the server aims Ars Nouveau spell book clicks at the mob the client clicked ({@code TouchTargets}).
 *  - {@code binder}: the server applies a card binder sort ({@link BinderSortMessage}); it does nothing without a binder open.
 *  - {@code dyeing}: the Brass Dye Nozzle and Controlled Fan Dyeing Catalysts (bulk dyeing with the dye placed left,
 *    right, top, bottom or all around the item), with Create, Create Connected and Create Dragons Plus loaded.
 *  - {@code bleach}: the Bleach fluid and bulk bleaching (a fan through bleach takes dye off, or turns an item white), with Create loaded.
 *  - {@code repository}: the Repository Upgrade, a Sophisticated Storage upgrade that makes a storage an Ars Nouveau
 *    Repository for the Repository Catalog ({@code RepositoryUpgrade}), with both mods loaded.
 *  - {@code guards}: MineColonies guard mob lists get Enderman (Hostile) and Enderman (Unprovoked); calm endermen are
 *    attacked only with Unprovoked on ({@code GuardEndermen}), with MineColonies loaded.
 *  - {@code colonyfood}: a MineColonies Dining Hall that feeds no one says why and what to do in the citizen's chat; eating is
 *    unchanged ({@code CitizenFood}), with MineColonies loaded.
 *  - {@code builderres}: a MineColonies builder hut's Required Resources list survives a load and its step follows the
 *    builder's stage ({@code BuilderResources}), with MineColonies loaded.
 *  - {@code copperchest}: Haven Backports' Copper Chest as a look of Sophisticated Storage's chests: tier upgrades work on
 *    it and the chest keeps aging, waxing and scraping ({@code CopperLook}), with both mods loaded.
 */
@Mod(HavenCompat.ID)
public final class HavenCompatCommon {
    public HavenCompatCommon(IEventBus modBus) {
        SchematicFixes.register(modBus);
        if (ModList.get().isLoaded("torchmaster")) {
            dev.frosthaven.havencompat.megatorch.MegatorchAreas.register(modBus);
        }
        BinderSortMessage.register(modBus);
        if (ModList.get().isLoaded("ars_nouveau")) {
            dev.frosthaven.havencompat.spells.TouchTargetMessage.register(modBus);
        }
        if (ModList.get().isLoaded("create")) {
            dev.frosthaven.havencompat.bleach.Bleach.register(modBus);
            dev.frosthaven.havencompat.contraptions.ElevatorFloors.register();   /* a new watcher gets an elevator's floors ("No Floors") */
            if (ModList.get().isLoaded("immersive_portals_core"))   /* train riders put down at a portal are seated again (CarriedRiders) */
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class,
                        e -> dev.frosthaven.havencompat.portals.CarriedRiders.tick(e.getServer()));
            if (ModList.get().isLoaded("create_connected")) {
                dev.frosthaven.havencompat.bleach.BleachCatalyst.register(modBus);
            }
        }
        if (ModList.get().isLoaded("minecolonies"))   /* the [guard endermen] line: are the mixins in place */
            modBus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class, e -> dev.frosthaven.havencompat.guards.GuardEndermen.report(
                    net.neoforged.fml.loading.FMLEnvironment.dist.isClient()));
        if (ModList.get().isLoaded("minecolonies"))   /* a Dining Hall's dead ends say why in the citizen's chat */
            modBus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class,
                    e -> e.enqueueWork(() -> {
                        dev.frosthaven.havencompat.colonyfood.CitizenFood.register();
                        dev.frosthaven.havencompat.builderres.BuilderResources.report();   /* [builder resources]: list saved, step follows the stage */
                    }));
        if (ModList.get().isLoaded("waystones")) {
            dev.frosthaven.havencompat.waystones.CreateWaystones.register(modBus);
        }
        if (ModList.get().isLoaded("createoxidized"))   /* the extra copper blocks that got Create: Oxidation's properties (both sides) */
            modBus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class, e -> dev.frosthaven.havencompat.oxidation.MoreOxidation.report());
        if (ModList.get().isLoaded("sophisticatedstorage") && ModList.get().isLoaded("haven_backports")) {
            dev.frosthaven.havencompat.copperchest.CopperLook.register(modBus);
        }
        if (ModList.get().isLoaded("sophisticatedstorage") && ModList.get().isLoaded("ars_nouveau")) {
            dev.frosthaven.havencompat.repository.RepositoryUpgrade.register(modBus);
        }
        if (ModList.get().isLoaded("create") && ModList.get().isLoaded("create_connected") && ModList.get().isLoaded("create_dragons_plus")) {
            dev.frosthaven.havencompat.dyeing.Dyeing.register(modBus);
        }
    }
}

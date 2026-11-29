package dev.frosthaven.havencompat.contraptions;

import dev.frosthaven.havencompat.Log;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side. A container screen that is open when the player changes level closes, as it does in the vanilla game.
 * <p>
 * Vanilla changes level with a respawn, which builds a new player and drops every screen. Immersive Portals moves the
 * same player across (its seamless teleport, also for a rider of a Create train: "[IPTrainRider] moved ..."), so the
 * screen stayed: a chest on the train's carriage kept showing through the crossing (Shane, a copper Sophisticated
 * chest on the L&S Courier Line, 2026-11-29). The server already drops such a menu ({@link StorageMenus}, and the
 * game's own reach check), but that day's server log has no close line for 12 crossings, so the open screen was the
 * game's alone: closing it here covers every storage mod and every way the server lost the menu. Closing also tells
 * the server (the close packet), so a menu it still held ends too. The player's own inventory screen stays.
 * Logs "[screens at crossings]".
 */
public final class ScreensAtCrossings {
    private static final Log LOG = new Log("[screens at crossings] ");
    private static ResourceKey<Level> last;

    private ScreensAtCrossings() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            last = null;
            return;
        }
        ResourceKey<Level> now = player.level().dimension();
        if (last != null && now != last && mc.screen instanceof AbstractContainerScreen<?> screen && screen.getMenu() != player.inventoryMenu) {
            LOG.info("closed {} at a crossing from {} to {}", screen.getClass().getSimpleName(), last.location(), now.location());
            player.closeContainer();
        }
        last = now;
    }
}

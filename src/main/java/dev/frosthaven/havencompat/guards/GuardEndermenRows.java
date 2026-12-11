package dev.frosthaven.havencompat.guards;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The two enderman rows in MineColonies' mob list window ({@code EntityListModuleWindow}, client). Implemented by the
 * window mixin: {@link #havencompat$split()} is true for a guard list that shows the two rows.
 */
public interface GuardEndermenRows {
    String HOSTILE_KEY = "haven_compat.guard_endermen.hostile";
    String UNPROVOKED_KEY = "haven_compat.guard_endermen.unprovoked";

    boolean havencompat$split();

    /** At the window's start: a guard list that has the Enderman row gets the Unprovoked row too. */
    static boolean addRow(String listId, List<ResourceLocation> all) {
        if (!GuardEndermen.LIST_ID.equals(listId) || !all.contains(GuardEndermen.ENDERMAN)) return false;
        if (!all.contains(GuardEndermen.UNPROVOKED)) all.add(GuardEndermen.UNPROVOKED);
        return true;
    }

    /** The row's name: our two labels, else the entity's own. */
    static Component label(ResourceLocation row, Component own) {
        if (GuardEndermen.ENDERMAN.equals(row)) return Component.translatable(HOSTILE_KEY);
        if (GuardEndermen.UNPROVOKED.equals(row)) return Component.translatable(UNPROVOKED_KEY);
        return own;
    }

    /** MineColonies' layout: the name box is 100 x 12 at x 2, the switch starts at x 120. */
    int NAME_WIDTH = 100, NAME_HEIGHT = 12, WIDE = 116;

    /**
     * Our two rows: the name box reaches the switch, on one line, scaled down only if the text is still wider; any other
     * row (a reused pane) gets MineColonies' box back.
     */
    static void fit(com.ldtteam.blockui.controls.Text name, ResourceLocation row) {
        boolean ours = GuardEndermen.ENDERMAN.equals(row) || GuardEndermen.UNPROVOKED.equals(row);
        Component text = name.getText();
        if (ours) {
            int width = net.minecraft.client.Minecraft.getInstance().font.width(text);
            name.setSize(WIDE, NAME_HEIGHT);
            name.setTextWrap(false);
            name.setTextScale(width > WIDE ? (double) WIDE / width : 1.0);
        } else {
            name.setSize(NAME_WIDTH, NAME_HEIGHT);
            name.setTextWrap(com.ldtteam.blockui.controls.AbstractTextElement.DEFAULT_TEXT_WRAP);
            name.setTextScale(com.ldtteam.blockui.controls.AbstractTextElement.DEFAULT_TEXT_SCALE);
        }
        name.setText(text);   // lays the text out again for the new box
    }

    /**
     * After MineColonies filtered and sorted the rows (it matched our row by the name of the registry's default entity,
     * and sorted it as an inverted entry): each enderman row shows when the search matches its label or id (or is
     * empty), and Unprovoked stands right after Hostile.
     */
    static void arrange(List<ResourceLocation> shown, String filter) {
        String f = filter == null ? "" : filter.toLowerCase(Locale.US);
        boolean hostile = shown.contains(GuardEndermen.ENDERMAN) || matches(f, HOSTILE_KEY, GuardEndermen.ENDERMAN);
        boolean unprovoked = matches(f, UNPROVOKED_KEY, GuardEndermen.UNPROVOKED);
        shown.remove(GuardEndermen.UNPROVOKED);
        if (hostile && !shown.contains(GuardEndermen.ENDERMAN)) shown.add(GuardEndermen.ENDERMAN);
        if (!unprovoked) return;
        int at = shown.indexOf(GuardEndermen.ENDERMAN);
        shown.add(at < 0 ? shown.size() : at + 1, GuardEndermen.UNPROVOKED);
    }

    private static boolean matches(String f, String key, ResourceLocation id) {
        return f.isEmpty() || Component.translatable(key).getString().toLowerCase(Locale.US).contains(f)
                || id.toString().toLowerCase(Locale.US).contains(f);
    }
}

package dev.frosthaven.havencompat.colonyevents;

import com.ldtteam.blockui.Pane;
import com.ldtteam.blockui.PaneBuilders;
import com.ldtteam.blockui.controls.AbstractTextBuilder;
import com.ldtteam.blockui.controls.AbstractTextElement;
import com.ldtteam.blockui.controls.Text;
import com.minecolonies.api.colony.colonyEvents.descriptions.IColonyEventDescription;
import com.minecolonies.core.colony.eventhooks.citizenEvents.CitizenDiedEvent;
import dev.frosthaven.havencompat.Log;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * One row of the Town Hall's events list (MineColonies 1.1.1368, {@code WindowInfoPage$1.updateElement}): three one-line
 * texts (action 135, name 135, pos 110 wide) that MineColonies cut at the box edge. Each line that is too wide shrinks
 * (BlockUI's text scale) down to {@link EventText#MIN_SCALE}, below that it ends with "..."; the row's hover shows every
 * line uncut. A death reads "<name> died" / "Slain by Bamboo Creeper" (the cause alone read as if the name below it were
 * the killer). Rows are reused for other events, so every line gets its scale set on every update.
 */
public final class EventRows {
    private EventRows() {}

    static final Log LOG = new Log("[colony events] ");
    static final String DIED = "haven_compat.colony_events.died";
    static final String SENTENCE = "haven_compat.colony_events.death_sentence";
    static final String OTHER_CAUSE = "haven_compat.colony_events.death_other";

    public static void update(Pane row, IColonyEventDescription event) {
        try {
            Text action = row.findPaneOfTypeByID("action", Text.class);
            Text name = row.findPaneOfTypeByID("name", Text.class);
            Text pos = row.findPaneOfTypeByID("pos", Text.class);
            List<MutableComponent> hover = new ArrayList<>();
            if (event instanceof CitizenDiedEvent died) {
                String who = died.getCitizenName() == null ? "" : died.getCitizenName();
                String cause = died.getDeathCause() == null ? "" : died.getDeathCause();
                String tail = EventText.tail(cause);
                action.setText(Component.translatable(DIED, who));
                name.setText(Component.literal(EventText.shortCause(cause)));
                if (tail != null) hover.add(Component.translatable(SENTENCE, who, tail));
                else if (!who.isEmpty() && cause.startsWith(who)) hover.add(Component.literal(cause));   // the name was not replaced
                else hover.add(Component.translatable(OTHER_CAUSE, who, cause));
            } else {
                hover.add(action.getText().copy());
                if (!name.isTextEmpty()) hover.add(name.getText().copy());
            }
            hover.add(pos.getText().copy());
            Font font = Minecraft.getInstance().font;
            fit(action, font);
            fit(name, font);
            fit(pos, font);
            name.setHoverPane(null);   // MineColonies' own hover on a building's name: the row's hover shows it all
            AbstractTextBuilder.TooltipBuilder tip = PaneBuilders.tooltipBuilder();
            for (int i = 0; i < hover.size(); i++) {
                if (i > 0) tip.newLine();
                tip.append(hover.get(i));
            }
            tip.hoverPane(row).build();
            LOG.once("first", "Town Hall events: lines shrink to fit (at least {}x, then cut with ...), full text on hover; deaths read '<name> died'",
                EventText.MIN_SCALE);
        } catch (RuntimeException x) {
            LOG.error("update", "Town Hall event row left as MineColonies drew it", x);
        }
    }

    /** One line: its own text, scaled to its pane's width, cut with "..." only below the smallest scale. */
    static void fit(Text line, Font font) {
        MutableComponent text = line.getText();
        int lineWidth = line.getWidth() - (line.isTextShadow() ? 1 : 0);
        int width = font.width(text);
        line.setTextWrap(AbstractTextElement.DEFAULT_TEXT_WRAP);
        line.setTextScale(EventText.scale(width, lineWidth));
        if (EventText.needsCut(width, lineWidth)) {
            String cut = EventText.cut(text.getString(), EventText.widthAtMinScale(lineWidth), font::width);
            line.setText(Component.literal(cut).withStyle(text.getStyle()));
        } else {
            line.setText(text);   // lays the text out again at the new scale
        }
    }
}

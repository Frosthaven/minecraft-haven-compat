package dev.frosthaven.havencompat.settings;

import dev.frosthaven.havencompat.animations.PlayerAnimationData;
import dev.frosthaven.havencompat.portals.PortalView;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

/** Haven Performance Compat's config screen in the mod list: one row per setting whose mod is installed. */
public final class HavenSettingsScreen extends Screen {
    private static final int ROW = 24;
    private final Screen parent;

    public HavenSettingsScreen(Screen parent) {
        super(Component.translatable("haven_compat.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 125, y = height / 2 - 20;
        if (ModList.get().isLoaded("immersive_portals_core")) {
            DistanceSlider distance = new DistanceSlider(x, y + ROW, PortalView.DISTANCE);
            addRenderableWidget(row(PortalView.SETTING, PortalView.Level.values(), "portal_view", x, y,
                    chosen -> distance.visible = chosen == PortalView.Level.PERFORMANCE));
            distance.visible = PortalView.SETTING.get() == PortalView.Level.PERFORMANCE;
            addRenderableWidget(distance);
            y += 2 * ROW;
        }
        if (ModList.get().isLoaded("create")) {
            addRenderableWidget(new StepSlider(x, y, dev.frosthaven.havencompat.createdistance.CreateAnimationDistance.SETTING,
                    dev.frosthaven.havencompat.createdistance.CreateAnimationDistance.STEPS, "create_animation_distance"));
            y += ROW;
            addRenderableWidget(new StepSlider(x, y, dev.frosthaven.havencompat.createdistance.CreateEffectsNearby.SETTING,
                    dev.frosthaven.havencompat.createdistance.CreateEffectsNearby.STEPS, "create_effects_nearby"));
            y += ROW;
        }
        if (ModList.get().isLoaded("entity_texture_features")) {
            addRenderableWidget(row(PlayerAnimationData.SETTING, PlayerAnimationData.Level.values(), "player_animation_data", x, y, chosen -> {}));
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x, height - 40, 250, 20).build());
    }

    /** A cycle button for a setting; lang keys haven_compat.settings.<key>, .<key>.<value> and .<key>.<value>.tip. */
    private static <E extends Enum<E>> CycleButton<E> row(SavedChoice<E> setting, E[] values, String key, int x, int y,
                                                         java.util.function.Consumer<E> after) {
        String base = "haven_compat.settings." + key;
        return CycleButton.<E>builder(v -> Component.translatable(base + "." + v.name().toLowerCase(Locale.ROOT)))
                .withValues(values)
                .withInitialValue(setting.get())
                .withTooltip(v -> Tooltip.create(Component.translatable(base + "." + v.name().toLowerCase(Locale.ROOT) + ".tip")))
                .create(x, y, 250, 20, Component.translatable(base), (button, chosen) -> {
                    setting.choose(chosen);
                    after.accept(chosen);
                });
    }

    /** The Performance mode distance, saved when the slider is let go. */
    private static final class DistanceSlider extends net.minecraft.client.gui.components.AbstractSliderButton {
        private final SavedNumber setting;

        DistanceSlider(int x, int y, SavedNumber setting) {
            super(x, y, 250, 20, Component.empty(), (double) (setting.get() - setting.min) / (setting.max - setting.min));
            this.setting = setting;
            setTooltip(Tooltip.create(Component.translatable("haven_compat.settings.portal_distance.tip")));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("haven_compat.settings.portal_distance", setting.get()));
        }

        @Override
        protected void applyValue() {
            setting.set(setting.min + (int) Math.round(value * (setting.max - setting.min)));
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            setting.save();
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            boolean used = super.keyPressed(key, scan, modifiers);
            if (used) setting.save();
            return used;
        }
    }

    /**
     * A slider over fixed steps (the last one may be "Unlimited": lang key haven_compat.settings.<key>.unlimited), saved
     * when let go; lang keys haven_compat.settings.<key> (with the value) and .<key>.tip.
     */
    private static final class StepSlider extends net.minecraft.client.gui.components.AbstractSliderButton {
        private final SavedNumber setting;
        private final int[] steps;
        private final String base;

        StepSlider(int x, int y, SavedNumber setting, int[] steps, String key) {
            super(x, y, 250, 20, Component.empty(), (double) index(steps, setting.get()) / (steps.length - 1));
            this.setting = setting;
            this.steps = steps;
            this.base = "haven_compat.settings." + key;
            setTooltip(Tooltip.create(Component.translatable(base + ".tip")));
            updateMessage();
        }

        /** the step nearest to v */
        private static int index(int[] steps, int v) {
            int best = 0;
            for (int i = 1; i < steps.length; i++) if (Math.abs(steps[i] - v) < Math.abs(steps[best] - v)) best = i;
            return best;
        }

        @Override
        protected void updateMessage() {
            int v = setting.get();
            Component shown = v >= setting.max ? Component.translatable(base + ".unlimited")
                    : Component.translatable(base + ".blocks", v);
            setMessage(Component.translatable(base, shown));
        }

        @Override
        protected void applyValue() {
            setting.set(steps[(int) Math.round(value * (steps.length - 1))]);
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            super.onRelease(mouseX, mouseY);
            setting.save();
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            boolean used = super.keyPressed(key, scan, modifiers);
            if (used) setting.save();
            return used;
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        g.drawCenteredString(font, Component.translatable("haven_compat.settings.experimental"), width / 2, height / 2 - 38, 0xFFFF55);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}

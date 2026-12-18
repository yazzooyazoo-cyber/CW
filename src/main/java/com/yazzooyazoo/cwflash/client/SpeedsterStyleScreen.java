package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.network.ModNetwork;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.widget.ForgeSlider;

import java.util.Random;
import java.util.function.DoubleConsumer;

/** Lets a speedster change how their lightning and phasing look. Done saves, Escape does not. */
public class SpeedsterStyleScreen extends Screen {
    private static final int WIDTH = 310;
    private static final int COLUMN_WIDTH = 152;
    private static final int ROW_HEIGHT = 20;
    private static final int WIDGET_HEIGHT = 18;

    private static final int PREVIEW_TOP = 20;
    private static final int PREVIEW_HEIGHT = 30;
    private static final int PRESETS_TOP = 53;
    private static final int SLIDERS_TOP = 74;

    private final SpeedsterStyle style;
    private int left;

    public SpeedsterStyleScreen(SpeedsterStyle current) {
        super(Component.translatable("screen.cwflash.style"));
        this.style = current.copy();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        int right = left + WIDTH - COLUMN_WIDTH;

        SpeedsterStyle.Preset[] presets = SpeedsterStyle.Preset.values();
        int presetWidth = WIDTH / presets.length;
        for (int i = 0; i < presets.length; i++) {
            SpeedsterStyle.Preset preset = presets[i];
            addRenderableWidget(Button.builder(Component.translatable("preset.cwflash." + preset.id), button -> {
                style.apply(preset);
                rebuildWidgets();
            }).bounds(left + i * presetWidth, PRESETS_TOP, presetWidth - 2, WIDGET_HEIGHT).build());
        }

        addColorSlider(left, 0, "red", 16, false);
        addColorSlider(left, 1, "green", 8, false);
        addColorSlider(left, 2, "blue", 0, false);
        addColorSlider(left, 3, "core_red", 16, true);
        addColorSlider(left, 4, "core_green", 8, true);
        addColorSlider(left, 5, "core_blue", 0, true);

        addSlider(right, 0, "bolts", 1, SpeedsterStyle.MAX_BOLTS, style.getBolts(), 1, value -> style.setBolts((int) value));
        addSlider(right, 1, "length", SpeedsterStyle.MIN_TRAIL, SpeedsterStyle.MAX_TRAIL, style.getTrailTicks(), 1,
                value -> style.setTrailTicks((int) value));
        addSlider(right, 2, "thickness", SpeedsterStyle.MIN_THICKNESS, SpeedsterStyle.MAX_THICKNESS, style.getThickness(), 0.05,
                style::setThickness);
        addSlider(right, 3, "jaggedness", 0, 1, style.getJaggedness(), 0.05, style::setJaggedness);
        addSlider(right, 4, "vibration", 0, 1, style.getVibration(), 0.05, style::setVibration);
        addSlider(right, 5, "afterimages", 0, SpeedsterStyle.MAX_AFTERIMAGES, style.getAfterimages(), 1,
                value -> style.setAfterimages((int) value));

        addRenderableWidget(Button.builder(sparksLabel(), button -> {
            style.setSparks(!style.hasSparks());
            button.setMessage(sparksLabel());
        }).bounds(right, SLIDERS_TOP + 6 * ROW_HEIGHT, COLUMN_WIDTH, WIDGET_HEIGHT).build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
            ModNetwork.sendStyle(style);
            onClose();
        }).bounds(left, SLIDERS_TOP + 6 * ROW_HEIGHT, COLUMN_WIDTH, WIDGET_HEIGHT).build());
    }

    private Component sparksLabel() {
        return Component.translatable(style.hasSparks() ? "screen.cwflash.sparks.on" : "screen.cwflash.sparks.off");
    }

    /** Adds a slider for one part of a 0xRRGGBB colour. */
    private void addColorSlider(int x, int row, String name, int shift, boolean core) {
        int color = core ? style.getCoreColor() : style.getColor();
        addSlider(x, row, name, 0, 255, color >> shift & 255, 1, value -> {
            int current = core ? style.getCoreColor() : style.getColor();
            int changed = current & ~(255 << shift) | (int) value << shift;
            if (core) {
                style.setCoreColor(changed);
            } else {
                style.setColor(changed);
            }
        });
    }

    private void addSlider(int x, int row, String name, double min, double max, double current, double step, DoubleConsumer onChange) {
        addRenderableWidget(new ForgeSlider(x, SLIDERS_TOP + row * ROW_HEIGHT, COLUMN_WIDTH, WIDGET_HEIGHT,
                Component.translatable("screen.cwflash." + name), Component.empty(), min, max, current, step, 0, true) {
            @Override
            protected void updateMessage() {
                super.updateMessage();
                // Called for both mouse and keyboard changes, unlike applyValue. Whole numbers are rounded so that 2.9999 does not turn into 2.
                onChange.accept(step == 1 ? Math.round(getValue()) : getValue());
            }
        });
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 7, 0xFFFFFF);
        drawPreview(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawPreview(GuiGraphics graphics) {
        graphics.fill(left, PREVIEW_TOP, left + WIDTH, PREVIEW_TOP + PREVIEW_HEIGHT, 0xFF101014);
        long shape = System.currentTimeMillis() / 100;
        int length = WIDTH * style.getTrailTicks() / SpeedsterStyle.MAX_TRAIL;
        int glow = (int) Math.round(2 * style.getThickness());

        for (int bolt = 0; bolt < style.getBolts(); bolt++) {
            Random random = new Random(shape * 31 + bolt);
            double center = PREVIEW_TOP + PREVIEW_HEIGHT * (bolt + 0.5) / style.getBolts();
            double from = center;
            for (int x = 0; x < length; x += 10) {
                double to = center + (random.nextDouble() - 0.5) * 16 * style.getJaggedness();
                for (int step = 0; step < Math.min(10, length - x); step++) {
                    int y = (int) Math.round(from + (to - from) * step / 10);
                    y = Math.max(PREVIEW_TOP + glow, Math.min(PREVIEW_TOP + PREVIEW_HEIGHT - glow - 1, y));
                    graphics.fill(left + x + step, y - glow, left + x + step + 1, y + glow + 1, 0x70000000 | style.getColor());
                    graphics.fill(left + x + step, y, left + x + step + 1, y + 1, 0xFF000000 | style.getCoreColor());
                }
                from = to;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

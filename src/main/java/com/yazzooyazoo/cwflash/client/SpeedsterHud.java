package com.yazzooyazoo.cwflash.client;

import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Shows level, gear, Speed Force energy (thick bar), XP and lightning charge (thin bars) in the top left corner. */
public class SpeedsterHud implements IGuiOverlay {
    private static final int LEFT = 8;
    private static final int TOP = 8;
    private static final int BAR_WIDTH = 100;

    private static final int BACKGROUND = 0xA0000000;
    private static final int ENERGY_ON = 0xFFFFC72C;
    private static final int ENERGY_OFF = 0xFFB5482E;
    private static final int XP = 0xFF6FD3FF;
    private static final int TEXT = 0xFFFFFFFF;

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.player.isSpectator()) {
            return;
        }
        PlayerPower.find(minecraft.player, SpeedsterPower.class)
                .ifPresent(speedster -> {
                    if (speedster.getStats().isPhasing()) {
                        drawPhaseEdges(graphics, screenWidth, screenHeight, speedster.getStyle().getColor());
                    }
                    draw(minecraft, graphics, speedster.getStats(), speedster.getStyle().getColor());
                });
    }

    /** A glow at the top and bottom of the screen in the player's lightning colour. */
    private static void drawPhaseEdges(GuiGraphics graphics, int width, int height, int color) {
        int edge = height / 5;
        graphics.fillGradient(0, 0, width, edge, 0x60000000 | color, color);
        graphics.fillGradient(0, height - edge, width, height, color, 0x60000000 | color);
    }

    private static void draw(Minecraft minecraft, GuiGraphics graphics, SpeedsterStats stats, int lightningColor) {
        Component text = Component.translatable("hud.cwflash.speedster",
                stats.getLevel(), stats.getGear(), stats.getMaxGear());
        graphics.drawString(minecraft.font, text, LEFT, TOP, TEXT);

        int energyTop = TOP + minecraft.font.lineHeight + 2;
        drawBar(graphics, energyTop, 6, stats.getEnergy() / stats.getMaxEnergy(),
                stats.isActive() ? ENERGY_ON : ENERGY_OFF);

        double xpProgress = stats.getLevel() >= SpeedsterStats.MAX_LEVEL
                ? 1
                : stats.getXp() / SpeedsterStats.xpToNextLevel(stats.getLevel());
        drawBar(graphics, energyTop + 8, 2, xpProgress, XP);

        int below = energyTop + 12;
        if (stats.getLevel() >= SpeedsterStats.LIGHTNING_LEVEL) {
            drawBar(graphics, below, 2, stats.getCharge(), 0xFF000000 | lightningColor);
            below += 4;
        }
        if (stats.isPhasing() || stats.isBlurring()) {
            graphics.drawString(minecraft.font, Component.translatable(
                    stats.isPhasing() ? "hud.cwflash.phasing" : "hud.cwflash.blurring"), LEFT, below + 2, TEXT);
        }
    }

    private static void drawBar(GuiGraphics graphics, int top, int height, double progress, int color) {
        int filled = (int) Math.round(BAR_WIDTH * Math.min(1, progress));
        graphics.fill(LEFT, top, LEFT + BAR_WIDTH, top + height, BACKGROUND);
        graphics.fill(LEFT, top, LEFT + filled, top + height, color);
    }
}

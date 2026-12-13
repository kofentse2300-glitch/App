package dev.relics.arcane.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.relics.arcane.item.RelicItem;
import dev.relics.arcane.net.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** The four rebindable ability keys, their charge state and the on-screen move list. */
public final class Keys {
    public static final KeyMapping[] MOVES = {
            key(1, GLFW.GLFW_KEY_R), key(2, GLFW.GLFW_KEY_G), key(3, GLFW.GLFW_KEY_V), key(4, GLFW.GLFW_KEY_B)};
    private static int held = -1;
    private static int ticks;

    private static KeyMapping key(int n, int code) {
        return new KeyMapping("key.arcanerelics.move" + n, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.arcanerelics");
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        boolean relic = mc.player != null && mc.player.getMainHandItem().getItem() instanceof RelicItem;
        if (held >= 0) {
            ticks++;
            if (!relic || !MOVES[held].isDown()) {
                if (mc.player != null) Net.CHANNEL.sendToServer(new Net.Key(held, false));
                held = -1;
            }
        } else if (relic && mc.screen == null) {
            for (int i = 0; i < MOVES.length; i++)
                if (MOVES[i].isDown()) {
                    held = i;
                    ticks = 0;
                    Net.CHANNEL.sendToServer(new Net.Key(i, true));
                    break;
                }
        }
    }

    /** Ticks the current relic has been charging, by key or by right-click; 0 when idle. */
    public static float charging(float partial) {
        var p = Minecraft.getInstance().player;
        if (p == null) return 0;
        if (held >= 0) return ticks + partial;
        return p.isUsingItem() && p.getUseItem().getItem() instanceof RelicItem ? p.getTicksUsingItem() + partial : 0;
    }

    public static void hud(GuiGraphics g, int width, int height) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof RelicItem)) return;
        float c = Math.min(1, charging(0) / 30f);
        for (int i = 0; i < 4; i++) {
            Component line = Component.literal("[").append(MOVES[i].getTranslatedKeyMessage()).append("] ")
                    .append(Component.translatable(stack.getDescriptionId() + ".move" + i));
            int y = height - 90 + i * 11;
            g.drawString(mc.font, line, width - mc.font.width(line) - 6, y, held == i ? 0xFFE070 : 0xFFFFFF);
        }
        if (c > 0) {
            g.fill(width / 2 - 31, height / 2 + 12, width / 2 + 31, height / 2 + 16, 0x80000000);
            g.fill(width / 2 - 30, height / 2 + 13, width / 2 - 30 + (int) (60 * c), height / 2 + 15, c >= 1 ? 0xFFFFD040 : 0xFFB050FF);
        }
    }
}

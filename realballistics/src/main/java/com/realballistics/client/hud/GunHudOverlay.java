package com.realballistics.client.hud;

import com.realballistics.client.FirstPersonAnimator;
import com.realballistics.client.shader.RBShaderLoader;
import com.realballistics.item.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class GunHudOverlay implements IGuiOverlay {
    public static final GunHudOverlay INSTANCE = new GunHudOverlay();

    private static int hitMarkerTicks = 0;
    private static String lastHitZone = "";

    private GunHudOverlay() {}

    public static void triggerHitMarker(String zoneLabel) {
        hitMarkerTicks = 12;
        lastHitZone = zoneLabel;
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof GunItem gun)) return;

        int cx = screenWidth / 2;
        int cy = screenHeight / 2;

        // Tactical dynamic reticle (tightens on ADS!)
        float ads = FirstPersonAnimator.getAdsBlend();
        int gap = Math.round(6.0f * (1.0f - ads * 0.72f)) + 2;
        int len = ads > 0.6f ? 3 : 5;
        int retColor = ads > 0.7f ? 0xDDFF3A30 : 0xDDF0F4F8;

        g.fill(cx - gap - len, cy, cx - gap, cy + 1, retColor);
        g.fill(cx + gap + 1, cy, cx + gap + 1 + len, cy + 1, retColor);
        g.fill(cx, cy - gap - len, cx + 1, cy - gap, retColor);
        g.fill(cx, cy + gap + 1, cx + 1, cy + gap + 1 + len, retColor);
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFF3A30);

        // Hit-zone marker + label (HEAD / CHEST / LEG / ARM)
        if (hitMarkerTicks > 0) {
            hitMarkerTicks--;
            boolean head = "HEAD".equals(lastHitZone);
            int hc = head ? 0xFFFF3B30 : 0xFFFFD60A;
            g.fill(cx - 6, cy - 6, cx - 3, cy - 5, hc);
            g.fill(cx + 4, cy - 6, cx + 7, cy - 5, hc);
            g.fill(cx - 6, cy + 6, cx - 3, cy + 7, hc);
            g.fill(cx + 4, cy + 6, cx + 7, cy + 7, hc);
            g.drawCenteredString(mc.font, lastHitZone, cx, cy + 16, head ? 0xFF453A : 0xFFD60A);
        }

        // Bottom-right sleek ammo counter + reload bar
        int ammo = gun.getAmmo(stack);
        int max = gun.getGunType().magSize;
        int reserve = gun.countReserveAmmo(player);
        String mode = gun.getGunType().supportsAuto
                ? (gun.isAutoMode(stack) ? "AUTO" : "SEMI")
                : "SEMI";

        int boxX = screenWidth - 118;
        int boxY = screenHeight - 48;
        g.fill(boxX, boxY, screenWidth - 12, screenHeight - 12, 0x8811151B);
        g.fill(boxX, boxY, boxX + 2, screenHeight - 12, ammo <= Math.max(2, max / 4) ? 0xFFFF453A : 0xFFF5B942);

        String ammoText = ammo + " / " + (reserve >= 999 ? "INF" : reserve);
        g.drawString(mc.font, ammoText, boxX + 10, boxY + 8, ammo == 0 ? 0xFFFF453A : 0xFFF5F7FA);
        g.drawString(mc.font, mode + "  [R] RELOAD", boxX + 10, boxY + 21, 0xFF9AA7B4);

        if (FirstPersonAnimator.isReloading()) {
            float prog = FirstPersonAnimator.getReloadProgress();
            int barW = 92;
            g.fill(cx - barW / 2, cy + 28, cx + barW / 2, cy + 32, 0x9911151B);
            g.fill(cx - barW / 2, cy + 28, cx - barW / 2 + Math.round(barW * prog), cy + 32, 0xFFF5B942);
            g.drawCenteredString(mc.font, "RELOADING", cx, cy + 36, 0xFFF5B942);
        }

        // Compact top-left shader preset tag (subtle)
        String shaderTag = "Shader: " + RBShaderLoader.getActiveProfile().id.toUpperCase() + " [O]";
        g.drawString(mc.font, shaderTag, 8, 8, 0xBBDFE6EE);
    }
}

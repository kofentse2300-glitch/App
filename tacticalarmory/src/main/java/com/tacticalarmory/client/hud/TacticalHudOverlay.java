package com.tacticalarmory.client.hud;

import com.tacticalarmory.client.ClientEvents;
import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.injury.HitZone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class TacticalHudOverlay implements IGuiOverlay {
    public static int hitmarkerTicks = 0;
    public static int lastHitZoneOrdinal = -1;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;

        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof GunItem gun)) return;

        int cx = width / 2;
        int cy = height / 2;

        // Sniper telescopic scope overlay when ADS
        if (gun.spec.usesScopeOverlay() && ClientEvents.ANIM.adsProgress > 0.72F) {
            int r = Math.min(width, height) / 3;
            g.fill(0, 0, width, cy - r, 0xE8000000);
            g.fill(0, cy + r, width, height, 0xE8000000);
            g.fill(0, cy - r, cx - r, cy + r, 0xE8000000);
            g.fill(cx + r, cy - r, width, cy + r, 0xE8000000);
            g.fill(cx - r, cy, cx + r, cy + 1, 0xCC000000);
            g.fill(cx, cy - r, cx + 1, cy + r, 0xCC000000);
            g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFF3333);
        } else {
            // Dynamic tactical crosshair expanding with recoil/hipfire, tightening on ADS
            float gap = (1.0F - ClientEvents.ANIM.adsProgress * 0.65F) * (6.0F + ClientEvents.ANIM.recoilPitchDeg * 1.4F);
            int gi = Math.max(2, Math.round(gap));
            int len = 5;
            int col = 0xE8F5F7FA;
            g.fill(cx - gi - len, cy, cx - gi, cy + 1, col);
            g.fill(cx + gi, cy, cx + gi + len, cy + 1, col);
            g.fill(cx, cy - gi - len, cx + 1, cy - gi, col);
            g.fill(cx, cy + gi, cx + 1, cy + gi + len, col);
            g.fill(cx, cy, cx + 1, cy + 1, 0xFFFFC145);
        }

        // Crisp hitmarker (crimson for headshot/chest bleed-out, amber for limb cripple)
        if (hitmarkerTicks > 0) {
            boolean critical = (lastHitZoneOrdinal == HitZone.HEAD.ordinal() || lastHitZoneOrdinal == HitZone.CHEST.ordinal());
            int hcol = critical ? 0xFFFF3B30 : 0xFFFFC145;
            for (int i = 3; i <= 8; i++) {
                g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, hcol);
                g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, hcol);
                g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, hcol);
                g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, hcol);
            }
        }

        // Minimal ammo & reload status bottom-right
        int ammo = gun.getAmmo(held);
        int reserve = GunItem.countReserveAmmo(player, gun.spec);
        long now = player.level().getGameTime();
        boolean reloading = gun.isReloading(held, now);

        String ammoText = ammo + " / " + (player.getAbilities().instabuild ? "INF" : reserve);
        int tx = width - 92;
        int ty = height - 38;
        g.fill(tx - 8, ty - 6, width - 12, height - 12, 0x88101418);
        g.drawString(mc.font, gun.spec.id.replace('_', ' ').toUpperCase(), tx, ty - 2, 0xFFFFC145, false);
        g.drawString(mc.font, ammoText, tx, ty + 10, ammo == 0 ? 0xFFFF5555 : 0xFFFFFFFF, false);

        if (reloading) {
            float prog = gun.getReloadProgress(held, now, partialTick);
            int barW = 76;
            g.fill(cx - barW / 2, cy + 20, cx + barW / 2, cy + 24, 0x99111111);
            g.fill(cx - barW / 2, cy + 20, cx - barW / 2 + Math.round(barW * prog), cy + 24, 0xFFFFC145);
        }
    }
}

package com.tacticalarmory.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.client.ClientEvents;
import com.tacticalarmory.gun.GunItem;
import com.tacticalarmory.gun.GunSpec;
import com.tacticalarmory.injury.HitZone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class TacticalHudOverlay implements IGuiOverlay {
    private static final ResourceLocation SNIPER_SCOPE_TEX =
            new ResourceLocation(TacticalArmoryMod.MOD_ID, "textures/gui/sniper_scope.png");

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
        float ads = ClientEvents.ANIM.adsProgress;

        if (gun.spec.usesScopeOverlay() && ads > 0.65F) {
            // Crisp circular multi-coated telescopic sniper scope with black letterbox wings
            int size = Math.max(height, Math.round(Math.min(width, height) * 1.04F));
            int sx = cx - size / 2;
            int sy = cy - size / 2;
            // Solid outer black filling wide landscape screens (e.g. mobile Zalith Launcher)
            if (sx > 0) g.fill(0, 0, sx + 1, height, 0xFF000000);
            if (sx + size < width) g.fill(sx + size - 1, 0, width, height, 0xFF000000);
            if (sy > 0) g.fill(0, 0, width, sy + 1, 0xFF000000);
            if (sy + size < height) g.fill(0, sy + size - 1, width, height, 0xFF000000);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.blit(SNIPER_SCOPE_TEX, sx, sy, size, size, 0.0F, 0.0F, 512, 512, 512, 512);
            RenderSystem.disableBlend();
        } else if (gun.spec == GunSpec.M4A1 && ads > 0.72F) {
            // Crisp illuminated holographic red dot reticle right inside the M4A1 sight window
            g.fill(cx - 5, cy, cx - 2, cy + 1, 0xAAFF3B30);
            g.fill(cx + 3, cy, cx + 6, cy + 1, 0xAAFF3B30);
            g.fill(cx, cy - 5, cx + 1, cy - 2, 0xAAFF3B30);
            g.fill(cx, cy + 3, cx + 1, cy + 6, 0xAAFF3B30);
            g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0x55FF2218);
            g.fill(cx, cy, cx + 1, cy + 1, 0xFFFFF0EE);
        } else if (ads < 0.75F) {
            // Dynamic tactical crosshair expanding with recoil/hipfire, fading cleanly as player aims down sights
            int alpha = Math.round((1.0F - ads / 0.75F) * 230.0F);
            int col = (alpha << 24) | 0x00F5F7FA;
            int dotCol = (alpha << 24) | 0x00FFC145;
            float gap = (1.0F - ads * 0.65F) * (6.0F + ClientEvents.ANIM.recoilPitchDeg * 1.4F);
            int gi = Math.max(2, Math.round(gap));
            int len = 5;
            g.fill(cx - gi - len, cy, cx - gi, cy + 1, col);
            g.fill(cx + gi, cy, cx + gi + len, cy + 1, col);
            g.fill(cx, cy - gi - len, cx + 1, cy - gi, col);
            g.fill(cx, cy + gi, cx + 1, cy + gi + len, col);
            g.fill(cx, cy, cx + 1, cy + 1, dotCol);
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

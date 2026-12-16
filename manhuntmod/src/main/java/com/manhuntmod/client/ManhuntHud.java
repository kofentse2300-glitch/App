package com.manhuntmod.client;

import com.manhuntmod.item.HunterCompassItem;
import com.manhuntmod.item.MachineGunItem;
import com.manhuntmod.item.RiotShieldItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ManhuntHud {
    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.options.hideGui) return;

        if (ClientManhuntState.stateOrdinal != 0) {
            long sec = ClientManhuntState.elapsedTicks / 20;
            String time = String.format("%02d:%02d", sec / 60, sec % 60);
            String st = ClientManhuntState.stateOrdinal == 1 ? "MANHUNT ACTIVE" : "MANHUNT PAUSED";
            int accent = ClientManhuntState.stateOrdinal == 1 ? 0xFFEF4444 : 0xFFF59E0B;

            g.fill(8, 8, 168, 52, 0xA80F172A);
            g.fill(8, 8, 11, 52, accent);
            g.drawString(mc.font, st, 16, 13, accent, true);
            g.drawString(mc.font, "Wave " + ClientManhuntState.wave + "  |  " + time, 16, 25, 0xFFF8FAFC, false);
            g.drawString(mc.font, "Hunters: " + ClientManhuntState.hunterCount, 16, 37, 0xFFFCA5A5, false);
        }

        boolean holdingCompass = p.getMainHandItem().getItem() instanceof HunterCompassItem
                || p.getOffhandItem().getItem() instanceof HunterCompassItem;
        if (holdingCompass) {
            String msg = ClientManhuntState.hasNearest
                    ? String.format("Hunter: %s (%.0fm)", ClientManhuntState.nearestRole, ClientManhuntState.nearestDist)
                    : "Compass: Scanning for hunters...";
            int col = ClientManhuntState.hasNearest ? 0xFFF87171 : 0xFF94A3B8;
            g.fill(w / 2 - 110, 8, w / 2 + 110, 24, 0x990F172A);
            g.drawCenteredString(mc.font, msg, w / 2, 12, col);
        }

        ItemStack main = p.getMainHandItem();
        ItemStack off = p.getOffhandItem();
        ItemStack gun = main.getItem() instanceof MachineGunItem ? main : (off.getItem() instanceof MachineGunItem ? off : ItemStack.EMPTY);
        ItemStack shield = off.getItem() instanceof RiotShieldItem ? off : (main.getItem() instanceof RiotShieldItem ? main : ItemStack.EMPTY);

        int y = h - 42;
        if (!gun.isEmpty()) {
            int ammo = MachineGunItem.getAmmo(gun);
            int rel = MachineGunItem.getReloadTicks(gun);
            int mags = MachineGunItem.countMagazines(p);
            g.fill(w - 170, y, w - 8, y + 32, 0xAA0F172A);
            if (rel > 0) {
                int pct = Math.round(100F * (MachineGunItem.RELOAD_DURATION - rel) / MachineGunItem.RELOAD_DURATION);
                g.drawString(mc.font, "RELOADING... " + pct + "%", w - 162, y + 6, 0xFF38BDF8, true);
                g.fill(w - 162, y + 20, w - 16, y + 25, 0xFF1E293B);
                g.fill(w - 162, y + 20, w - 162 + Math.round(146F * pct / 100F), y + 25, 0xFF38BDF8);
            } else {
                g.drawString(mc.font, "VALKYRIE-M16  " + ammo + "/300", w - 162, y + 6, ammo > 40 ? 0xFFFBBF24 : 0xFFEF4444, true);
                g.drawString(mc.font, "Mags: " + mags + "  [R] Reload", w - 162, y + 18, 0xFFCBD5E1, false);
            }
            y -= 38;
        }

        if (!shield.isEmpty()) {
            boolean over = RiotShieldItem.isOverloaded(shield);
            boolean active = RiotShieldItem.isGuardActive(shield) || (p.isUsingItem() && p.getUseItem() == shield);
            float hp = RiotShieldItem.getShieldHp(shield);
            int hearts = Math.round(hp / 2.0F);
            g.fill(w - 170, y, w - 8, y + 34, 0xAA0F172A);
            if (over) {
                float sec = RiotShieldItem.getOverloadTicks(shield) / 20.0F;
                g.drawString(mc.font, String.format("SHIELD DOWN (%.1fs)", sec), w - 162, y + 6, 0xFFEF4444, true);
                g.fill(w - 162, y + 20, w - 16, y + 25, 0xFF1E293B);
                int fillW = Math.round(146F * (1.0F - RiotShieldItem.getOverloadTicks(shield) / (float) RiotShieldItem.OVERLOAD_TICKS));
                g.fill(w - 162, y + 20, w - 162 + fillW, y + 25, 0xFFEF4444);
            } else {
                String guardTxt = active ? "GUARD ON" : "GUARD OFF";
                int col = active ? 0xFF22D3EE : 0xFF94A3B8;
                g.drawString(mc.font, "SHIELD " + hearts + "/25H [" + guardTxt + "]", w - 162, y + 5, col, true);
                g.fill(w - 162, y + 16, w - 16, y + 20, 0xFF1E293B);
                g.fill(w - 162, y + 16, w - 162 + Math.round(146F * (hp / RiotShieldItem.MAX_SHIELD_HP)), y + 20, col);
                g.drawString(mc.font, "[G] Guard  [Z] Knockback", w - 162, y + 23, 0xFFCBD5E1, false);
            }
        }
    }
}

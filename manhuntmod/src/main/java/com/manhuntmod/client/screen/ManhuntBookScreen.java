package com.manhuntmod.client.screen;

import com.manhuntmod.ModItems;
import com.manhuntmod.network.ManhuntActionPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ManhuntBookScreen extends Screen {
    private int tab = 0; // 0=Overview, 1=Recipes, 2=Controls & Physics
    private int recipePage = 0;

    public ManhuntBookScreen() {
        super(Component.literal("Manhunt Tactical Manual"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new ManhuntBookScreen());
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        addRenderableWidget(Button.builder(Component.literal("Overview"), b -> tab = 0)
                .bounds(cx - 145, cy - 92, 88, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Recipes"), b -> tab = 1)
                .bounds(cx - 52, cy - 92, 92, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Controls"), b -> tab = 2)
                .bounds(cx + 45, cy - 92, 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("< Prev Recipe"), b -> {
            if (tab == 1) recipePage = (recipePage + 5) % 6;
        }).bounds(cx - 145, cy + 72, 92, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Next Recipe >"), b -> {
            if (tab == 1) recipePage = (recipePage + 1) % 6;
        }).bounds(cx - 48, cy + 72, 92, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Claim Field Kit"), b -> {
            ModNetwork.CHANNEL.sendToServer(new ManhuntActionPacket(ManhuntActionPacket.GIVE_KIT, 0));
            this.onClose();
        }).bounds(cx + 50, cy + 72, 95, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;

        g.fill(cx - 156, cy - 104, cx + 156, cy + 100, 0xE8131924);
        g.fill(cx - 156, cy - 104, cx + 156, cy - 102, 0xFFF59E0B);

        if (tab == 0) {
            g.drawString(font, "MANHUNT PROTOCOL - FIELD BRIEFING", cx - 142, cy - 62, 0xFFFBBF24, true);
            g.drawString(font, "- Mobs form a coordinated hive-mind pack to hunt you.", cx - 142, cy - 42, 0xFFE2E8F0, false);
            g.drawString(font, "- Roles: Rushers leap, Flankers pincer, Marksmen snipe,", cx - 142, cy - 28, 0xFFE2E8F0, false);
            g.drawString(font, "  and Breachers smash through barriers.", cx - 142, cy - 16, 0xFFE2E8F0, false);
            g.drawString(font, "- Use the Hunter Compass to track the nearest mob.", cx - 142, cy + 2, 0xFFF87171, false);
            g.drawString(font, "- Use the Manhunt Button to Start, Pause, or End.", cx - 142, cy + 16, 0xFF38BDF8, false);
            g.drawString(font, "- Saw thin lines into stone & cave roofs to collapse", cx - 142, cy + 32, 0xFFFBBF24, false);
            g.drawString(font, "  ceilings onto pursuing hunters!", cx - 142, cy + 44, 0xFFFBBF24, false);
        } else if (tab == 1) {
            renderRecipePage(g, cx, cy, mx, my);
        } else {
            g.drawString(font, "WEAPONS, SHIELD & DESTRUCTION PHYSICS", cx - 142, cy - 62, 0xFF38BDF8, true);
            g.drawString(font, "Valkyrie-M16 Machine Gun:", cx - 142, cy - 42, 0xFFFBBF24, false);
            g.drawString(font, "  Hold Right-Click: Rapid-fire AP-Explosive bullets.", cx - 142, cy - 30, 0xFFE2E8F0, false);
            g.drawString(font, "  Press [R]: Custom animated reload (300 rounds/mag (stacks to 64)).", cx - 142, cy - 18, 0xFFE2E8F0, false);
            g.drawString(font, "  Sub-Voxel Carving: Shots saw exact thin lines & holes", cx - 142, cy - 6, 0xFFE2E8F0, false);
            g.drawString(font, "  through blocks; unsupported pieces & cave roofs fall!", cx - 142, cy + 6, 0xFFE2E8F0, false);
            g.drawString(font, "Aegis 3D Riot Shield:", cx - 142, cy + 24, 0xFF22D3EE, false);
            g.drawString(font, "  Offhand [G]: Toggle Protectiveness ON/OFF (25 Hearts).", cx - 142, cy + 36, 0xFFE2E8F0, false);
            g.drawString(font, "  Overload drops shield for 5s before auto-restore.", cx - 142, cy + 48, 0xFFE2E8F0, false);
            g.drawString(font, "  Press [Z]: Shockwave blasts mobs 10 blocks away!", cx - 142, cy + 60, 0xFFFDE047, false);
        }

        super.render(g, mx, my, pt);
    }

    private void renderRecipePage(GuiGraphics g, int cx, int cy, int mx, int my) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) grid[i] = ItemStack.EMPTY;
        ItemStack out;
        String title;

        switch (recipePage) {
            case 0 -> {
                title = "Valkyrie-M16 Machine Gun (1/6)";
                out = new ItemStack(ModItems.MACHINE_GUN.get());
                grid[0] = new ItemStack(Items.IRON_INGOT); grid[1] = new ItemStack(Items.IRON_INGOT); grid[2] = new ItemStack(Items.IRON_INGOT);
                grid[3] = new ItemStack(Items.IRON_BLOCK); grid[4] = new ItemStack(Items.DIAMOND); grid[5] = new ItemStack(Items.REDSTONE);
                grid[7] = new ItemStack(Items.IRON_INGOT); grid[8] = new ItemStack(Items.IRON_INGOT);
            }
            case 1 -> {
                title = "300-Round AP-Explosive Magazine x4 (2/6)";
                out = new ItemStack(ModItems.AMMO_MAGAZINE.get(), 4);
                grid[1] = new ItemStack(Items.GUNPOWDER);
                grid[3] = new ItemStack(Items.IRON_INGOT); grid[4] = new ItemStack(Items.GUNPOWDER); grid[5] = new ItemStack(Items.IRON_INGOT);
                grid[6] = new ItemStack(Items.IRON_INGOT); grid[7] = new ItemStack(Items.GUNPOWDER); grid[8] = new ItemStack(Items.IRON_INGOT);
            }
            case 2 -> {
                title = "Aegis 3D Riot Shield (3/6)";
                out = new ItemStack(ModItems.RIOT_SHIELD.get());
                grid[0] = new ItemStack(Items.IRON_INGOT); grid[1] = new ItemStack(Items.GLASS_PANE); grid[2] = new ItemStack(Items.IRON_INGOT);
                grid[3] = new ItemStack(Items.IRON_INGOT); grid[4] = new ItemStack(Items.SHIELD); grid[5] = new ItemStack(Items.IRON_INGOT);
                grid[7] = new ItemStack(Items.IRON_INGOT);
            }
            case 3 -> {
                title = "Hunter Tracker Compass (4/6)";
                out = new ItemStack(ModItems.HUNTER_COMPASS.get());
                grid[1] = new ItemStack(Items.REDSTONE);
                grid[3] = new ItemStack(Items.IRON_INGOT); grid[4] = new ItemStack(Items.COMPASS); grid[5] = new ItemStack(Items.IRON_INGOT);
                grid[7] = new ItemStack(Items.REDSTONE);
            }
            case 4 -> {
                title = "Manhunt Challenge Button (5/6)";
                out = new ItemStack(ModItems.MANHUNT_BUTTON.get());
                grid[0] = new ItemStack(Items.IRON_INGOT); grid[1] = new ItemStack(Items.REDSTONE_BLOCK); grid[2] = new ItemStack(Items.IRON_INGOT);
                grid[3] = new ItemStack(Items.REDSTONE_BLOCK); grid[4] = new ItemStack(Items.STONE_BUTTON); grid[5] = new ItemStack(Items.REDSTONE_BLOCK);
                grid[6] = new ItemStack(Items.IRON_INGOT); grid[7] = new ItemStack(Items.REDSTONE_BLOCK); grid[8] = new ItemStack(Items.IRON_INGOT);
            }
            default -> {
                title = "Tactical Crafting Book (6/6)";
                out = new ItemStack(ModItems.TACTICAL_MANUAL.get());
                grid[0] = new ItemStack(Items.IRON_INGOT); grid[1] = new ItemStack(Items.REDSTONE); grid[2] = new ItemStack(Items.IRON_INGOT);
                grid[3] = new ItemStack(Items.IRON_INGOT); grid[4] = new ItemStack(Items.BOOK); grid[5] = new ItemStack(Items.IRON_INGOT);
                grid[7] = new ItemStack(Items.COMPASS);
            }
        }

        g.drawString(font, title, cx - 142, cy - 62, 0xFFFBBF24, true);

        int gx0 = cx - 92;
        int gy0 = cy - 42;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int sx = gx0 + col * 24;
                int sy = gy0 + row * 24;
                g.fill(sx, sy, sx + 20, sy + 20, 0xAA252D3D);
                ItemStack s = grid[row * 3 + col];
                if (!s.isEmpty()) {
                    g.renderItem(s, sx + 2, sy + 2);
                    g.renderItemDecorations(font, s, sx + 2, sy + 2);
                    if (mx >= sx && mx <= sx + 20 && my >= sy && my <= sy + 20) {
                        g.renderTooltip(font, s, mx, my);
                    }
                }
            }
        }

        g.drawString(font, "=>", cx - 10, gy0 + 28, 0xFFFBBF24, true);

        int ox = cx + 18;
        int oy = gy0 + 20;
        g.fill(ox - 2, oy - 2, ox + 22, oy + 22, 0xCC334155);
        g.renderItem(out, ox + 2, oy + 2);
        g.renderItemDecorations(font, out, ox + 2, oy + 2);
        if (mx >= ox && mx <= ox + 22 && my >= oy && my <= oy + 22) {
            g.renderTooltip(font, out, mx, my);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

package com.blockbody.client;

import com.blockbody.BlockBodyMod;
import com.blockbody.body.BodyAccess;
import com.blockbody.body.BodyPartSlot;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.blockbody.eval.BlockEvaluationSummary;
import com.blockbody.eval.BlockEvaluator;
import com.blockbody.eval.BlockTrait;
import com.blockbody.menu.BodyBuilderMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

public class BodyBuilderScreen extends AbstractContainerScreen<BodyBuilderMenu> {
    private static final ResourceLocation SLOT_ICONS =
            new ResourceLocation(BlockBodyMod.MOD_ID, "textures/gui/slot_icons.png");

    public BodyBuilderScreen(BodyBuilderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 248;
        this.imageHeight = 184;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 91;
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Main outer panel
        gui.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        gui.fill(x, y, x + imageWidth, y + 2, 0xFFFFFFFF);
        gui.fill(x, y, x + 2, y + imageHeight, 0xFFFFFFFF);
        gui.fill(x + 2, y + imageHeight - 2, x + imageWidth, y + imageHeight, 0xFF555555);
        gui.fill(x + imageWidth - 2, y + 2, x + imageWidth, y + imageHeight, 0xFF555555);

        // Left card: YOUR BODY grid
        gui.fill(x + 14, y + 17, x + 94, y + 89, 0xFF2B2B2B);
        for (BodySlot slot : BodySlot.values()) {
            int sx = x + slotPosX(slot) - 1;
            int sy = y + slotPosY(slot) - 1;
            drawSlotBox(gui, sx, sy, slot == BodySlot.HEART ? 0xFF4B282C : 0xFF8B8B8B);
            if (this.minecraft != null && this.minecraft.player != null && !BodyAccess.get(this.minecraft.player).has(slot)) {
                gui.blit(SLOT_ICONS, sx + 1, sy + 1, slot.iconIndex() * 16, 0, 16, 16, 112, 16);
            }
        }

        // Center live 3D player preview
        gui.fill(x + 98, y + 17, x + 150, y + 89, 0xFF141820);
        if (this.minecraft != null && this.minecraft.player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    gui, x + 124, y + 80, 28,
                    (float) (x + 124) - mouseX, (float) (y + 42) - mouseY,
                    this.minecraft.player
            );
        }

        // Right evaluation summary card
        gui.fill(x + 154, y + 17, x + 240, y + 89, 0xFF1B1F2A);
        if (this.minecraft != null && this.minecraft.player != null) {
            BodyState state = BodyAccess.get(this.minecraft.player);
            BlockEvaluationSummary summary = BlockEvaluator.summarize(state);
            int tx = x + 158;
            int ty = y + 21;
            gui.drawString(this.font, String.format("Hearts: %.1f", summary.maxHearts()), tx, ty, 0xFFFF6B6B, false);
            gui.drawString(this.font, String.format("Armor: %.1f", summary.armor()), tx, ty + 10, 0xFF93C5FD, false);
            gui.drawString(this.font, String.format("Attack: +%.1f", summary.attackDamage()), tx, ty + 20, 0xFFFCA5A5, false);
            gui.drawString(this.font, "Mine Tier: " + summary.miningHarvestTier(), tx, ty + 30, 0xFFFDE68A, false);

            int idx = 0;
            for (BlockTrait trait : summary.activeTraits()) {
                if (idx >= 3) break;
                gui.drawString(this.font, "\u2022 " + trait.displayName(), tx, ty + 41 + idx * 9, trait.color(), false);
                idx++;
            }
            if (idx == 0) {
                gui.drawString(this.font, "Rolling Head", tx, ty + 42, 0xFF9CA3AF, false);
            }
        }

        // Inventory & hotbar slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBox(gui, x + 7 + col * 18, y + 101 + row * 18, 0xFF8B8B8B);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBox(gui, x + 7 + col * 18, y + 159, 0xFF8B8B8B);
        }
    }

    private static int slotPosX(BodySlot slot) {
        return switch (slot) {
            case MAIN_ARM -> 26;
            case TORSO, HEART -> 48;
            case OFF_ARM -> 70;
            case LEFT_LEG -> 37;
            case RIGHT_LEG -> 59;
        };
    }

    private static int slotPosY(BodySlot slot) {
        return switch (slot) {
            case MAIN_ARM, TORSO, OFF_ARM -> 22;
            case HEART -> 44;
            case LEFT_LEG, RIGHT_LEG -> 66;
        };
    }

    private static void drawSlotBox(GuiGraphics gui, int x, int y, int bg) {
        gui.fill(x, y, x + 18, y + 1, 0xFF373737);
        gui.fill(x, y, x + 1, y + 18, 0xFF373737);
        gui.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        gui.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        gui.fill(x + 1, y + 1, x + 17, y + 17, bg);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        this.renderTooltip(gui, mouseX, mouseY);
        if (this.menu.getCarried().isEmpty() && this.hoveredSlot instanceof BodyPartSlot bps && !bps.hasItem()) {
            List<Component> tips = new ArrayList<>();
            tips.add(bps.getBodySlot().displayName().copy().withStyle(ChatFormatting.GOLD));
            tips.add(Component.literal("Drop any block here to build this part!").withStyle(ChatFormatting.GRAY));
            gui.renderComponentTooltip(this.font, tips, mouseX, mouseY);
        }
    }
}

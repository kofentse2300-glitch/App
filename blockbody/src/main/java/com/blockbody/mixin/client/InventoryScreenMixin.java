package com.blockbody.mixin.client;

import com.blockbody.BlockBodyMod;
import com.blockbody.body.BodyAccess;
import com.blockbody.body.BodyPartSlot;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.blockbody.eval.BlockEvaluationSummary;
import com.blockbody.eval.BlockEvaluator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends EffectRenderingInventoryScreen<InventoryMenu> {
    @Unique
    private static final ResourceLocation BLOCKBODY_ICONS =
            new ResourceLocation(BlockBodyMod.MOD_ID, "textures/gui/slot_icons.png");

    protected InventoryScreenMixin(InventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Redirect(
            method = "renderBg",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;renderEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphics;IIIFFLnet/minecraft/world/entity/LivingEntity;)V"
            )
    )
    private static void blockbody$skipVanillaPlayerPreview(
            GuiGraphics guiGraphics, int x, int y, int scale, float mouseX, float mouseY, LivingEntity entity
    ) {
        // Replaced by YOUR BODY block-part grid
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void blockbody$drawYourBodyPanel(GuiGraphics gui, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        int x0 = this.leftPos + 27;
        int y0 = this.topPos + 7;
        int w = 68;
        int h = 73;

        // Fill over old preview + old offhand slot area with crisp Minecraft panel bevels
        gui.fill(x0, y0, x0 + w, y0 + h, 0xFF3E3E3E);
        gui.fill(x0 + 1, y0 + 1, x0 + w - 1, y0 + h - 1, 0xFF2B2B2B);
        // Subtle inner highlight border
        gui.fill(x0, y0, x0 + w, y0 + 1, 0xFF202020);
        gui.fill(x0, y0, x0 + 1, y0 + h, 0xFF202020);
        gui.fill(x0 + 1, y0 + h - 1, x0 + w, y0 + h, 0xFF707070);
        gui.fill(x0 + w - 1, y0 + 1, x0 + w, y0 + h, 0xFF707070);

        BodyState body = this.minecraft != null && this.minecraft.player != null
                ? BodyAccess.get(this.minecraft.player)
                : new BodyState();

        // Draw each of the 6 body slots + empty silhouette icons
        for (BodySlot slot : BodySlot.values()) {
            int sx = this.leftPos + slot.invX() - 1;
            int sy = this.topPos + slot.invY() - 1;
            blockbody$drawSlotFrame(gui, sx, sy, slot == BodySlot.HEART ? 0xFF4B282C : 0xFF8B8B8B);
            if (!body.has(slot)) {
                gui.blit(BLOCKBODY_ICONS, sx + 1, sy + 1, slot.iconIndex() * 16, 0, 16, 16, 112, 16);
            }
        }

        // Draw moved vanilla offhand slot frame at (154, 62)
        int offX = this.leftPos + 153;
        int offY = this.topPos + 61;
        blockbody$drawSlotFrame(gui, offX, offY, 0xFF8B8B8B);
        if (this.menu.slots.size() > 45 && !this.menu.slots.get(45).hasItem()) {
            gui.blit(BLOCKBODY_ICONS, offX + 1, offY + 1, 6 * 16, 0, 16, 16, 112, 16);
        }

        // Live compact Heart & Armor readout beside Heart Core
        BlockEvaluationSummary summary = BlockEvaluator.summarize(body);
        String heartsTxt = String.format("%.0f", summary.maxHearts());
        gui.pose().pushPose();
        gui.pose().translate(this.leftPos + 41.0f, this.topPos + 35.0f, 0.0f);
        gui.pose().scale(0.75f, 0.75f, 1.0f);
        gui.drawCenteredString(this.font, "\u2764" + heartsTxt, 0, 0, 0xFFFF6B6B);
        gui.pose().popPose();

        String armorTxt = String.format("%.0f", summary.armor());
        gui.pose().pushPose();
        gui.pose().translate(this.leftPos + 79.0f, this.topPos + 35.0f, 0.0f);
        gui.pose().scale(0.75f, 0.75f, 1.0f);
        gui.drawCenteredString(this.font, "\u25C6" + armorTxt, 0, 0, 0xFF93C5FD);
        gui.pose().popPose();

        // "YOUR BODY" label at bottom of panel
        gui.pose().pushPose();
        gui.pose().translate(this.leftPos + 61.0f, this.topPos + 69.5f, 0.0f);
        gui.pose().scale(0.78f, 0.78f, 1.0f);
        gui.drawCenteredString(this.font, "YOUR BODY", 0, 0, 0xFFDCDCDC);
        gui.pose().popPose();
    }

    @Unique
    private static void blockbody$drawSlotFrame(GuiGraphics gui, int x, int y, int innerBg) {
        gui.fill(x, y, x + 18, y + 1, 0xFF373737);
        gui.fill(x, y, x + 1, y + 18, 0xFF373737);
        gui.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        gui.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        gui.fill(x + 1, y + 1, x + 17, y + 17, innerBg);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void blockbody$renderEmptyBodySlotTooltip(GuiGraphics gui, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (this.menu.getCarried().isEmpty() && this.hoveredSlot instanceof BodyPartSlot bps && !bps.hasItem()) {
            BodySlot slot = bps.getBodySlot();
            List<Component> lines = new ArrayList<>();
            lines.add(slot.displayName().copy().withStyle(ChatFormatting.GOLD));
            if (slot == BodySlot.HEART) {
                lines.add(Component.literal("Place ANY block here to increase Max Hearts & activate its Heart Aura!").withStyle(ChatFormatting.RED));
            } else if (slot == BodySlot.MAIN_ARM) {
                lines.add(Component.literal("Place ANY block for attack damage, mining tier & on-hit effects!").withStyle(ChatFormatting.GRAY));
            } else if (slot == BodySlot.OFF_ARM) {
                lines.add(Component.literal("Place ANY block for armor, defense & utility traits!").withStyle(ChatFormatting.GRAY));
            } else if (slot == BodySlot.TORSO) {
                lines.add(Component.literal("Place ANY block for core armor, hearts & elemental aura!").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.literal("Place ANY block for speed, jump boost & fall protection!").withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.literal("Press [B] for full Body Evaluator").withStyle(ChatFormatting.DARK_AQUA));
            gui.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }
}

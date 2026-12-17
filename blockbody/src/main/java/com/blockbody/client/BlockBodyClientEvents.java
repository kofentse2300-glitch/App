package com.blockbody.client;

import com.blockbody.body.BodyAccess;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.blockbody.eval.BlockEvaluator;
import com.blockbody.eval.BlockProfile;
import com.blockbody.eval.BlockTrait;
import com.blockbody.menu.ModMenus;
import com.blockbody.network.ModNetwork;
import com.blockbody.network.OpenBodyMenuC2SPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

import java.util.stream.Collectors;

public final class BlockBodyClientEvents {
    public static final KeyMapping OPEN_BODY_KEY = new KeyMapping(
            "key.blockbody.open_body",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.blockbody"
    );

    private BlockBodyClientEvents() {}

    public static void register(IEventBus modBus, IEventBus forgeBus) {
        modBus.addListener(BlockBodyClientEvents::onClientSetup);
        modBus.addListener(BlockBodyClientEvents::onRegisterKeys);
        modBus.addListener(BlockBodyClientEvents::onAddLayers);

        forgeBus.addListener(BlockBodyClientEvents::onClientTick);
        forgeBus.addListener(BlockBodyClientEvents::onKeyInput);
        forgeBus.addListener(BlockBodyClientEvents::onRenderArm);
        forgeBus.addListener(BlockBodyClientEvents::onItemTooltip);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModMenus.BODY_BUILDER.get(), BodyBuilderScreen::new));
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_BODY_KEY);
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : new String[]{"default", "slim"}) {
            LivingEntityRenderer<?, ?> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer pr) {
                pr.addLayer(new BlockBodyRenderLayer(pr));
            }
        }
    }

    private static void onClientTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player.level().isClientSide) {
            ClientBodyManager.tickPlayerRoll(event.player);
        }
    }

    private static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (OPEN_BODY_KEY.consumeClick()) {
            ModNetwork.CHANNEL.sendToServer(new OpenBodyMenuC2SPacket());
        }
    }

    private static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        BodyState state = BodyAccess.get(player);
        BodySlot slot = ClientBodyManager.getArmBodySlot(player, event.getArm());
        // Always cancel vanilla skin arm
        event.setCanceled(true);
        if (!state.has(slot)) {
            // Missing arm: nothing renders!
            return;
        }
        // Render first-person block arm
        BlockState bs = state.getBlockState(slot);
        PoseStack poseStack = event.getPoseStack();
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        boolean isRight = event.getArm() == HumanoidArm.RIGHT;
        poseStack.pushPose();
        float side = isRight ? 1.0f : -1.0f;
        poseStack.translate(side * 0.44f, -0.58f, -0.72f);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(side * 45.0f));
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-20.0f));
        poseStack.scale(0.30f, 0.72f, 0.30f);
        dispatcher.renderSingleBlock(bs, poseStack, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof BlockItem bi)) {
            return;
        }
        BlockProfile p = BlockEvaluator.evaluate(bi.getBlock());
        if (Screen.hasShiftDown()) {
            event.getToolTip().add(Component.translatable("tooltip.blockbody.header")
                    .append(Component.literal(" [" + p.categoryLabel() + "]").withStyle(ChatFormatting.YELLOW))
                    .withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(Component.translatable("tooltip.blockbody.heart",
                    String.format("%.1f", p.heartCoreHalfHearts() / 2.0)).withStyle(ChatFormatting.RED));
            event.getToolTip().add(Component.translatable("tooltip.blockbody.torso",
                    String.format("%.1f", p.torsoHalfHearts() / 2.0),
                    String.format("%.1f", p.torsoArmor())).withStyle(ChatFormatting.AQUA));
            event.getToolTip().add(Component.translatable("tooltip.blockbody.arm",
                    String.format("%.1f", p.armAttackDamage()),
                    p.miningHarvestTier(),
                    String.format("%.2f", p.miningSpeedMultiplier())).withStyle(ChatFormatting.GREEN));
            event.getToolTip().add(Component.translatable("tooltip.blockbody.leg",
                    String.format("%+.0f%%", p.legSpeedBonus() * 1000.0),
                    String.format("%.0f", p.fallDamageReduction() * 100f)).withStyle(ChatFormatting.LIGHT_PURPLE));
            String traitText = p.traits().isEmpty()
                    ? "None"
                    : p.traits().stream().map(BlockTrait::displayName).collect(Collectors.joining(", "));
            event.getToolTip().add(Component.translatable("tooltip.blockbody.traits", traitText)
                    .withStyle(ChatFormatting.WHITE));
        } else {
            event.getToolTip().add(Component.literal("Heart Core: +" + String.format("%.1f", p.heartCoreHalfHearts() / 2.0) + " Hearts | ")
                    .withStyle(ChatFormatting.RED)
                    .append(Component.literal("[Shift] Body Stats").withStyle(ChatFormatting.DARK_GRAY)));
        }
    }
}

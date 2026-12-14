package dev.clay.crown.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.clay.crown.Ability;
import dev.clay.crown.ClayCrown;
import dev.clay.crown.clay.Sculpt;
import dev.clay.crown.net.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Right-click handling, the ability list on the right of the screen, and model hookup. */
public final class ClientEvents {
    private static final KeyMapping NEXT = key("ability", GLFW.GLFW_KEY_R);
    private static final KeyMapping SIZE = key("size", GLFW.GLFW_KEY_G);
    private static final String[] SIZES = {"Small", "Medium", "Large"};

    static int ability;
    static int size = 1;
    private static boolean sculpting;
    private static boolean wasDown;
    private static int sneakTicks = -1;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.claycrown." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.claycrown");
    }

    /** Does the crown own the right mouse button just now? */
    private static boolean claims() {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || p.isSpectator() || !Sculpt.wearing(p) || !p.getMainHandItem().isEmpty()) return false;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState s = mc.level.getBlockState(hit.getBlockPos());
            Block b = s.getBlock();
            // leave doors, chests, levers and the like working as usual
            if (!s.is(ClayCrown.CLAY.get()) && (s.hasBlockEntity() || b instanceof DoorBlock || b instanceof TrapDoorBlock
                    || b instanceof FenceGateBlock || b instanceof ButtonBlock || b instanceof LeverBlock
                    || b instanceof CraftingTableBlock || b instanceof AnvilBlock)) return false;
        }
        return true;
    }

    private static void say(String text) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal(text), true);
    }

    private static void next() {
        ability = (ability + 1) % Ability.values().length;
        say("Ability: " + Ability.of(ability).title);
    }

    private static void resize() {
        size = (size + 1) % SIZES.length;
        say("Brush size: " + SIZES[size]);
    }

    private static void tickInput() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) {
            sculpting = false;
            wasDown = false;
            sneakTicks = -1;
            return;
        }
        boolean down = mc.screen == null && mc.options.keyUse.isDown();
        boolean pressed = down && !wasDown;
        wasDown = down;
        while (NEXT.consumeClick()) if (Sculpt.wearing(mc.player)) next();
        while (SIZE.consumeClick()) if (Sculpt.wearing(mc.player)) resize();

        if (sneakTicks >= 0) {          // sneak + tap picks the ability, sneak + hold picks the size
            if (down) {
                if (++sneakTicks == 12) resize();
            } else {
                if (sneakTicks < 12) next();
                sneakTicks = -1;
            }
            return;
        }
        if (sculpting) {
            if (!down || !claims()) {
                Net.CHANNEL.sendToServer(new Net.Hold(false, ability, size));
                sculpting = false;
            }
        } else if (pressed && claims()) {
            if (mc.player.isShiftKeyDown()) sneakTicks = 0;
            else {
                Net.CHANNEL.sendToServer(new Net.Hold(true, ability, size));
                sculpting = Ability.of(ability) != Ability.UNDO;
            }
        }
    }

    static void hud(GuiGraphics g, int width, int height) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug || !Sculpt.wearing(mc.player)) return;
        Ability[] all = Ability.values();
        int w = 128, x = width - w - 4, y = Math.max(4, height / 2 - 78);
        g.fill(x, y, x + w, y + all.length * 13 + 50, 0x90100818);
        g.drawString(mc.font, "Clay Crown  [" + SIZES[size] + "]", x + 6, y + 5, 0xFFD45C);
        for (int i = 0; i < all.length; i++) {
            int ly = y + 17 + i * 13;
            boolean on = i == ability;
            if (on) g.fill(x + 2, ly - 2, x + w - 2, ly + 10, sculpting ? 0xC0704020 : 0x80503070);
            g.fill(x + 6, ly + 1, x + 11, ly + 6, 0xFF000000 | all[i].color);
            g.drawString(mc.font, all[i].title, x + 16, ly, on ? 0xFFFFFF : 0xA8A0B8);
        }
        int fy = y + 19 + all.length * 13;
        String use = mc.options.keyUse.getTranslatedKeyMessage().getString();
        String hint = mc.player.getMainHandItem().isEmpty() ? "Hold " + use + ": use" : "Empty your hand";
        g.drawString(mc.font, hint, x + 6, fy, 0xE8E0F0);
        g.drawString(mc.font, "Sneak+tap: next", x + 6, fy + 10, 0x9890A8);
        g.drawString(mc.font, "Sneak+hold: size", x + 6, fy + 20, 0x9890A8);
    }

    @Mod.EventBusSubscriber(modid = ClayCrown.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(NEXT);
            e.register(SIZE);
        }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("abilities", (gui, graphics, partial, width, height) -> hud(graphics, width, height));
        }

        @SubscribeEvent
        public static void models(ModelEvent.ModifyBakingResult e) {
            e.getModels().put(BlockModelShaper.stateToModelLocation(ClayCrown.CLAY.get().defaultBlockState()), new ClayModel());
        }
    }

    @Mod.EventBusSubscriber(modid = ClayCrown.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            ClientTest.tick();
            if (!Minecraft.getInstance().isPaused()) {
                tickInput();
                MobSquash.tick();
            }
        }

        @SubscribeEvent
        public static void click(InputEvent.InteractionKeyMappingTriggered e) {
            if (e.isUseItem() && claims()) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        }

        /** The block outline looks like stray lines on a smooth surface. */
        @SubscribeEvent
        public static void outline(RenderHighlightEvent.Block e) {
            var level = Minecraft.getInstance().level;
            if (level != null && level.getBlockState(e.getTarget().getBlockPos()).is(ClayCrown.CLAY.get())) e.setCanceled(true);
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void before(RenderLivingEvent.Pre<?, ?> e) {
            MobSquash.before(e.getEntity(), e.getPoseStack(), e.getPartialTick());
        }

        @SubscribeEvent
        public static void after(RenderLivingEvent.Post<?, ?> e) {
            MobSquash.after(e.getEntity(), e.getPoseStack());
        }
    }
}

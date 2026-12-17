package com.toonphysics.item;

import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.core.ToonPocketManager;
import com.toonphysics.entity.DoodleCreatureEntity;
import com.toonphysics.entity.DoodlePropEntity;
import com.toonphysics.entity.PaintedPortalEntity;
import com.toonphysics.registry.ModEntities;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;

public class InkBrushItem extends Item {
    public InkBrushItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPos pos = ctx.getClickedPos();
        Direction face = ctx.getClickedFace();
        if (level.isClientSide) {
            boolean quick = player.isCrouching();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                if (quick) com.toonphysics.client.ClientScreenOpener.quickStamp(pos, face);
                else com.toonphysics.client.ClientScreenOpener.openSketchpad(pos, face);
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            BlockPos fallback = player.blockPosition().relative(player.getDirection(), 2);
            Direction face = player.getDirection().getOpposite();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.toonphysics.client.ClientScreenOpener.openSketchpad(fallback, face));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Server-side spawn executed after player submits a drawing/stencil from SketchpadScreen. */
    public static void paintDoodle(ServerLevel level, @Nullable ServerPlayer painter,
                                   BlockPos backingPos, Direction face, byte[] rawPixels,
                                   DoodleKind chosenKind, PocketPhysicsMode physicsMode) {
        byte[] pixels = ShapeRecognizer.normalize(rawPixels);
        if (ShapeRecognizer.isEmpty(pixels)) {
            pixels = ShapeRecognizer.stencil(chosenKind);
        }

        double sx = backingPos.getX() + 0.5 + face.getStepX() * 0.85;
        double sy = backingPos.getY() + (face == Direction.UP ? 1.05 : 0.05);
        double sz = backingPos.getZ() + 0.5 + face.getStepZ() * 0.85;

        level.playSound(null, sx, sy + 0.6, sz, ModSounds.DOODLE_SCRIBBLE.get(), SoundSource.PLAYERS, 0.95F, 1.05F);
        level.sendParticles(ModParticles.TOON_INK.get(), sx, sy + 0.8, sz, 14, 0.45, 0.55, 0.45, 0.09);

        if (chosenKind.isPortal()) {
            Direction horiz = face.getAxis().isHorizontal() ? face
                    : (painter != null ? painter.getDirection().getOpposite() : Direction.NORTH);
            BlockPos baseBacking = face == Direction.UP ? backingPos.above() : backingPos;
            PocketPhysicsMode mode = physicsMode == null || physicsMode == PocketPhysicsMode.NORMAL
                    ? (chosenKind == DoodleKind.DOOR ? PocketPhysicsMode.BOUNCY_LOW_G : PocketPhysicsMode.HYPER_SPEED)
                    : physicsMode;
            PaintedPortalEntity portal = ToonPocketManager.createPortalEntity(
                    level, baseBacking, horiz, chosenKind, pixels, mode);
            level.addFreshEntity(portal);
            ToonPocketManager.linkPortal(level, portal, mode);
            level.playSound(null, sx, sy + 0.8, sz, ModSounds.DOODLE_POP.get(), SoundSource.PLAYERS, 1.0F, 0.92F);
            if (painter != null) {
                painter.displayClientMessage(Component.literal(
                        portal.leadsToPocket()
                                ? "Painted " + chosenKind.getLabel() + " -> Cartoon Studio (" + mode.label + "). Walk right in!"
                                : "Painted " + chosenKind.getLabel() + " straight through the wall!"), true);
            }
            return;
        }

        if (chosenKind == DoodleKind.CREATURE) {
            DoodleCreatureEntity buddy = ModEntities.DOODLE_CREATURE.get().create(level);
            if (buddy != null) {
                buddy.setPos(sx, sy, sz);
                buddy.setYRot(face.getAxis().isHorizontal() ? face.toYRot() : 0.0F);
                buddy.setPixels(pixels);
                if (painter != null) buddy.setOwner(painter.getUUID());
                level.addFreshEntity(buddy);
                level.sendParticles(ModParticles.TOON_POW.get(), sx, sy + 0.7, sz, 3, 0.25, 0.2, 0.25, 0.04);
                if (painter != null) {
                    painter.displayClientMessage(Component.literal("Your drawing peeled off the wall and came to life!"), true);
                }
            }
            return;
        }

        // ANVIL, SPRING, or BOMB
        DoodlePropEntity prop = ModEntities.DOODLE_PROP.get().create(level);
        if (prop != null) {
            prop.setPos(sx, sy, sz);
            prop.setPropKind(chosenKind);
            level.addFreshEntity(prop);
            level.playSound(null, sx, sy + 0.6, sz, ModSounds.DOODLE_POP.get(), SoundSource.PLAYERS, 0.95F, 1.15F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Right-click a block to open the 16x16 ACME Sketchpad").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Pick a 1-click stamp or draw freehand!").withStyle(ChatFormatting.BLUE));
        tip.add(Component.literal("Shift+Right-Click: Instant quick-stamp last doodle!").withStyle(ChatFormatting.YELLOW));
    }
}

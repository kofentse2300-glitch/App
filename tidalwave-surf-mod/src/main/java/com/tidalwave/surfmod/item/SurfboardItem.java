package com.tidalwave.surfmod.item;

import com.tidalwave.surfmod.entity.AbstractSurfboardEntity;
import com.tidalwave.surfmod.entity.BizarreSurfboardEntity;
import com.tidalwave.surfmod.entity.SurfboardEntity;
import com.tidalwave.surfmod.registry.ModEntities;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SurfboardItem extends Item {

    public enum BoardVariant {
        CLASSIC,
        PRO_SHORTBOARD,
        BIZARRE
    }

    private final BoardVariant variant;

    public SurfboardItem(BoardVariant variant, Properties properties) {
        super(properties);
        this.variant = variant;
    }

    public BoardVariant getVariant() {
        return variant;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ClipContext.Fluid fluidMode = variant == BoardVariant.BIZARRE
                ? ClipContext.Fluid.ANY
                : ClipContext.Fluid.SOURCE_ONLY;
        HitResult hitResult = getPlayerPOVHitResult(level, player, fluidMode);

        if (hitResult.getType() == HitResult.Type.MISS) {
            return InteractionResultHolder.pass(stack);
        }

        // Ocean boards only launch onto water; the Bizarre board rides any surface
        if (variant != BoardVariant.BIZARRE) {
            if (!(hitResult instanceof BlockHitResult blockHit)
                    || !level.getFluidState(blockHit.getBlockPos()).is(FluidTags.WATER)) {
                return InteractionResultHolder.pass(stack);
            }
        }

        Vec3 hitPos = hitResult.getLocation();
        if (!level.isClientSide) {
            AbstractSurfboardEntity board = variant == BoardVariant.BIZARRE
                    ? new BizarreSurfboardEntity(ModEntities.BIZARRE_SURFBOARD.get(), level)
                    : new SurfboardEntity(ModEntities.SURFBOARD.get(), level);

            board.setPos(hitPos.x, hitPos.y + 0.2, hitPos.z);
            board.setYRot(player.getYRot());
            board.yRotO = player.getYRot();
            board.setProShortboard(variant == BoardVariant.PRO_SHORTBOARD);

            if (!level.noCollision(board, board.getBoundingBox())) {
                return InteractionResultHolder.fail(stack);
            }

            level.addFreshEntity(board);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, hitPos);
            player.startRiding(board);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}

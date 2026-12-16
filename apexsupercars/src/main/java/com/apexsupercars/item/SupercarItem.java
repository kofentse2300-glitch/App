package com.apexsupercars.item;

import com.apexsupercars.ModEntities;
import com.apexsupercars.ModSounds;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.entity.SupercarVariant;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SupercarItem extends Item {
    private final SupercarVariant variant;

    public SupercarItem(SupercarVariant variant, Properties props) {
        super(props);
        this.variant = variant;
    }

    public SupercarVariant getVariant() {
        return variant;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        SupercarEntity car = ModEntities.APEX_SUPERCAR.get().create(level);
        if (car == null) return InteractionResult.FAIL;

        Player player = ctx.getPlayer();
        float yaw = player != null ? player.getYRot() : 0f;
        car.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, yaw, 0f);
        car.setVariant(variant);

        ItemStack stack = ctx.getItemInHand();
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            if (tag.contains("CarHealth")) car.setCarHealth(tag.getFloat("CarHealth"));
            if (tag.contains("CarFuel")) car.setFuel(tag.getFloat("CarFuel"));
            if (tag.contains("CarWrecked")) car.setWrecked(tag.getBoolean("CarWrecked"));
        }

        level.addFreshEntity(car);
        level.playSound(null, car.blockPosition(), ModSounds.ENGINE_START.get(), SoundSource.NEUTRAL, 0.9f, 1.0f);

        if (player != null && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Variant: " + variant.displayName).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("75 Hearts Armor · 1-3 Block Ramp · 4+ Block Wall Climb").withStyle(ChatFormatting.DARK_AQUA));
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("CarHealth")) {
            float hp = tag.getFloat("CarHealth");
            float fuel = tag.getFloat("CarFuel");
            tip.add(Component.literal(String.format("Saved: %.0f HP (%.0f Hearts) · %.0f%% Fuel", hp, hp / 2f, fuel))
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}

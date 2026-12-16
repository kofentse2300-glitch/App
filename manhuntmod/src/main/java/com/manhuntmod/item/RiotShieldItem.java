package com.manhuntmod.item;

import com.manhuntmod.ModSounds;
import com.manhuntmod.client.render.RiotShieldRenderer;
import com.manhuntmod.network.FxPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class RiotShieldItem extends Item {
    public static final float MAX_SHIELD_HP = 50.0F; // 25 hearts!
    public static final int OVERLOAD_TICKS = 100;    // 5 seconds fall/recovery
    public static final int BASH_COOLDOWN = 40;      // 2 seconds between Z shockwaves

    public RiotShieldItem(Properties props) {
        super(props);
    }

    public static float getShieldHp(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("ShieldHP")) return MAX_SHIELD_HP;
        return tag.getFloat("ShieldHP");
    }

    public static void setShieldHp(ItemStack stack, float hp) {
        stack.getOrCreateTag().putFloat("ShieldHP", Math.max(0F, Math.min(MAX_SHIELD_HP, hp)));
    }

    public static int getOverloadTicks(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt("OverloadTicks") : 0;
    }

    public static void setOverloadTicks(ItemStack stack, int ticks) {
        stack.getOrCreateTag().putInt("OverloadTicks", Math.max(0, ticks));
    }

    public static boolean isOverloaded(ItemStack stack) {
        return getOverloadTicks(stack) > 0;
    }

    public static boolean isGuardActive(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("GuardActive");
    }

    public static void setGuardActive(ItemStack stack, boolean active) {
        stack.getOrCreateTag().putBoolean("GuardActive", active);
    }

    public static int getBashCooldown(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt("BashCd") : 0;
    }

    public static void setBashCooldown(ItemStack stack, int ticks) {
        stack.getOrCreateTag().putInt("BashCd", Math.max(0, ticks));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isOverloaded(stack)) {
            if (!level.isClientSide) {
                int sec = (getOverloadTicks(stack) + 19) / 20;
                player.displayClientMessage(Component.literal("Shield Overloaded (" + sec + "s)").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getShieldHp(stack) < MAX_SHIELD_HP || isOverloaded(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        if (isOverloaded(stack)) {
            return Math.round(13.0F * (OVERLOAD_TICKS - getOverloadTicks(stack)) / OVERLOAD_TICKS);
        }
        return Math.round(13.0F * getShieldHp(stack) / MAX_SHIELD_HP);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return isOverloaded(stack) ? 0xEF4444 : 0x22D3EE;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) return;
        int bash = getBashCooldown(stack);
        if (bash > 0) setBashCooldown(stack, bash - 1);

        int over = getOverloadTicks(stack);
        if (over > 0) {
            if (isGuardActive(stack)) setGuardActive(stack, false);
            int next = over - 1;
            setOverloadTicks(stack, next);
            if (next == 0) {
                setShieldHp(stack, MAX_SHIELD_HP);
                if (entity instanceof Player p) {
                    level.playSound(null, p.blockPosition(), ModSounds.SHIELD_RECHARGE.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                    p.displayClientMessage(Component.literal("Riot Shield Restored (25/25 Hearts)!").withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
    }

    public static void toggleGuard(ServerPlayer sp) {
        ItemStack stack = findHeldShield(sp);
        if (stack.isEmpty()) return;
        if (isOverloaded(stack)) {
            int sec = (getOverloadTicks(stack) + 19) / 20;
            sp.displayClientMessage(Component.literal("Shield Overloaded (" + sec + "s)!").withStyle(ChatFormatting.RED), true);
            return;
        }
        boolean next = !isGuardActive(stack);
        setGuardActive(stack, next);
        sp.level().playSound(null, sp.blockPosition(), ModSounds.SHIELD_BLOCK.get(), SoundSource.PLAYERS, 0.7F, next ? 1.25F : 0.85F);
        sp.displayClientMessage(Component.literal(next ? "Riot Shield Protectiveness: ON" : "Riot Shield Protectiveness: OFF")
                .withStyle(next ? ChatFormatting.AQUA : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
    }

    public static ItemStack findHeldShield(Player p) {
        if (p.getOffhandItem().getItem() instanceof RiotShieldItem) return p.getOffhandItem();
        if (p.getMainHandItem().getItem() instanceof RiotShieldItem) return p.getMainHandItem();
        return ItemStack.EMPTY;
    }

    public static void absorbDamage(Player player, ItemStack stack, float amount) {
        float hp = getShieldHp(stack) - amount;
        if (hp <= 0.0F) {
            setShieldHp(stack, 0.0F);
            setGuardActive(stack, false);
            setOverloadTicks(stack, OVERLOAD_TICKS); // Falls for 5 seconds!
            player.stopUsingItem();
            player.getCooldowns().addCooldown(stack.getItem(), OVERLOAD_TICKS);
            player.level().playSound(null, player.blockPosition(), ModSounds.SHIELD_BREAK.get(), SoundSource.PLAYERS, 1.1F, 1.0F);
            player.displayClientMessage(Component.literal("RIOT SHIELD OVERLOADED! Dropped for 5.0s!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        } else {
            setShieldHp(stack, hp);
            player.level().playSound(null, player.blockPosition(), ModSounds.SHIELD_BLOCK.get(), SoundSource.PLAYERS, 0.85F, 0.95F + player.level().random.nextFloat() * 0.15F);
            int heartsLeft = Math.max(1, Math.round(hp / 2.0F));
            player.displayClientMessage(Component.literal("Shield Absorbed! (" + heartsLeft + "/25 Hearts left)").withStyle(ChatFormatting.AQUA), true);
        }
    }

    /**
     * Triggered when pressing [Z]: blasts all nearby mobs ~10 blocks away!
     */
    public static void triggerShockwaveKnockback(ServerPlayer sp, boolean mainHand) {
        ItemStack stack = findHeldShield(sp);
        if (stack.isEmpty()) return;

        if (isOverloaded(stack)) {
            sp.displayClientMessage(Component.literal("Shield Overloaded! Wait for 5s recovery.").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (getBashCooldown(stack) > 0) {
            return;
        }

        setBashCooldown(stack, BASH_COOLDOWN);
        ServerLevel sl = sp.serverLevel();
        Vec3 center = sp.position().add(0, 1.0, 0);
        double radius = 7.2;
        List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class,
                new AABB(center.x - radius, center.y - 2.5, center.z - radius,
                        center.x + radius, center.y + 3.0, center.z + radius));

        int hitCount = 0;
        Vec3 lookHoriz = new Vec3(sp.getLookAngle().x, 0, sp.getLookAngle().z);
        if (lookHoriz.lengthSqr() > 1e-4) lookHoriz = lookHoriz.normalize();

        for (LivingEntity target : targets) {
            if (target == sp) continue;
            Vec3 away = target.position().subtract(sp.position());
            Vec3 awayHoriz = new Vec3(away.x, 0, away.z);
            if (awayHoriz.lengthSqr() < 1e-4) awayHoriz = lookHoriz;
            else awayHoriz = awayHoriz.normalize();

            target.setDeltaMovement(awayHoriz.x * 1.9, 0.48, awayHoriz.z * 1.9);
            target.hurtMarked = true;
            target.hurt(sl.damageSources().playerAttack(sp), 4.0F);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            hitCount++;
        }

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(), ModSounds.SHIELD_SHOCKWAVE.get(), SoundSource.PLAYERS, 1.15F, 1.0F);
        ModNetwork.sendNear(sl, new FxPacket(FxPacket.SHIELD_SHOCKWAVE, sp.getId(), center.x, center.y, center.z, 0, 0, 0),
                center.x, center.y, center.z, 64);

        if (hitCount > 0) {
            sp.displayClientMessage(Component.literal("RIOT SHOCKWAVE! Knocked back " + hitCount + " target(s) 10 blocks!").withStyle(ChatFormatting.AQUA), true);
        } else {
            sp.displayClientMessage(Component.literal("RIOT SHOCKWAVE!").withStyle(ChatFormatting.AQUA), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        int hearts = Math.round(getShieldHp(stack) / 2.0F);
        tips.add(Component.literal("Shield Capacity: " + hearts + " / 25 Hearts (" + (isGuardActive(stack) ? "GUARD ON" : "GUARD OFF") + ")").withStyle(ChatFormatting.AQUA));
        tips.add(Component.literal("Offhand [G]: Toggle Protectiveness ON/OFF").withStyle(ChatFormatting.GREEN));
        tips.add(Component.literal("Press [Z]: Blast mobs 10 blocks away!").withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return RiotShieldRenderer.getInstance();
            }
        });
    }
}

package com.valentinemod.item;

import com.valentinemod.client.render.RoseRapierRenderer;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.core.ValentineLogic;
import com.valentinemod.network.ModNetwork;
import com.valentinemod.registry.ModBiomes;
import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModItems;
import com.valentinemod.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

public class RoseRapierItem extends SwordItem implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final String NBT_COMBO_STEP = "rose_combo_step";
    private static final String NBT_LAST_HIT = "rose_last_hit";

    private static final Tier ROSE_TIER = new Tier() {
        @Override public int getUses() { return 1200; }
        @Override public float getSpeed() { return 8.0f; }
        @Override public float getAttackDamageBonus() { return 3.0f; }
        @Override public int getLevel() { return 3; }
        @Override public int getEnchantmentValue() { return 20; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModItems.ROSE_QUARTZ.get()); }
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RoseRapierItem() {
        super(ROSE_TIER, 3, -1.8f, new Properties().rarity(Rarity.EPIC));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            long now = attacker.level().getGameTime();
            var tag = stack.getOrCreateTag();
            int prevStep = tag.getInt(NBT_COMBO_STEP);
            int elapsed = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, now - tag.getLong(NBT_LAST_HIT)));
            int step = ValentineLogic.nextRapierComboStep(prevStep, elapsed);
            tag.putInt(NBT_COMBO_STEP, step);
            tag.putLong(NBT_LAST_HIT, now);

            boolean inSanctuary = attacker.level().getBiome(attacker.blockPosition()).is(ModBiomes.ROSEPETAL_SANCTUARY);
            float bonusMult = ValentineLogic.rapierComboMultiplier(step);
            float extraDamage = 2.0f * (bonusMult - 1.0f);
            if (extraDamage > 0.0f) {
                target.hurt(attacker.damageSources().magic(), extraDamage);
            }
            float heal = ValentineLogic.computeRapierLifesteal(6.0f * bonusMult, step, inSanctuary);
            attacker.heal(heal);

            if (step == 2) {
                target.addEffect(new MobEffectInstance(ModEffects.CHARMED.get(), 100, 0));
            }
            if (attacker.level() instanceof ServerLevel sl) {
                sl.sendParticles(ModParticles.ROSE_PETAL.get(),
                        target.getX(), target.getY() + 1.0, target.getZ(),
                        12 + step * 5, 0.6, 0.45, 0.6, 0.06);
                sl.sendParticles(ModParticles.FLOATING_HEART.get(),
                        target.getX(), target.getY() + 1.3, target.getZ(),
                        3, 0.35, 0.2, 0.35, 0.03);
            }
            if (attacker instanceof ServerPlayer sp) {
                ModNetwork.playAnimNear(sp, ValentineLogic.rapierAnimForStep(step), 2);
                ModNetwork.spawnVfxNear(sp.serverLevel(), sp.position().add(0, 1.0, 0),
                        ValentineConstants.VFX_PETAL_SWEEP, step);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 look = player.getLookAngle();
        Vec3 dash = new Vec3(look.x, Math.max(0.08, look.y * 0.25 + 0.12), look.z).normalize().scale(1.15);
        player.setDeltaMovement(dash);
        player.hurtMarked = true;

        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            player.getCooldowns().addCooldown(this, ValentineConstants.RAPIER_FLOURISH_COOLDOWN_TICKS);
            ModNetwork.playAnimNear(sp, ValentineConstants.ANIM_RAPIER_FLOURISH, 2);
            ServerLevel sl = sp.serverLevel();
            AABB sweep = player.getBoundingBox().inflate(3.2, 1.5, 3.2);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, sweep, ent -> ent != player && ent.isAlive())) {
                e.hurt(player.damageSources().playerAttack(player), 6.0f);
                e.addEffect(new MobEffectInstance(ModEffects.CHARMED.get(), 80, 0));
                sl.sendParticles(ModParticles.FLOATING_HEART.get(),
                        e.getX(), e.getY() + 1.1, e.getZ(), 4, 0.3, 0.2, 0.3, 0.02);
            }
            sl.sendParticles(ModParticles.ROSE_PETAL.get(),
                    player.getX(), player.getY() + 1.0, player.getZ(), 24, 1.2, 0.5, 1.2, 0.08);
            sl.sendParticles(ModParticles.HEART_RING.get(),
                    player.getX(), player.getY() + 0.9, player.getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.35f);
            stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.valentinemod.rose_rapier").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rapier_ctrl", 0, state -> {
            state.getController().setAnimation(IDLE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private RoseRapierRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new RoseRapierRenderer();
                return renderer;
            }
        });
    }
}

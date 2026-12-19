package com.valentinemod.item;

import com.valentinemod.client.render.RoseBouquetRenderer;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.core.ValentineLogic;
import com.valentinemod.network.ModNetwork;
import com.valentinemod.registry.ModBiomes;
import com.valentinemod.registry.ModEffects;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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

public class RoseBouquetItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RoseBouquetItem() {
        super(new Properties().stacksTo(1).durability(64).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            double radius = 7.5;
            boolean inSanctuary = sl.getBiome(player.blockPosition()).is(ModBiomes.ROSEPETAL_SANCTUARY);
            AABB area = player.getBoundingBox().inflate(radius, 3.0, radius);

            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
                if (e instanceof Player || e instanceof TamableAnimal) {
                    float heal = ValentineLogic.bouquetHealAmount(e.distanceTo(player), radius, inSanctuary);
                    e.heal(heal);
                    e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0));
                    e.addEffect(new MobEffectInstance(ModEffects.LOVES_GRACE.get(), 240, 0));
                    sl.sendParticles(ModParticles.FLOATING_HEART.get(),
                            e.getX(), e.getY() + e.getBbHeight() + 0.2, e.getZ(),
                            6, 0.4, 0.2, 0.4, 0.03);
                } else if (e instanceof Animal animal && animal.canFallInLove()) {
                    animal.setInLove(player);
                }
            }

            sl.sendParticles(ModParticles.HEART_RING.get(),
                    player.getX(), player.getY() + 1.0, player.getZ(), 1, 0, 0, 0, 0);
            sl.sendParticles(ModParticles.ROSE_PETAL.get(),
                    player.getX(), player.getY() + 1.1, player.getZ(), 32, 2.2, 0.7, 2.2, 0.06);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
            if (player instanceof ServerPlayer sp) {
                ModNetwork.playAnimNear(sp, ValentineConstants.ANIM_BOUQUET_PRESENT, 4);
            }
            player.getCooldowns().addCooldown(this, ValentineConstants.BOUQUET_COOLDOWN_TICKS);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.valentinemod.rose_bouquet").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "bouquet_ctrl", 0, state -> {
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
            private RoseBouquetRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new RoseBouquetRenderer();
                return renderer;
            }
        });
    }
}

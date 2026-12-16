package com.manhuntmod.item;

import com.manhuntmod.ModItems;
import com.manhuntmod.ModSounds;
import com.manhuntmod.client.ClientAnims;
import com.manhuntmod.client.render.MachineGunRenderer;
import com.manhuntmod.entity.BulletEntity;
import com.manhuntmod.network.FxPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class MachineGunItem extends Item {
    public static final int MAX_AMMO = 45;
    public static final int RELOAD_DURATION = 40; // 2.0 seconds

    public MachineGunItem(Properties props) {
        super(props);
    }

    public static int getAmmo(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("Ammo")) return MAX_AMMO;
        return tag.getInt("Ammo");
    }

    public static void setAmmo(ItemStack stack, int ammo) {
        stack.getOrCreateTag().putInt("Ammo", Math.max(0, Math.min(MAX_AMMO, ammo)));
    }

    public static int getReloadTicks(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt("ReloadTicks") : 0;
    }

    public static void setReloadTicks(ItemStack stack, int ticks) {
        stack.getOrCreateTag().putInt("ReloadTicks", Math.max(0, ticks));
    }

    public static int getFireCooldown(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getInt("FireCd") : 0;
    }

    public static void setFireCooldown(ItemStack stack, int ticks) {
        stack.getOrCreateTag().putInt("FireCd", Math.max(0, ticks));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getAmmo(stack) < MAX_AMMO || getReloadTicks(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int rel = getReloadTicks(stack);
        if (rel > 0) {
            return Math.round(13.0F * (RELOAD_DURATION - rel) / RELOAD_DURATION);
        }
        return Math.round(13.0F * getAmmo(stack) / MAX_AMMO);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return getReloadTicks(stack) > 0 ? 0x38BDF8 : 0xF59E0B;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) return;
        int cd = getFireCooldown(stack);
        if (cd > 0) setFireCooldown(stack, cd - 1);

        int rel = getReloadTicks(stack);
        if (rel > 0) {
            int next = rel - 1;
            setReloadTicks(stack, next);
            if (entity instanceof ServerPlayer sp) {
                if (next == 24) {
                    level.playSound(null, sp.blockPosition(), ModSounds.GUN_MAG_IN.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                } else if (next == 11) {
                    level.playSound(null, sp.blockPosition(), ModSounds.GUN_BOLT_RACK.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                } else if (next == 0) {
                    if (sp.isCreative() || consumeMagazine(sp)) {
                        setAmmo(stack, MAX_AMMO);
                        sp.displayClientMessage(Component.literal("Reloaded [45 / 45]").withStyle(ChatFormatting.GREEN), true);
                    } else {
                        sp.displayClientMessage(Component.literal("Out of Ammo Magazines!").withStyle(ChatFormatting.RED), true);
                    }
                }
            }
        }
    }

    public static void tryFireServer(ServerPlayer sp, boolean mainHand) {
        ItemStack stack = mainHand ? sp.getMainHandItem() : sp.getOffhandItem();
        if (!(stack.getItem() instanceof MachineGunItem)) return;
        if (getReloadTicks(stack) > 0 || getFireCooldown(stack) > 0) return;

        int ammo = getAmmo(stack);
        if (ammo <= 0) {
            tryStartReload(sp, mainHand);
            return;
        }

        setAmmo(stack, ammo - 1);
        setFireCooldown(stack, 2); // 10 rounds/sec rapid auto fire

        ServerLevel sl = sp.serverLevel();
        Vec3 look = sp.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() > 1e-4) right = right.normalize();
        Vec3 muzzle = new Vec3(sp.getX(), sp.getEyeY() - 0.14, sp.getZ())
                .add(look.scale(0.85))
                .add(right.scale(mainHand ? 0.22 : -0.22));

        BulletEntity bullet = new BulletEntity(sl, sp);
        bullet.setPos(muzzle.x, muzzle.y, muzzle.z);
        double spread = 0.016;
        Vec3 shotDir = look.add(
                (sl.random.nextDouble() - 0.5) * spread,
                (sl.random.nextDouble() - 0.5) * spread,
                (sl.random.nextDouble() - 0.5) * spread).normalize();
        bullet.setDeltaMovement(shotDir.scale(3.35));
        sl.addFreshEntity(bullet);

        sl.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                ModSounds.MACHINE_GUN_FIRE.get(), SoundSource.PLAYERS,
                0.95F, 0.92F + sl.random.nextFloat() * 0.16F);
        ModNetwork.sendNear(sl, new FxPacket(FxPacket.GUN_RECOIL, sp.getId(), muzzle.x, muzzle.y, muzzle.z, look.x, look.y, look.z),
                sp.getX(), sp.getY(), sp.getZ(), 48);
    }

    public static void tryStartReload(ServerPlayer sp, boolean mainHand) {
        ItemStack stack = mainHand ? sp.getMainHandItem() : sp.getOffhandItem();
        if (!(stack.getItem() instanceof MachineGunItem)) return;
        if (getReloadTicks(stack) > 0 || getAmmo(stack) >= MAX_AMMO) return;

        if (!sp.isCreative() && countMagazines(sp) <= 0) {
            sp.displayClientMessage(Component.literal("No 45-Round Magazines in inventory!").withStyle(ChatFormatting.RED), true);
            return;
        }

        setReloadTicks(stack, RELOAD_DURATION);
        sp.level().playSound(null, sp.blockPosition(), ModSounds.GUN_MAG_OUT.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
        sp.displayClientMessage(Component.literal("Reloading...").withStyle(ChatFormatting.AQUA), true);
    }

    public static int countMagazines(Player p) {
        int c = 0;
        for (ItemStack s : p.getInventory().items) {
            if (s.is(ModItems.AMMO_MAGAZINE.get())) c += s.getCount();
        }
        return c;
    }

    private static boolean consumeMagazine(Player p) {
        for (ItemStack s : p.getInventory().items) {
            if (s.is(ModItems.AMMO_MAGAZINE.get()) && !s.isEmpty()) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("Ammo: " + getAmmo(stack) + " / " + MAX_AMMO).withStyle(ChatFormatting.GOLD));
        tips.add(Component.literal("Hold Right-Click to fire AP-Explosive rounds").withStyle(ChatFormatting.GRAY));
        tips.add(Component.literal("Carves thin-line holes & triggers cave roof collapse!").withStyle(ChatFormatting.AQUA));
        tips.add(Component.literal("Press [R] to reload").withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return MachineGunRenderer.getInstance();
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return ClientAnims.gunArmPose();
            }
        });
    }
}

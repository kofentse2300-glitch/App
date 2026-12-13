package dev.relics.arcane.item;

import dev.relics.arcane.*;
import dev.relics.arcane.Casting;
import dev.relics.arcane.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Shared behaviour: four moves, hold to charge and release to cast, animated renderer. */
public abstract class RelicItem extends net.minecraft.world.item.Item {
    protected RelicItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.EPIC));
    }

    // right-click is a shortcut for move 1; the four ability keys reach all moves
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        dev.relics.arcane.Casting.begin(player, 0);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity who, int timeLeft) {
        if (who instanceof Player p) dev.relics.arcane.Casting.end(p, 0);
    }

    /** A move started charging. */
    public void began(ServerLevel level, Player player, int move) {}

    /** Called every tick while a move is held. */
    public void holding(ServerLevel level, Player player, int move, int ticks) {}

    /** The move was released. Returns its cooldown in ticks. */
    public abstract int cast(ServerLevel level, Player player, int move, float charge, int ticks);

    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    protected static void sound(Player p, net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, volume, pitch);
    }

    protected static Vec3 aimPoint(Player p, double range) {
        Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(range));
        return p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
        for (int i = 0; i < 4; i++)
            lines.add(Component.translatable(getDescriptionId() + ".move" + i).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.translatable("message.arcanerelics.keys").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(dev.relics.arcane.client.RelicClientExtensions.INSTANCE);
    }
}

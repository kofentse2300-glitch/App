package com.shangrilafrontier.item;

import com.shangrilafrontier.client.SLFWeaponItemRenderer;
import com.shangrilafrontier.core.SLFEffects;
import com.shangrilafrontier.entity.SLFBaseMob;
import com.shangrilafrontier.entity.SLFProjectileEntities;
import com.shangrilafrontier.network.SLFNetwork;
import com.shangrilafrontier.world.SLFPlayerData;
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
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

public class SLFWeaponItem extends SwordItem {
    public enum WeaponKind {
        VORPAL_CHOPPERS("Vorpal twin cleavers — massive crit bonus vs higher-HP foes", 0xFF8CC4FF),
        TOGETSU("Waxing & Waning twin crescents — crits charge Twin Moon Fusion", 0xFF7CEEFF),
        ARADVAL("Cursed heavy greatblade — devastating crimson shock cleave", 0xFFFF6666),
        KOGETSU("Arcing moon katana — swift multi-slash dash combo", 0xFFB8E0FF),
        LYCAGON_FANG("Shadow wolf fang — inflicts Nightslayer lunge & laceration", 0xFF56E4FF),
        WEZAEMON_ODACHI("Clear Sky odachi — summons azure sky-splitting lightning", 0xFF88CCFF),
        CTARNIDD_STAFF("Abyssal helix staff — fires gravity inversion orbs", 0xFFAA70FF);

        public final String tooltip;
        public final int slashColor;

        WeaponKind(String tooltip, int slashColor) {
            this.tooltip = tooltip;
            this.slashColor = slashColor;
        }
    }

    public final WeaponKind kind;

    public SLFWeaponItem(Tier tier, int attackBonus, float attackSpeed, WeaponKind kind) {
        super(tier, attackBonus, attackSpeed, new Properties().stacksTo(1).durability(1800));
        this.kind = kind;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer sp) {
            SLFPlayerData.incrementCombo(sp);
            boolean higherHp = target.getMaxHealth() > sp.getMaxHealth() * 1.1f;
            boolean hasCritSkill = SLFPlayerData.hasSkill(sp, "crit_surge");
            boolean isCrit = sp.fallDistance > 0.1f || sp.getRandom().nextFloat() < (hasCritSkill ? 0.42f : 0.25f);
            float bonus = 0.0f;
            if (isCrit && higherHp) {
                bonus += (kind == WeaponKind.VORPAL_CHOPPERS || kind == WeaponKind.TOGETSU) ? 6.5f : 3.5f;
                if (hasCritSkill) bonus *= 1.22f;
            }
            if (target instanceof SLFBaseMob mob && mob.isBoss() && SLFPlayerData.hasSkill(sp, "giant_slayer")) {
                bonus += 4.5f;
            }
            if (bonus > 0.0f) {
                target.hurt(sp.damageSources().playerAttack(sp), bonus);
            }
            if (kind == WeaponKind.TOGETSU) {
                float gain = isCrit ? 18.0f : 8.0f;
                if (SLFPlayerData.hasSkill(sp, "crescent_combo")) gain *= 1.35f;
                SLFPlayerData.addFusionGauge(sp, gain);
                if (isCrit) sp.heal(1.5f);
            }
            SLFPlayerData.addVorpalSoul(sp, isCrit ? 10.0f : 4.0f);
            SLFNetwork.sendSlashVfx(sp, target.position().add(0, target.getBbHeight() * 0.5, 0), kind.slashColor, isCrit ? 1.5f : 1.0f);
            SLFNetwork.syncPlayer(sp);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            triggerWeaponSkill(sp, stack);
        }
        player.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public void triggerWeaponSkill(ServerPlayer sp, ItemStack stack) {
        if (sp.getCooldowns().isOnCooldown(this)) return;
        Vec3 look = sp.getLookAngle().normalize();
        ServerLevel sl = sp.serverLevel();
        switch (kind) {
            case VORPAL_CHOPPERS, KOGETSU -> {
                SLFNetwork.sendVfxBurst(sp, 1, sp.position(), kind.slashColor, 1.1f);
                SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(2.2)).add(0, 1.0, 0), kind.slashColor, 1.7f);
                sp.setDeltaMovement(look.x * 1.45, 0.25, look.z * 1.45);
                sp.hurtMarked = true;
                sweepDamage(sl, sp, 5.2, 11.0f, 0.9);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.35f);
                sp.getCooldowns().addCooldown(this, 36);
            }
            case TOGETSU -> {
                float fusion = SLFPlayerData.getFusionGauge(sp);
                if (fusion >= 100.0f) {
                    SLFPlayerData.setFusionGauge(sp, 0.0f);
                    double range = SLFPlayerData.hasSkill(sp, "twin_moon_res") ? 10.5 : 7.5;
                    sweepDamage(sl, sp, range, 28.0f, 1.5);
                    sp.addEffect(new MobEffectInstance(SLFEffects.VORPAL_OVERDRIVE.get(), 140, 1));
                    SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(3.0)).add(0, 1.2, 0), 0xFFEAFFFF, 2.8f);
                    sp.sendSystemMessage(Component.literal("\u00a7b[Togetsu] Twin Moon — Crescent Vorpal!"));
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.9f, 1.5f);
                    sp.getCooldowns().addCooldown(this, 50);
                } else {
                    sp.setDeltaMovement(look.x * 1.3, 0.22, look.z * 1.3);
                    sp.hurtMarked = true;
                    sweepDamage(sl, sp, 5.5, 13.0f, 0.8);
                    SLFPlayerData.addFusionGauge(sp, 14.0f);
                    SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(2.4)).add(0, 1.1, 0), kind.slashColor, 1.5f);
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.15f);
                    sp.getCooldowns().addCooldown(this, 30);
                }
            }
            case ARADVAL -> {
                SLFNetwork.sendVfxBurst(sp, 4, sp.position(), 0xFFFF4A4A, 2.2f);
                sweepDamage(sl, sp, 7.0, 22.0f, 1.4);
                sp.hurt(sp.damageSources().magic(), 2.0f); // canon recoil
                SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(2.6)).add(0, 1.0, 0), 0xFFFF4A4A, 2.2f);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.2f, 0.65f);
                sp.getCooldowns().addCooldown(this, 60);
            }
            case LYCAGON_FANG -> {
                sp.setDeltaMovement(look.x * 1.9, 0.2, look.z * 1.9);
                sp.hurtMarked = true;
                sweepDamage(sl, sp, 6.2, 16.0f, 1.0);
                SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(2.5)).add(0, 1.2, 0), 0xFF56E4FF, 1.9f);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 1.0f, 0.8f);
                sp.getCooldowns().addCooldown(this, 44);
            }
            case WEZAEMON_ODACHI -> {
                sweepDamage(sl, sp, 8.2, 24.0f, 1.3);
                SLFProjectileEntities.ClearSkyBolt bolt = new SLFProjectileEntities.ClearSkyBolt(sl, sp);
                bolt.setPos(sp.getX() + look.x * 1.5, sp.getEyeY() - 0.1, sp.getZ() + look.z * 1.5);
                bolt.shoot(look.x, look.y, look.z, 1.85f, 0.2f);
                sl.addFreshEntity(bolt);
                SLFNetwork.sendVfxBurst(sp, 2, sp.position().add(look.scale(5.5)), 0xFF7CEEFF, 1.3f);
                SLFNetwork.sendVfxBurst(sp, 3, sp.position(), 0xFF7CEEFF, 1.4f);
                SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(3.0)).add(0, 1.3, 0), 0xFF88CCFF, 2.4f);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7f, 1.4f);
                sp.getCooldowns().addCooldown(this, 64);
            }
            case CTARNIDD_STAFF -> {
                for (int i = -1; i <= 1; i++) {
                    SLFProjectileEntities.AbyssalOrb orb = new SLFProjectileEntities.AbyssalOrb(sl, sp);
                    orb.setPos(sp.getX() + look.x * 1.2, sp.getEyeY() - 0.2, sp.getZ() + look.z * 1.2);
                    Vec3 dir = look.yRot(i * 0.22f);
                    orb.shoot(dir.x, dir.y, dir.z, 1.45f, 0.4f);
                    sl.addFreshEntity(orb);
                }
                SLFNetwork.sendVfxBurst(sp, 3, sp.position(), 0xFFC080FF, 1.8f);
                SLFNetwork.sendSlashVfx(sp, sp.position().add(look.scale(2.2)).add(0, 1.2, 0), 0xFFAA70FF, 1.7f);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.0f, 0.9f);
                sp.getCooldowns().addCooldown(this, 48);
            }
        }
        SLFNetwork.syncPlayer(sp);
    }

    private void sweepDamage(ServerLevel sl, ServerPlayer sp, double range, float dmg, double knock) {
        AABB box = sp.getBoundingBox().inflate(range, 2.5, range);
        Vec3 forward = sp.getLookAngle().normalize();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en != sp && en.isAlive())) {
            Vec3 to = e.position().subtract(sp.position());
            if (to.lengthSqr() <= range * range && (to.lengthSqr() < 9.0 || to.normalize().dot(forward) > 0.1)) {
                e.hurt(sp.damageSources().playerAttack(sp), dmg);
                if (knock > 0 && to.lengthSqr() > 0.01) {
                    Vec3 n = to.normalize();
                    e.push(n.x * knock * 0.45, 0.22, n.z * knock * 0.45);
                }
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("\u00a77" + kind.tooltip));
        tips.add(Component.literal("\u00a7bRight-Click: \u00a7fWeapon Signature Skill"));
        tips.add(Component.literal("\u00a7bR: \u00a7fVorpal Dash  \u00a7eG: \u00a7fTwin Moon  \u00a7aZ: \u00a7fSky Parry  \u00a7dC: \u00a7fTempest"));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return SLFWeaponItemRenderer.getInstance();
            }
        });
    }
}

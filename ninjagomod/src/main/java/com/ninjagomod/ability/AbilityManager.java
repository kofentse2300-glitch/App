package com.ninjagomod.ability;

import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.data.NinjagoSkill;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.data.QuestStage;
import com.ninjagomod.entity.ElementalProjectileEntity;
import com.ninjagomod.entity.LegoNpcEntity;
import com.ninjagomod.entity.SpinjitzuTornadoEntity;
import com.ninjagomod.item.GoldenWeaponItem;
import com.ninjagomod.network.C2SUseAbilityPacket;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.network.S2CPlayPlayerAnimPacket;
import com.ninjagomod.registry.ModEntities;
import com.ninjagomod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

public final class AbilityManager {

    public static void executeAbility(ServerPlayer player, C2SUseAbilityPacket.Slot slot) {
        PlayerNinjagoData data = NinjagoCapability.get(player);
        if (slot == C2SUseAbilityPacket.Slot.WEAPON_RMB) {
            if (player.getMainHandItem().getItem() instanceof GoldenWeaponItem gw) {
                executeWeaponSkill(player, gw);
            }
            return;
        }

        NinjagoElement elem = data.getActiveElement();
        if (elem == NinjagoElement.NONE) {
            player.displayClientMessage(Component.literal("Open your Book of Spinjitzu to choose an Element first!").withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        float dmgScale = NinjagoConfig.SERVER.damageMultiplier.get().floatValue()
                * (data.hasSkill(NinjagoSkill.ELEMENTAL_SURGE) ? 1.35F : 1.0F);
        float cdScale = data.hasSkill(NinjagoSkill.ELEMENTAL_SURGE) ? 0.80F : 1.0F;

        switch (slot) {
            case ABILITY_R -> {
                if (data.getCdR() > 0) {
                    notifyCooldown(player, "R", data.getCdR());
                    return;
                }
                int cd = Math.max(10, Math.round(NinjagoConfig.SERVER.cooldownR.get() * cdScale));
                data.setCdR(cd);
                castPrimaryBlast(player, elem, NinjagoConfig.SERVER.abilityRBaseDamage.get().floatValue() * dmgScale);
            }
            case ABILITY_Z -> {
                if (data.getCdZ() > 0) {
                    notifyCooldown(player, "Z", data.getCdZ());
                    return;
                }
                int cd = Math.max(10, Math.round(NinjagoConfig.SERVER.cooldownZ.get() * cdScale));
                data.setCdZ(cd);
                castMobilityCounter(player, data, elem, NinjagoConfig.SERVER.abilityZBaseDamage.get().floatValue() * dmgScale);
            }
            case ABILITY_G -> {
                if (data.getCdG() > 0) {
                    notifyCooldown(player, "G", data.getCdG());
                    return;
                }
                int cd = Math.max(15, Math.round(NinjagoConfig.SERVER.cooldownG.get() * cdScale));
                data.setCdG(cd);
                castUltimateArt(player, elem, NinjagoConfig.SERVER.abilityGBaseDamage.get().floatValue() * dmgScale);
            }
            case SPINJITZU_C -> {
                if (data.getCdC() > 0) {
                    notifyCooldown(player, "Spinjitzu [C]", data.getCdC());
                    return;
                }
                int cd = Math.max(15, Math.round(NinjagoConfig.SERVER.cooldownSpinjitzu.get() * cdScale));
                data.setCdC(cd);
                activateSpinjitzu(player, data, elem, dmgScale);
            }
            default -> {}
        }
        ModNetwork.syncPlayerData(player);
    }

    private static void castPrimaryBlast(ServerPlayer player, NinjagoElement elem, float damage) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        playAnim(player, "element_cast", 14);

        if (elem == NinjagoElement.GOLDEN) {
            for (int i = -1; i <= 1; i++) {
                Vec3 dir = look.yRot(i * 0.16F);
                spawnProjectile(level, player, elem, false, damage * 0.75F, dir.scale(1.45D));
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85F, 1.5F);
        } else if (elem == NinjagoElement.LIGHTNING) {
            spawnProjectile(level, player, elem, false, damage, look.scale(1.8D));
            Vec3 strikePos = player.position().add(look.scale(6.5D));
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(strikePos.x, strikePos.y, strikePos.z);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
            damageArea(level, player, strikePos, 3.2D, damage * 0.85F, elem, false);
        } else {
            spawnProjectile(level, player, elem, false, damage, look.scale(1.45D));
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8F, 1.15F);
        }
        SpinjitzuTornadoEntity.spawnElementBurst(level, player.getEyePosition().add(look.scale(1.2)), elem, false, 14);
    }

    private static void castMobilityCounter(ServerPlayer player, PlayerNinjagoData data, NinjagoElement elem, float damage) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        boolean airjitzu = data.hasSkill(NinjagoSkill.AIRJITZU_STEP) || elem == NinjagoElement.GOLDEN;

        double boost = elem == NinjagoElement.LIGHTNING ? 1.75D : 1.35D;
        double lift = airjitzu ? 0.78D : 0.42D;
        player.setDeltaMovement(look.x * boost, Math.max(player.getDeltaMovement().y, 0.0D) + lift, look.z * boost);
        player.hurtMarked = true;
        data.setAirjitzuImmuneTicks(airjitzu ? 80 : 35);

        playAnim(player, "airjitzu_dash", 16);
        SpinjitzuTornadoEntity.spawnElementBurst(level, player.position().add(0, 0.8, 0), elem, false, 20);
        damageArea(level, player, player.position(), 3.6D, damage, elem, false);
        level.playSound(null, player.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.9F, 1.25F);
    }

    private static void castUltimateArt(ServerPlayer player, NinjagoElement elem, float damage) {
        ServerLevel level = player.serverLevel();
        playAnim(player, "ground_slam", 20);

        Vec3 center = player.position();
        double radius = elem == NinjagoElement.GOLDEN ? 8.5D : 6.5D;
        SpinjitzuTornadoEntity.spawnElementBurst(level, center.add(0, 1.0, 0), elem, false, 42);
        damageArea(level, player, center, radius, damage, elem, false);

        if (elem == NinjagoElement.LIGHTNING || elem == NinjagoElement.GOLDEN) {
            for (int i = 0; i < 4; i++) {
                double a = i * (Math.PI / 2.0D);
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(center.x + Math.cos(a) * 3.5, center.y, center.z + Math.sin(a) * 3.5);
                    bolt.setVisualOnly(true);
                    level.addFreshEntity(bolt);
                }
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
    }

    private static void activateSpinjitzu(ServerPlayer player, PlayerNinjagoData data, NinjagoElement elem, float dmgScale) {
        ServerLevel level = player.serverLevel();
        int duration = NinjagoConfig.SERVER.spinjitzuDurationTicks.get();
        if (data.hasSkill(NinjagoSkill.SPINJITZU_MASTERY)) {
            duration = Math.round(duration * 1.4F);
        }
        float radius = data.hasSkill(NinjagoSkill.SPINJITZU_MASTERY) ? 4.4F : 3.4F;
        float tickDmg = NinjagoConfig.SERVER.spinjitzuTickDamage.get().floatValue() * dmgScale;

        data.setSpinjitzuTicks(duration);
        SpinjitzuTornadoEntity tornado = ModEntities.SPINJITZU_TORNADO.get().create(level);
        if (tornado != null) {
            tornado.configure(player, elem, false, duration, tickDmg, radius);
            level.addFreshEntity(tornado);
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1, false, false));
        playAnim(player, "spinjitzu_spin", duration);
        level.playSound(null, player.blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.8F, 1.35F);

        if (data.getQuestStage() == QuestStage.TRAIN_SPINJITZU) {
            data.addMasteryXp(35);
        }
    }

    public static void executeWeaponSkill(ServerPlayer player, GoldenWeaponItem weapon) {
        PlayerNinjagoData data = NinjagoCapability.get(player);
        if (data.getCdWeapon() > 0) {
            notifyCooldown(player, "Weapon Skill", data.getCdWeapon());
            return;
        }
        float cdScale = data.hasSkill(NinjagoSkill.ELEMENTAL_SURGE) ? 0.80F : 1.0F;
        data.setCdWeapon(Math.max(10, Math.round(NinjagoConfig.SERVER.cooldownWeapon.get() * cdScale)));

        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle().normalize();
        float dmgMult = NinjagoConfig.SERVER.damageMultiplier.get().floatValue();

        // Four-Arms Quad-Weapon Barrage if Four-Arms mode is active and player holds all 4 Golden Weapons!
        if (data.isFourArmsActive() && hasAllFourGoldenWeapons(player)) {
            float baseDmg = NinjagoConfig.SERVER.goldenWeaponSkillDamage.get().floatValue() * dmgMult;
            playAnim(player, "fire_slash", 18);
            spawnProjectile(level, player, NinjagoElement.FIRE, false, baseDmg * 0.85F, look.yRot(-0.18F).scale(1.45));
            spawnProjectile(level, player, NinjagoElement.LIGHTNING, false, baseDmg * 0.85F, look.yRot(0.18F).scale(1.75));
            spawnProjectile(level, player, NinjagoElement.ICE, false, baseDmg * 0.85F, look.yRot(-0.07F).scale(1.55));
            damageArea(level, player, player.position().add(look.scale(2.5)), 4.6D, baseDmg, NinjagoElement.EARTH, false);
            SpinjitzuTornadoEntity.spawnElementBurst(level, player.position().add(0, 1.0, 0), NinjagoElement.GOLDEN, false, 30);
            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_BREAK_BLOCK, SoundSource.PLAYERS, 0.9F, 1.3F);
            player.displayClientMessage(Component.literal("FOUR-ARMS QUAD WEAPON BARRAGE!").withStyle(ChatFormatting.GOLD), true);
            ModNetwork.syncPlayerData(player);
            return;
        }

        if (weapon.isDarkWeapon()) {
            float dmg = NinjagoConfig.SERVER.megaWeaponSkillDamage.get().floatValue() * dmgMult;
            playAnim(player, "fire_slash", 18);
            spawnProjectile(level, player, NinjagoElement.NONE, true, dmg, look.scale(1.5D));
            damageArea(level, player, player.position().add(look.scale(3.0)), 4.5D, dmg * 0.7F, NinjagoElement.NONE, true);
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7F, 1.2F);
        } else if (weapon.isMegaWeapon()) {
            float dmg = NinjagoConfig.SERVER.megaWeaponSkillDamage.get().floatValue() * dmgMult;
            playAnim(player, "fire_slash", 18);
            for (int i = -1; i <= 1; i++) {
                spawnProjectile(level, player, NinjagoElement.GOLDEN, false, dmg * 0.75F, look.yRot(i * 0.14F).scale(1.6D));
            }
            damageArea(level, player, player.position(), 5.0D, dmg * 0.65F, NinjagoElement.GOLDEN, false);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0F, 1.4F);
        } else {
            float dmg = NinjagoConfig.SERVER.goldenWeaponSkillDamage.get().floatValue() * dmgMult;
            NinjagoElement elem = weapon.getElement();
            playAnim(player, elem == NinjagoElement.EARTH ? "ground_slam" : "fire_slash", 16);
            if (elem == NinjagoElement.ICE) {
                for (int i = -1; i <= 1; i++) {
                    spawnProjectile(level, player, elem, false, dmg * 0.6F, look.yRot(i * 0.15F).scale(1.65D));
                }
            } else if (elem == NinjagoElement.EARTH) {
                damageArea(level, player, player.position(), 4.5D, dmg, elem, false);
                SpinjitzuTornadoEntity.spawnElementBurst(level, player.position().add(0, 0.5, 0), elem, false, 24);
            } else {
                spawnProjectile(level, player, elem, false, dmg, look.scale(1.5D));
            }
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 1.15F);
        }

        ModNetwork.syncPlayerData(player);
    }

    public static boolean hasAllFourGoldenWeapons(ServerPlayer player) {
        return hasItem(player, ModItems.SWORD_OF_FIRE.get())
                && hasItem(player, ModItems.NUNCHUCKS_OF_LIGHTNING.get())
                && hasItem(player, ModItems.SCYTHE_OF_QUAKES.get())
                && hasItem(player, ModItems.SHURIKENS_OF_ICE.get());
    }

    public static boolean hasItem(ServerPlayer player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) return true;
        }
        return false;
    }

    private static void spawnProjectile(ServerLevel level, ServerPlayer owner, NinjagoElement elem, boolean dark, float dmg, Vec3 vel) {
        ElementalProjectileEntity proj = ModEntities.ELEMENTAL_PROJECTILE.get().create(level);
        if (proj != null) {
            proj.configure(owner, elem, dark, dmg, vel);
            level.addFreshEntity(proj);
        }
    }

    private static void damageArea(ServerLevel level, ServerPlayer attacker, Vec3 center, double radius,
                                   float damage, NinjagoElement elem, boolean dark) {
        AABB box = new AABB(center.x - radius, center.y - 2.0, center.z - radius,
                center.x + radius, center.y + 3.0, center.z + radius);
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity le : list) {
            if (le == attacker) continue;
            if (le instanceof LegoNpcEntity npc && npc.getRole() != LegoNpcEntity.NpcRole.TRAINING_DUMMY) continue;
            le.hurt(level.damageSources().playerAttack(attacker), damage);
            if (dark) {
                le.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
            } else if (elem == NinjagoElement.FIRE || elem == NinjagoElement.GOLDEN) {
                le.setSecondsOnFire(4);
            } else if (elem == NinjagoElement.ICE) {
                le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
            } else if (elem == NinjagoElement.EARTH) {
                le.push(0.0, 0.52, 0.0);
            }
        }
    }

    private static void playAnim(ServerPlayer player, String animName, int holdTicks) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CPlayPlayerAnimPacket(player.getUUID(), animName, holdTicks));
    }

    private static void notifyCooldown(ServerPlayer player, String name, int ticks) {
        float secs = ticks / 20.0F;
        player.displayClientMessage(Component.literal(String.format("%s cooling down (%.1fs)", name, secs)).withStyle(ChatFormatting.RED), true);
    }

    private AbilityManager() {}
}

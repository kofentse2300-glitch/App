package com.devilfruitsmod.system;

import com.devilfruitsmod.core.AbilityDef;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.core.PlayerFruitState;
import com.devilfruitsmod.core.VfxType;
import com.devilfruitsmod.network.ModNetwork;
import com.devilfruitsmod.network.S2CSpawnVfxPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

import static com.devilfruitsmod.network.S2CSpawnVfxPacket.*;

/**
 * Bespoke server-side execution for all 32 Gum-Gum / Nika abilities.
 * Syncs hit frames, multi-hit barrages, homing Culverin bends, Rocket slingshots,
 * Lightning Grab bolts, Gigant scale toggle, and terrain destruction with smooth 3D mesh VFX.
 */
public final class AbilityExecutor {
    private static final int SKIN_RUBBER = 0xFFF0C6A6;
    private static final int SKIN_G2 = 0xFFF699A2;
    private static final int HAKI_BLACK = 0xFF1A141A;
    private static final int HAKI_CRIMSON = 0xFFCC1F36;
    private static final int FLAME_GOLD = 0xFFFFB838;
    private static final int FLAME_RED = 0xFFFF3A1F;
    private static final int NIKA_WHITE = 0xFFFAFBFD;
    private static final int NIKA_GOLD = 0xFFF7D166;
    private static final int CONQ_RED = 0xFFE6193C;
    private static final int LIGHTNING_GOLD = 0xFFFFE76A;

    public static void execute(ServerLevel level, Player player, PlayerFruitState st, AbilityDef def) {
        float dmgMult = st.isGigant() ? 1.38f : 1.0f;
        float dmg = def.damage() * dmgMult;
        double range = def.range() * (st.isGigant() ? 1.25 : 1.0);
        double rad = def.hitRadius() * (st.isGigant() ? 1.30 : 1.0);

        switch (def.id()) {
            // ================= BASE (NO GEAR) =================
            case "pistol" -> {
                play(level, player, SoundEvents.FISHING_BOBBER_THROW, 0.9f, 0.72f);
                schedule(player, 3, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.STRETCH_FIST, player, eye, tip, 0.56f, 10, SKIN_RUBBER, 0xFFFFFFFF, FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0f, 1.15f);
                    hitLine(level, player, eye, tip, rad, dmg, 1.15, false, false, 0);
                    ring(level, player, tip, look, 1.6f, 7, 0xFFFFFFFF, SKIN_RUBBER, 0);
                });
            }
            case "bazooka" -> {
                play(level, player, SoundEvents.SLIME_JUMP, 0.8f, 0.8f);
                schedule(player, 4, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.TWIN_PALM, player, eye, tip, 0.92f, 12, SKIN_RUBBER, 0xFFFFFFFF, FLAG_RIGHT_HAND | FLAG_LEFT_HAND);
                    play(level, player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.1f, 0.82f);
                    hitLine(level, player, eye, tip, rad, dmg, 2.35, false, false, 0);
                    ring(level, player, tip, look, 3.0f, 10, 0xFFFFFFFF, SKIN_RUBBER, 0);
                    DevilFruitManager.shake(player, 2.2f, 7, 0, 0);
                });
            }
            case "gatling" -> {
                Vec3 eye0 = origin(player);
                Vec3 look0 = player.getLookAngle().normalize();
                vfx(level, VfxType.GATLING_BARRAGE, player, eye0, eye0.add(look0.scale(range)), 0.72f, 15, SKIN_RUBBER, 0xFFFFFFFF, 0);
                for (int i = 0; i < 6; i++) {
                    final int idx = i;
                    schedule(player, 1 + i * 2, () -> {
                        Vec3 e = origin(player);
                        Vec3 l = player.getLookAngle().normalize();
                        play(level, player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.65f, 1.05f + (idx % 3) * 0.14f);
                        hitLine(level, player, e, e.add(l.scale(range)), rad, dmg / 6.0f, 0.22, false, false, 0);
                    });
                }
            }
            case "rifle" -> {
                play(level, player, SoundEvents.TRIDENT_THROW, 0.9f, 1.25f);
                schedule(player, 5, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.RIFLE_SPIRAL, player, eye, tip, 0.74f, 12, SKIN_RUBBER, 0xFFFFFFFF, FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.IRON_GOLEM_ATTACK, 0.9f, 1.25f);
                    hitLine(level, player, eye, tip, rad, dmg, 1.55, false, false, 0);
                    if (hitBlock(level, player, eye, look, range)) {
                        TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 4);
                    }
                    DevilFruitManager.shake(player, 2.0f, 7, 0, 0);
                });
            }
            case "rocket" -> launchRocket(level, player, st, range, 2.15, dmg, SKIN_RUBBER, 0xFFFFFFFF, 0);

            // ================= GEAR 2 =================
            case "jet_pistol" -> {
                // Micro Soru blink forward!
                Vec3 look = player.getLookAngle().normalize();
                Vec3 eye = origin(player);
                Vec3 tip = rayEnd(level, player, eye, look, range);
                lunge(player, look, 0.65, 0.08);
                vfx(level, VfxType.JET_STREAK, player, eye, tip, 0.68f, 8, SKIN_G2, 0xFFFFFFFF, FLAG_RIGHT_HAND);
                play(level, player, SoundEvents.TRIDENT_THROW, 1.0f, 1.65f);
                hitLine(level, player, eye, tip, rad, dmg, 1.45, false, false, 0);
                ring(level, player, tip, look, 2.1f, 7, 0xFFFFFFFF, 0xFFFF9AA8, 0);
                DevilFruitManager.shake(player, 1.4f, 5, 0, 0);
            }
            case "jet_bazooka" -> {
                Vec3 look0 = player.getLookAngle().normalize();
                lunge(player, look0, 0.78, 0.12);
                schedule(player, 2, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.TWIN_PALM, player, eye, tip, 1.15f, 10, SKIN_G2, 0xFFFFB5C0, FLAG_RIGHT_HAND | FLAG_LEFT_HAND);
                    vfx(level, VfxType.JET_STREAK, player, eye, tip, 0.95f, 8, 0xFFFFFFFF, 0xFFFF8A9B, 0);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 0.7f, 1.45f);
                    hitLine(level, player, eye, tip, rad, dmg, 2.85, false, false, 0);
                    ring(level, player, tip, look, 3.8f, 9, 0xFFFFFFFF, 0xFFFF96A6, 0);
                    DevilFruitManager.shake(player, 2.5f, 7, 0, 0);
                });
            }
            case "jet_gatling" -> {
                Vec3 eye0 = origin(player);
                Vec3 look0 = player.getLookAngle().normalize();
                vfx(level, VfxType.GATLING_BARRAGE, player, eye0, eye0.add(look0.scale(range)), 0.92f, 14, SKIN_G2, 0xFFFFC0CA, 0);
                vfx(level, VfxType.STEAM_PUFF, player, eye0, eye0.add(0, 1, 0), 1.4f, 14, 0xFFFFFFFF, 0xFFFFC6D0, 0);
                for (int i = 0; i < 8; i++) {
                    final int idx = i;
                    schedule(player, i, () -> {
                        Vec3 e = origin(player);
                        Vec3 l = player.getLookAngle().normalize();
                        if (idx % 2 == 0) play(level, player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.75f, 1.45f + (idx % 3) * 0.12f);
                        hitLine(level, player, e, e.add(l.scale(range)), rad, dmg / 8.0f, 0.25, false, false, 0);
                    });
                }
            }
            case "jet_rocket" -> launchRocket(level, player, st, range, 2.85, dmg, SKIN_G2, 0xFFFFC2CC, 0);
            case "red_hawk" -> {
                play(level, player, SoundEvents.FIRECHARGE_USE, 1.15f, 0.85f);
                vfx(level, VfxType.STEAM_PUFF, player, origin(player), origin(player).add(0, 1, 0), 1.3f, 12, FLAME_GOLD, FLAME_RED, FLAG_FLAME);
                schedule(player, 7, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    lunge(player, look, 1.25, 0.18);
                    vfx(level, VfxType.RED_HAWK_FLAME, player, eye, tip, 1.35f, 16, FLAME_RED, FLAME_GOLD, FLAG_HAKI | FLAG_FLAME | FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.15f, 0.92f);
                    play(level, player, SoundEvents.BLAZE_SHOOT, 1.1f, 0.78f);
                    hitLine(level, player, eye, tip, rad, dmg, 2.25, true, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), true, 10);
                    ring(level, player, tip, look, 5.2f, 14, FLAME_GOLD, FLAME_RED, FLAG_FLAME);
                    sparseParticles(level, ParticleTypes.FLAME, tip, 14, 1.6, 0.18);
                    DevilFruitManager.shake(player, 3.8f, 12, 2, 0xFFFFC866);
                });
            }

            // ================= GEAR 3 =================
            case "elephant_gun" -> {
                play(level, player, SoundEvents.PUFFER_FISH_BLOW_UP, 0.95f, 0.65f);
                schedule(player, 5, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.GIANT_FIST_SLAM, player, eye, tip, 2.35f, 16, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.IRON_GOLEM_ATTACK, 1.2f, 0.58f);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 0.9f, 0.72f);
                    hitLine(level, player, eye, tip, rad, dmg, 2.15, false, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 12);
                    ring(level, player, tip, look, 5.2f, 14, HAKI_CRIMSON, HAKI_BLACK, FLAG_HAKI);
                    DevilFruitManager.shake(player, 4.0f, 12, 0, 0);
                });
            }
            case "elephant_gatling" -> {
                Vec3 eye0 = origin(player);
                Vec3 look0 = player.getLookAngle().normalize();
                vfx(level, VfxType.GATLING_BARRAGE, player, eye0, eye0.add(look0.scale(range)), 2.2f, 18, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI);
                for (int i = 0; i < 6; i++) {
                    final int idx = i;
                    schedule(player, 2 + i * 3, () -> {
                        Vec3 e = origin(player);
                        Vec3 l = player.getLookAngle().normalize();
                        Vec3 right = l.cross(new Vec3(0, 1, 0));
                        if (right.lengthSqr() < 0.001) right = new Vec3(1, 0, 0);
                        right = right.normalize();
                        double off = ((idx % 2 == 0) ? 1.0 : -1.0) * (0.9 + (idx % 3) * 0.45);
                        Vec3 tip = rayEnd(level, player, e, l, range * 0.85).add(right.scale(off));
                        vfx(level, VfxType.GIANT_FIST_SLAM, player, e, tip, 1.85f, 8, HAKI_BLACK, HAKI_CRIMSON,
                                FLAG_HAKI | (idx % 2 == 0 ? FLAG_RIGHT_HAND : FLAG_LEFT_HAND));
                        play(level, player, SoundEvents.GENERIC_EXPLODE, 0.72f, 0.65f + (idx % 2) * 0.1f);
                        hitLine(level, player, e, tip, rad, dmg / 6.0f, 0.65, false, false, 0);
                        if (idx % 2 == 0) TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 5);
                        DevilFruitManager.shake(player, 2.2f, 5, 0, 0);
                    });
                }
            }
            case "giant_axe" -> {
                play(level, player, SoundEvents.PUFFER_FISH_BLOW_UP, 1.05f, 0.58f);
                Vec3 look0 = player.getLookAngle().normalize();
                player.setDeltaMovement(look0.x * 0.55, 0.92, look0.z * 0.55);
                player.hurtMarked = true;
                schedule(player, 10, () -> {
                    player.setDeltaMovement(0, -1.65, 0);
                    player.hurtMarked = true;
                });
                schedule(player, 13, () -> {
                    Vec3 look = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
                    if (look.lengthSqr() < 0.001) look = new Vec3(0, 0, 1);
                    Vec3 impact = rayGround(level, player, player.position().add(look.normalize().scale(4.2)).add(0, 4.0, 0));
                    vfx(level, VfxType.GIANT_AXE_LEG, player, player.position().add(0, 1.2, 0), impact, 3.2f, 18, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_KICK);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.35f, 0.55f);
                    play(level, player, SoundEvents.ANVIL_LAND, 0.85f, 0.52f);
                    hitSphere(level, player, impact, rad, dmg, 1.85, false, false, 0);
                    TerrainBreaker.carveCrater(level, impact, def.terrainRadius(), false, 15);
                    ring(level, player, impact.add(0, 0.2, 0), new Vec3(0, 1, 0), 7.2f, 16, HAKI_CRIMSON, 0xFFFFFFFF, FLAG_HAKI);
                    DevilFruitManager.shake(player, 5.2f, 14, 2, 0xFF140D12);
                });
            }
            case "grizzly_magnum" -> {
                play(level, player, SoundEvents.PUFFER_FISH_BLOW_UP, 1.05f, 0.55f);
                schedule(player, 6, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.TWIN_PALM, player, eye, tip, 2.45f, 18, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_RIGHT_HAND | FLAG_LEFT_HAND);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 0.85f, 0.68f);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.2f, 0.62f);
                    hitLine(level, player, eye, tip, rad, dmg, 3.15, false, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 14);
                    ring(level, player, tip, look, 7.0f, 16, HAKI_CRIMSON, 0xFFFFFFFF, FLAG_HAKI);
                    DevilFruitManager.shake(player, 4.8f, 14, 0, 0);
                });
            }
            case "red_roc" -> {
                play(level, player, SoundEvents.FIRECHARGE_USE, 1.25f, 0.65f);
                Vec3 look0 = player.getLookAngle().normalize();
                player.setDeltaMovement(look0.x * 0.5, 0.88, look0.z * 0.5);
                player.hurtMarked = true;
                schedule(player, 10, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.GIANT_FIST_SLAM, player, eye, tip, 3.4f, 20, HAKI_BLACK, FLAME_GOLD, FLAG_HAKI | FLAG_FLAME | FLAG_LIGHTNING | FLAG_RIGHT_HAND);
                    vfx(level, VfxType.RED_HAWK_FLAME, player, eye, tip, 2.2f, 18, FLAME_RED, FLAME_GOLD, FLAG_FLAME);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.45f, 0.55f);
                    play(level, player, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.1f, 0.72f);
                    hitSphere(level, player, tip, rad, dmg, 2.55, true, false, 0);
                    hitLine(level, player, eye, tip, rad * 0.65, dmg * 0.45f, 1.2, true, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), true, 16);
                    ring(level, player, tip, look, 8.2f, 18, FLAME_GOLD, FLAME_RED, FLAG_FLAME);
                    sparseParticles(level, ParticleTypes.FLAME, tip, 20, 2.6, 0.22);
                    DevilFruitManager.shake(player, 5.8f, 16, 2, 0xFFFFB24A);
                });
            }

            // ================= GEAR 4: BOUNCE-MAN =================
            case "kong_gun" -> {
                play(level, player, SoundEvents.PISTON_CONTRACT, 1.1f, 0.65f);
                schedule(player, 5, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.GIANT_FIST_SLAM, player, eye, tip, 2.25f, 15, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.PISTON_EXTEND, 1.15f, 0.55f);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 0.72f, 0.85f);
                    hitLine(level, player, eye, tip, rad, dmg, 2.95, false, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 11);
                    ring(level, player, eye.add(look.scale(2.0)), look, 3.2f, 10, 0xFFFFFFFF, HAKI_CRIMSON, FLAG_HAKI);
                    ring(level, player, tip, look, 5.8f, 14, HAKI_CRIMSON, 0xFFFFFFFF, FLAG_HAKI);
                    DevilFruitManager.shake(player, 4.2f, 12, 0, 0);
                });
            }
            case "king_kong_gun" -> {
                play(level, player, SoundEvents.PUFFER_FISH_BLOW_UP, 1.3f, 0.45f);
                play(level, player, SoundEvents.WARDEN_HEARTBEAT, 1.3f, 0.65f);
                player.setDeltaMovement(0, 0.95, 0);
                player.hurtMarked = true;
                // Dramatic charge-up colossal fist held overhead!
                Vec3 eye0 = origin(player);
                vfx(level, VfxType.CLOUD_BURST, player, eye0, eye0.add(0, 1, 0), 4.6f, 16, 0xFFFFFFFF, HAKI_CRIMSON, 0);
                schedule(player, 15, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.GIANT_FIST_SLAM, player, eye, tip, 5.2f, 24, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_LIGHTNING | FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 1.35f, 0.55f);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.6f, 0.45f);
                    hitSphere(level, player, tip, rad, dmg, 3.8, false, false, 20);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 20);
                    ring(level, player, tip, look, 11.5f, 20, HAKI_CRIMSON, 0xFFFFFFFF, FLAG_HAKI | FLAG_LIGHTNING);
                    ring(level, player, tip, new Vec3(0, 1, 0), 10.5f, 22, 0xFFFFFFFF, HAKI_CRIMSON, 0);
                    DevilFruitManager.shake(player, 7.5f, 20, 3, 0xFF1A090F);
                });
            }
            case "kong_gatling" -> {
                Vec3 eye0 = origin(player);
                Vec3 look0 = player.getLookAngle().normalize();
                vfx(level, VfxType.GATLING_BARRAGE, player, eye0, eye0.add(look0.scale(range)), 2.1f, 17, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI);
                for (int i = 0; i < 6; i++) {
                    final int idx = i;
                    schedule(player, 2 + i * 2, () -> {
                        Vec3 e = origin(player);
                        Vec3 l = player.getLookAngle().normalize();
                        Vec3 tip = rayEnd(level, player, e, l, range * 0.9);
                        play(level, player, SoundEvents.PISTON_EXTEND, 0.9f, 0.65f + (idx % 2) * 0.14f);
                        hitLine(level, player, e, tip, rad, dmg / 6.0f, 0.85, false, false, 0);
                        if (idx % 2 == 0) TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 5);
                    });
                }
            }
            case "leo_bazooka" -> {
                play(level, player, SoundEvents.PISTON_CONTRACT, 1.1f, 0.62f);
                schedule(player, 6, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.TWIN_PALM, player, eye, tip, 2.35f, 16, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_RIGHT_HAND | FLAG_LEFT_HAND);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 1.0f, 0.72f);
                    hitLine(level, player, eye, tip, rad, dmg, 3.85, false, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 12);
                    ring(level, player, tip, look, 7.6f, 16, 0xFFFFFFFF, HAKI_CRIMSON, FLAG_HAKI);
                    DevilFruitManager.shake(player, 4.8f, 13, 0, 0);
                });
            }
            case "culverin" -> fireCulverin(level, player, range, rad, dmg, 2, 1.05f, 16, 0);
            case "rhino_schneider" -> {
                play(level, player, SoundEvents.PISTON_EXTEND, 1.1f, 0.72f);
                schedule(player, 3, () -> {
                    Vec3 look = player.getLookAngle().normalize();
                    lunge(player, look, 2.35, 0.25);
                    st.setRocketTicks(12);
                    st.setRocketDamage(dmg * 0.45f);
                    Vec3 eye = origin(player);
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.RHINO_DROPKICK, player, eye, tip, 1.65f, 14, HAKI_BLACK, HAKI_CRIMSON, FLAG_HAKI | FLAG_KICK);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 0.95f, 0.85f);
                    hitLine(level, player, eye, tip, rad, dmg, 3.1, false, false, 0);
                    TerrainBreaker.carveCrater(level, eye.add(look.scale(Math.min(6.0, range * 0.5))), def.terrainRadius(), false, 8);
                    DevilFruitManager.shake(player, 3.5f, 10, 0, 0);
                });
            }

            // ================= GEAR 4: SNAKE-MAN =================
            case "jet_kong_gun" -> {
                Vec3 eye = origin(player);
                Vec3 look = player.getLookAngle().normalize();
                Vec3 tip = rayEnd(level, player, eye, look, range);
                lunge(player, look, 0.75, 0.08);
                vfx(level, VfxType.STRETCH_FIST, player, eye, tip, 1.45f, 10, HAKI_BLACK, 0xFFE01F4E, FLAG_HAKI | FLAG_SNAKE | FLAG_LIGHTNING | FLAG_RIGHT_HAND);
                vfx(level, VfxType.JET_STREAK, player, eye, tip, 1.1f, 8, 0xFFE01F4E, 0xFFFFFFFF, FLAG_SNAKE);
                play(level, player, SoundEvents.TRIDENT_THROW, 1.15f, 1.45f);
                hitLine(level, player, eye, tip, rad, dmg, 2.25, false, false, 0);
                TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 7);
                ring(level, player, tip, look, 4.2f, 10, 0xFFE01F4E, HAKI_BLACK, FLAG_HAKI);
                DevilFruitManager.shake(player, 2.8f, 8, 0, 0);
            }
            case "jet_culverin" -> fireCulverin(level, player, range, rad, dmg, 4, 0.95f, 14, FLAG_SNAKE | FLAG_LIGHTNING);
            case "jet_leo_bazooka" -> {
                Vec3 look0 = player.getLookAngle().normalize();
                lunge(player, look0, 1.25, 0.14);
                schedule(player, 3, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.TWIN_PALM, player, eye, tip, 1.85f, 13, HAKI_BLACK, 0xFFE01F4E, FLAG_HAKI | FLAG_SNAKE | FLAG_RIGHT_HAND | FLAG_LEFT_HAND);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 0.95f, 1.05f);
                    hitLine(level, player, eye, tip, rad, dmg, 3.6, false, false, 0);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 11);
                    ring(level, player, tip, look, 6.8f, 13, 0xFFE01F4E, 0xFFFFFFFF, FLAG_SNAKE);
                    DevilFruitManager.shake(player, 4.2f, 11, 0, 0);
                });
            }
            case "jet_organ" -> {
                Vec3 eye0 = origin(player);
                Vec3 look0 = player.getLookAngle().normalize();
                vfx(level, VfxType.JET_ORGAN_FAN, player, eye0, eye0.add(look0.scale(range)), 1.35f, 18, HAKI_BLACK, 0xFFE01F4E, FLAG_HAKI | FLAG_SNAKE);
                for (int i = 0; i < 8; i++) {
                    final int idx = i;
                    schedule(player, i * 2, () -> {
                        Vec3 e = origin(player);
                        Vec3 l = player.getLookAngle().normalize();
                        play(level, player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.35f + (idx % 4) * 0.12f);
                        hitLine(level, player, e, e.add(l.scale(range)), rad, dmg / 8.0f, 0.35, false, false, 0);
                    });
                }
            }
            case "jet_king_kong_gun" -> {
                play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 0.65f, 1.25f);
                player.setDeltaMovement(0, 0.88, 0);
                player.hurtMarked = true;
                schedule(player, 11, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    lunge(player, look, 1.55, 0.08);
                    vfx(level, VfxType.GIANT_FIST_SLAM, player, eye, tip, 4.5f, 20, HAKI_BLACK, 0xFFE61E54, FLAG_HAKI | FLAG_SNAKE | FLAG_LIGHTNING | FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 1.25f, 0.78f);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.5f, 0.58f);
                    hitSphere(level, player, tip, rad, dmg, 3.6, false, false, 15);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 18);
                    ring(level, player, tip, look, 10.5f, 18, 0xFFE61E54, 0xFFFFFFFF, FLAG_SNAKE | FLAG_LIGHTNING);
                    DevilFruitManager.shake(player, 6.8f, 18, 2, 0xFF1A0914);
                });
            }

            // ================= GEAR 5: SUN GOD NIKA =================
            case "dawn_whip" -> {
                play(level, player, SoundEvents.SLIME_JUMP, 1.0f, 1.25f);
                play(level, player, SoundEvents.ENDER_DRAGON_FLAP, 1.0f, 1.35f);
                Vec3 center = player.position().add(0, 1.0, 0);
                vfx(level, VfxType.DAWN_WHIP_ARC, player, center, center.add(player.getLookAngle().scale(range)), (float) range, 14, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA | FLAG_KICK);
                schedule(player, 4, () -> {
                    Vec3 c = player.position().add(0, 1.0, 0);
                    hitSphere(level, player, c, rad, dmg, 2.4, false, true, 16);
                    ring(level, player, c, new Vec3(0, 1, 0), (float) rad, 12, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA);
                    DevilFruitManager.shake(player, 2.8f, 9, 0, 0);
                });
            }
            case "dawn_rocket" -> {
                play(level, player, SoundEvents.SLIME_JUMP, 1.1f, 0.72f);
                schedule(player, 4, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 anchor = eye.subtract(look.scale(6.0));
                    vfx(level, VfxType.DAWN_ROCKET_COMET, player, eye, anchor, 1.85f, 16, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA);
                    lunge(player, look, 3.25, 0.30);
                    st.setRocketTicks(16);
                    st.setRocketDamage(dmg * 0.55f);
                    play(level, player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.25f, 0.85f);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 0.75f, 1.15f);
                    ring(level, player, eye, look, 4.6f, 14, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA);
                    DevilFruitManager.shake(player, 3.4f, 10, 0, 0);
                });
            }
            case "star_gun" -> {
                play(level, player, SoundEvents.PHANTOM_FLAP, 1.1f, 1.4f);
                schedule(player, 7, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    lunge(player, look, 1.15, 0.16);
                    vfx(level, VfxType.STAR_GUN_BURST, player, eye, tip, 2.4f, 20, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA | FLAG_LIGHTNING | FLAG_RIGHT_HAND);
                    play(level, player, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.15f, 1.15f);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 0.95f, 1.1f);
                    hitSphere(level, player, tip, rad, dmg, 2.95, false, true, 45);
                    hitLine(level, player, eye, tip, rad * 0.55, dmg * 0.35f, 1.0, false, true, 25);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), false, 8);
                    DevilFruitManager.shake(player, 5.0f, 14, 2, 0xFFFFFFFF);
                });
            }
            case "gigant" -> {
                if (st.isGigant()) {
                    st.setGigantTicks(0);
                    play(level, player, SoundEvents.PUFFER_FISH_BLOW_OUT, 1.1f, 0.8f);
                    player.displayClientMessage(Component.literal("Returned from Gigant size.").withStyle(ChatFormatting.WHITE), true);
                } else {
                    st.setGigantTicks(240); // 12 seconds (recast anytime to toggle off)
                    play(level, player, SoundEvents.PUFFER_FISH_BLOW_UP, 1.3f, 0.42f);
                    play(level, player, SoundEvents.WARDEN_HEARTBEAT, 1.3f, 0.65f);
                    vfx(level, VfxType.CLOUD_BURST, player, player.position().add(0, 1.5, 0), player.position().add(0, 2.5, 0), 6.2f, 20, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA);
                    player.displayClientMessage(Component.literal("Gomu Gomu no Gigant!").withStyle(ChatFormatting.GOLD), true);
                    DevilFruitManager.shake(player, 3.6f, 12, 0, 0);
                }
                DevilFruitManager.applyFormAttributes(player, st);
            }
            case "lightning_grab" -> {
                play(level, player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.9f, 1.35f);
                player.setDeltaMovement(0, 1.08, 0);
                player.hurtMarked = true;
                // Catch a shimmering sky bolt in hand!
                Vec3 skyTop = player.position().add(0, 22, 0);
                vfx(level, VfxType.LIGHTNING_STRIKE, player, skyTop, player.position().add(0, 2.4, 0), 1.05f, 10, LIGHTNING_GOLD, 0xFFFFFFFF, FLAG_LIGHTNING);
                schedule(player, 11, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    vfx(level, VfxType.LIGHTNING_SPEAR, player, eye, tip, 1.55f, 16, LIGHTNING_GOLD, 0xFFFFFFFF, FLAG_LIGHTNING | FLAG_NIKA);
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(tip.x, tip.y, tip.z);
                        bolt.setVisualOnly(true);
                        level.addFreshEntity(bolt);
                    }
                    play(level, player, SoundEvents.TRIDENT_THUNDER, 1.35f, 0.95f);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 1.25f, 0.78f);
                    hitSphere(level, player, tip, rad, dmg, 2.8, false, false, 30);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), true, 14);
                    ring(level, player, tip.add(0, 0.2, 0), new Vec3(0, 1, 0), 9.0f, 18, LIGHTNING_GOLD, 0xFFFFFFFF, FLAG_LIGHTNING);
                    sparseParticles(level, ParticleTypes.ELECTRIC_SPARK, tip, 16, 2.2, 0.25);
                    DevilFruitManager.shake(player, 6.0f, 16, 2, 0xFFFFF2A6);
                });
            }
            case "bajrang_gun" -> {
                play(level, player, SoundEvents.WARDEN_HEARTBEAT, 1.5f, 0.55f);
                play(level, player, SoundEvents.BELL_RESONATE, 1.2f, 0.75f);
                player.setDeltaMovement(0, 1.18, 0);
                player.hurtMarked = true;
                st.setInvulnTicks(Math.max(st.getInvulnTicks(), 28));
                Vec3 startEye = origin(player);
                Vec3 startLook = player.getLookAngle().normalize();
                Vec3 previewTip = rayEnd(level, player, startEye, startLook, range);
                // Show the colossal charging Bajrang fist descending over 34 ticks!
                vfx(level, VfxType.BAJRANG_COLOSSUS, player, startEye, previewTip, 8.8f, 34, HAKI_BLACK, CONQ_RED, FLAG_HAKI | FLAG_NIKA | FLAG_LIGHTNING | FLAG_RIGHT_HAND);
                schedule(player, 18, () -> {
                    Vec3 eye = origin(player);
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 tip = rayEnd(level, player, eye, look, range);
                    play(level, player, SoundEvents.WARDEN_SONIC_BOOM, 1.8f, 0.42f);
                    play(level, player, SoundEvents.GENERIC_EXPLODE, 2.0f, 0.38f);
                    play(level, player, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.6f, 0.65f);
                    hitSphere(level, player, tip, rad, dmg, 4.8, false, true, 50);
                    TerrainBreaker.carveCrater(level, tip, def.terrainRadius(), true, 24);
                    ring(level, player, tip.add(0, 0.3, 0), new Vec3(0, 1, 0), 15.5f, 26, CONQ_RED, NIKA_WHITE, FLAG_NIKA | FLAG_LIGHTNING);
                    vfx(level, VfxType.CLOUD_BURST, player, tip.add(0, 1.2, 0), tip.add(0, 2.2, 0), 13.5f, 28, NIKA_WHITE, NIKA_GOLD, FLAG_NIKA);
                    DevilFruitManager.shake(player, 9.5f, 26, 3, 0xFFFFFFFF);
                });
            }
            default -> {}
        }
    }

    private static void launchRocket(ServerLevel level, Player player, PlayerFruitState st,
                                     double range, double speed, float dmg, int colA, int colB, int flags) {
        Vec3 eye = origin(player);
        Vec3 look = player.getLookAngle().normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 anchor = (hit.getType() == HitResult.Type.BLOCK)
                ? hit.getLocation()
                : eye.add(look.scale(Math.min(range * 0.65, 16.0))).add(0, 2.0, 0);
        vfx(level, VfxType.ROCKET_TETHER, player, eye, anchor, 0.46f, 12, colA, colB, flags | FLAG_RIGHT_HAND | FLAG_LEFT_HAND);
        play(level, player, SoundEvents.FISHING_BOBBER_THROW, 1.0f, 0.68f);
        schedule(player, 3, () -> {
            Vec3 pull = anchor.subtract(player.position());
            Vec3 dir = pull.lengthSqr() > 0.2 ? pull.normalize() : player.getLookAngle().normalize();
            player.setDeltaMovement(dir.x * speed, Math.max(0.42, dir.y * speed + 0.28), dir.z * speed);
            player.hurtMarked = true;
            player.resetFallDistance();
            st.setRocketTicks(14);
            st.setRocketDamage(dmg);
            play(level, player, SoundEvents.SLIME_JUMP, 1.0f, 0.85f);
            ring(level, player, player.position().add(0, 0.9, 0), dir, 2.4f, 10, 0xFFFFFFFF, colA, flags);
        });
    }

    private static void fireCulverin(ServerLevel level, Player player, double range, double rad,
                                     float dmg, int bends, float scale, int dur, int flags) {
        play(level, player, SoundEvents.PISTON_EXTEND, 0.95f, 1.15f);
        schedule(player, 3, () -> {
            Vec3 eye = origin(player);
            Vec3 look = player.getLookAngle().normalize();
            // Lock onto nearest valid living target inside a generous forward cone!
            AABB box = player.getBoundingBox().inflate(range);
            LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, box,
                            e -> e != player && e.isAlive() && !e.isSpectator()
                                    && e.position().subtract(eye).normalize().dot(look) > 0.20)
                    .stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                    .orElse(null);
            Vec3 end = (target != null)
                    ? target.position().add(0, target.getBbHeight() * 0.55, 0)
                    : rayEnd(level, player, eye, look, range);
            int packedFlags = flags | FLAG_HAKI | FLAG_RIGHT_HAND | ((bends & 0x7) << 12);
            vfx(level, VfxType.CULVERIN_PYTHON, player, eye, end, scale, dur, HAKI_BLACK,
                    (flags & FLAG_SNAKE) != 0 ? 0xFFE01F4E : HAKI_CRIMSON, packedFlags);
            // Crisp rapid air-bend sonic pops
            for (int b = 1; b <= bends; b++) {
                final float pitch = 1.0f + b * 0.18f;
                schedule(player, b * 2, () -> play(level, player, SoundEvents.PHANTOM_FLAP, 0.7f, pitch));
            }
            schedule(player, Math.max(2, bends + 2), () -> {
                if (target != null && target.isAlive()) {
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().playerAttack(player), dmg);
                    Vec3 kb = target.position().subtract(player.position()).normalize().scale(1.65).add(0, 0.35, 0);
                    target.setDeltaMovement(target.getDeltaMovement().add(kb));
                    target.hurtMarked = true;
                    ring(level, player, target.position().add(0, target.getBbHeight() * 0.5, 0),
                            look, 3.0f, 10, 0xFFE01F4E, 0xFFFFFFFF, FLAG_HAKI);
                    play(level, player, SoundEvents.PLAYER_ATTACK_CRIT, 1.1f, 0.9f);
                } else {
                    hitSphere(level, player, end, rad, dmg, 1.4, false, false, 0);
                }
                DevilFruitManager.shake(player, 2.0f, 6, 0, 0);
            });
        });
    }

    private static Vec3 origin(Player player) {
        return player.getEyePosition().add(0, -0.22, 0);
    }

    private static Vec3 rayEnd(ServerLevel level, Player player, Vec3 start, Vec3 dir, double range) {
        Vec3 end = start.add(dir.scale(range));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
    }

    private static boolean hitBlock(ServerLevel level, Player player, Vec3 start, Vec3 dir, double range) {
        BlockHitResult hit = level.clip(new ClipContext(start, start.add(dir.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK;
    }

    private static Vec3 rayGround(ServerLevel level, Player player, Vec3 from) {
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(0, -18.0, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : from.add(0, -4.0, 0);
    }

    private static void lunge(Player player, Vec3 dir, double horiz, double up) {
        Vec3 d = dir.normalize();
        player.setDeltaMovement(d.x * horiz, Math.max(player.getDeltaMovement().y * 0.4, up), d.z * horiz);
        player.hurtMarked = true;
    }

    private static void hitLine(ServerLevel level, Player player, Vec3 a, Vec3 b, double rad,
                                float dmg, double kb, boolean ignite, boolean dizzy, int stunTicks) {
        Vec3 ab = b.subtract(a);
        double len2 = Math.max(0.0001, ab.lengthSqr());
        Vec3 dir = ab.normalize();
        AABB box = new AABB(a, b).inflate(rad + 1.0);
        DamageSource src = level.damageSources().playerAttack(player);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                en -> en != player && en.isAlive() && !en.isSpectator())) {
            Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
            double t = Math.max(0.0, Math.min(1.0, c.subtract(a).dot(ab) / len2));
            Vec3 closest = a.add(ab.scale(t));
            double effR = rad + e.getBbWidth() * 0.55;
            if (closest.distanceToSqr(c) <= effR * effR) {
                applyHit(e, src, dmg, dir, kb, ignite, dizzy, stunTicks);
            }
        }
    }

    private static void hitSphere(ServerLevel level, Player player, Vec3 center, double rad,
                                  float dmg, double kb, boolean ignite, boolean dizzy, int stunTicks) {
        AABB box = new AABB(center, center).inflate(rad + 1.0);
        DamageSource src = level.damageSources().playerAttack(player);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                en -> en != player && en.isAlive() && !en.isSpectator())) {
            Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
            double dist = c.distanceTo(center);
            if (dist <= rad + e.getBbWidth() * 0.5) {
                Vec3 dir = dist > 0.05 ? c.subtract(center).normalize() : player.getLookAngle().normalize();
                applyHit(e, src, dmg, dir, kb, ignite, dizzy, stunTicks);
            }
        }
    }

    private static void applyHit(LivingEntity e, DamageSource src, float dmg, Vec3 dir,
                                 double kb, boolean ignite, boolean dizzy, int stunTicks) {
        e.invulnerableTime = 0;
        e.hurt(src, dmg);
        if (ignite) e.setSecondsOnFire(5);
        if (stunTicks > 0) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, stunTicks, dizzy ? 4 : 2, false, false));
            if (dizzy) {
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, Math.min(14, stunTicks / 2), 1, false, false));
            }
        }
        e.setDeltaMovement(e.getDeltaMovement().add(dir.x * kb, 0.24 + kb * 0.16, dir.z * kb));
        e.hurtMarked = true;
    }

    private static void vfx(ServerLevel level, VfxType type, Player owner, Vec3 o, Vec3 t,
                            float scale, int dur, int colA, int colB, int flags) {
        ModNetwork.sendNear(level, o, 128, new S2CSpawnVfxPacket(
                type.ordinal(), owner.getId(), o.x, o.y, o.z, t.x, t.y, t.z, scale, dur, colA, colB, flags));
    }

    private static void ring(ServerLevel level, Player owner, Vec3 pos, Vec3 normal,
                             float scale, int dur, int colA, int colB, int flags) {
        Vec3 n = normal.lengthSqr() > 0.0001 ? normal.normalize() : new Vec3(0, 1, 0);
        vfx(level, VfxType.SHOCK_RING, owner, pos, n, scale, dur, colA, colB, flags);
    }

    private static void play(ServerLevel level, Player p, net.minecraft.sounds.SoundEvent sound, float vol, float pitch) {
        level.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, vol, pitch);
    }

    private static void sparseParticles(ServerLevel level, net.minecraft.core.particles.SimpleParticleType type,
                                        Vec3 pos, int count, double spread, double speed) {
        level.sendParticles(type, pos.x, pos.y, pos.z, count, spread, spread * 0.6, spread, speed);
    }

    private static void schedule(Player player, int delay, Runnable action) {
        ScheduledTaskQueue.schedule(delay, () -> {
            if (player.isAlive() && !player.isRemoved()) {
                action.run();
            }
        });
    }

    private AbilityExecutor() {}
}

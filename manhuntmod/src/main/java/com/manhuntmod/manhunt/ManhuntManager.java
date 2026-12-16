package com.manhuntmod.manhunt;

import com.manhuntmod.ModItems;
import com.manhuntmod.ModSounds;
import com.manhuntmod.network.ManhuntStatusPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public final class ManhuntManager {
    public static final String TAG_HUNTER = "ManhuntHunter";
    public static final String TAG_ROLE = "ManhuntRole";

    private ManhuntManager() {}

    public static void start(ServerPlayer actor) {
        ServerLevel level = actor.serverLevel();
        ManhuntSavedData data = ManhuntSavedData.get(level);
        if (data.state == ManhuntSavedData.State.PAUSED) {
            resume(actor);
            return;
        }
        data.state = ManhuntSavedData.State.ACTIVE;
        data.elapsedTicks = 0;
        data.wave = 1;
        data.setDirty();

        broadcast(actor.getServer(), Component.literal("[MANHUNT] HUNT INITIATED! Coordinated hunter squads are closing in!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        level.playSound(null, actor.blockPosition(), ModSounds.MANHUNT_START.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        spawnSquadAround(level, actor, data, 4 + data.difficulty * 2);
        syncAll(actor.getServer());
    }

    public static void pause(ServerPlayer actor) {
        ServerLevel level = actor.serverLevel();
        ManhuntSavedData data = ManhuntSavedData.get(level);
        if (data.state != ManhuntSavedData.State.ACTIVE) return;
        data.state = ManhuntSavedData.State.PAUSED;
        data.setDirty();

        // Freeze all active hunters
        for (ServerLevel sl : actor.getServer().getAllLevels()) {
            for (UUID id : data.hunterIds) {
                Entity e = sl.getEntity(id);
                if (e instanceof Mob mob) {
                    mob.setNoAi(true);
                    mob.setDeltaMovement(Vec3.ZERO);
                }
            }
        }
        broadcast(actor.getServer(), Component.literal("[MANHUNT] CHALLENGE PAUSED. Hunters frozen.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        level.playSound(null, actor.blockPosition(), ModSounds.MANHUNT_PAUSE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        syncAll(actor.getServer());
    }

    public static void resume(ServerPlayer actor) {
        ServerLevel level = actor.serverLevel();
        ManhuntSavedData data = ManhuntSavedData.get(level);
        if (data.state != ManhuntSavedData.State.PAUSED) return;
        data.state = ManhuntSavedData.State.ACTIVE;
        data.setDirty();

        for (ServerLevel sl : actor.getServer().getAllLevels()) {
            for (UUID id : data.hunterIds) {
                Entity e = sl.getEntity(id);
                if (e instanceof Mob mob) {
                    mob.setNoAi(false);
                }
            }
        }
        broadcast(actor.getServer(), Component.literal("[MANHUNT] CHALLENGE RESUMED!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        level.playSound(null, actor.blockPosition(), ModSounds.MANHUNT_START.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
        syncAll(actor.getServer());
    }

    public static void end(ServerPlayer actor) {
        ServerLevel level = actor.serverLevel();
        ManhuntSavedData data = ManhuntSavedData.get(level);
        data.state = ManhuntSavedData.State.IDLE;
        data.setDirty();

        for (ServerLevel sl : actor.getServer().getAllLevels()) {
            for (UUID id : new ArrayList<>(data.hunterIds)) {
                Entity e = sl.getEntity(id);
                if (e != null) e.discard();
            }
        }
        data.hunterIds.clear();
        broadcast(actor.getServer(), Component.literal("[MANHUNT] CHALLENGE ENDED. Survived " + (data.elapsedTicks / 20) + "s (Wave " + data.wave + ").").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        level.playSound(null, actor.blockPosition(), ModSounds.MANHUNT_END.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        syncAll(actor.getServer());
    }

    public static void setDifficulty(ServerPlayer actor, int diff) {
        ManhuntSavedData data = ManhuntSavedData.get(actor.serverLevel());
        data.difficulty = Mth.clamp(diff, 0, 2);
        data.setDirty();
        String label = switch (data.difficulty) {
            case 0 -> "Standard";
            case 1 -> "Relentless";
            default -> "Nightmare";
        };
        actor.displayClientMessage(Component.literal("Manhunt Intensity: " + label).withStyle(ChatFormatting.YELLOW), true);
        syncAll(actor.getServer());
    }

    public static void giveKit(ServerPlayer sp) {
        giveIfMissing(sp, new ItemStack(ModItems.MANHUNT_BUTTON.get()));
        giveIfMissing(sp, new ItemStack(ModItems.HUNTER_COMPASS.get()));
        giveIfMissing(sp, new ItemStack(ModItems.TACTICAL_MANUAL.get()));
        giveIfMissing(sp, new ItemStack(ModItems.MACHINE_GUN.get()));
        giveIfMissing(sp, new ItemStack(ModItems.RIOT_SHIELD.get()));
        sp.getInventory().add(new ItemStack(ModItems.AMMO_MAGAZINE.get(), 8));
        sp.displayClientMessage(Component.literal("Tactical Manhunt Kit equipped!").withStyle(ChatFormatting.GREEN), true);
    }

    private static void giveIfMissing(ServerPlayer sp, ItemStack stack) {
        boolean has = sp.getInventory().items.stream().anyMatch(s -> s.is(stack.getItem()))
                || sp.getOffhandItem().is(stack.getItem());
        if (!has) sp.getInventory().add(stack);
    }

    public static void tickServer(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        ManhuntSavedData data = ManhuntSavedData.get(overworld);

        if (data.state == ManhuntSavedData.State.ACTIVE) {
            data.elapsedTicks++;
            data.wave = 1 + (int) (data.elapsedTicks / (20 * 45)); // Wave escalates every 45s

            // Clean up dead hunters
            if (data.elapsedTicks % 20 == 0) {
                pruneDeadHunters(server, data);
                coordinateHunters(server, data);
            }

            // Spawn reinforcements to keep pack pressure alive
            int desiredCap = Math.min(20, 5 + data.wave * 2 + data.difficulty * 3);
            if (data.elapsedTicks % 100 == 0 && data.hunterIds.size() < desiredCap) {
                List<ServerPlayer> targets = alivePlayers(server);
                if (!targets.isEmpty()) {
                    ServerPlayer target = targets.get(overworld.random.nextInt(targets.size()));
                    int toSpawn = Math.min(3, desiredCap - data.hunterIds.size());
                    spawnSquadAround(target.serverLevel(), target, data, toSpawn);
                }
            }
        }

        if (server.getTickCount() % 10 == 0) {
            syncAll(server);
        }
    }

    private static void pruneDeadHunters(MinecraftServer server, ManhuntSavedData data) {
        Iterator<UUID> it = data.hunterIds.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            boolean alive = false;
            for (ServerLevel sl : server.getAllLevels()) {
                Entity e = sl.getEntity(id);
                if (e != null && e.isAlive()) {
                    alive = true;
                    break;
                }
            }
            if (!alive) it.remove();
        }
    }

    /**
     * Hive-mind coordination:
     * - Recruits nearby monsters within 48 blocks into the Hunter Pack
     * - Broadcasts target coordinates across 140 blocks so mobs work together
     * - Assigns tactical roles: Rusher (center charge + leap), Flanker (left/right pincer), Marksman (cover fire), Breacher (wall sapper)
     */
    private static void coordinateHunters(MinecraftServer server, ManhuntSavedData data) {
        for (ServerPlayer player : alivePlayers(server)) {
            ServerLevel sl = player.serverLevel();
            // Recruit nearby hostile mobs into coordinated hunter pack
            List<Monster> nearbyMonsters = sl.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(48.0));
            for (Monster m : nearbyMonsters) {
                if (!m.getPersistentData().getBoolean(TAG_HUNTER) && data.hunterIds.size() < 26) {
                    recruitMob(m, data, assignRole(m));
                }
            }
        }

        int idx = 0;
        for (ServerLevel sl : server.getAllLevels()) {
            for (UUID id : data.hunterIds) {
                Entity e = sl.getEntity(id);
                if (!(e instanceof Mob mob) || !mob.isAlive()) continue;
                ServerPlayer nearest = findNearestAlivePlayer(sl, mob.position());
                if (nearest == null) continue;

                mob.setNoAi(false);
                mob.setTarget(nearest);

                double dist = mob.distanceTo(nearest);
                String role = mob.getPersistentData().getString(TAG_ROLE);
                Vec3 toPlayer = nearest.position().subtract(mob.position());
                Vec3 horiz = new Vec3(toPlayer.x, 0, toPlayer.z);
                if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize();
                Vec3 perp = new Vec3(-horiz.z, 0, horiz.x);

                // Coordinated pincer movement when > 7 blocks away
                Vec3 moveTarget = nearest.position();
                if (dist > 7.5) {
                    if ("FLANKER".equals(role)) {
                        double side = (idx % 2 == 0) ? 6.5 : -6.5;
                        moveTarget = nearest.position().add(perp.scale(side));
                    } else if ("MARKSMAN".equals(role) && dist < 16.0) {
                        moveTarget = nearest.position().subtract(horiz.scale(14.0)).add(perp.scale((idx % 2 == 0) ? 5.0 : -5.0));
                    }
                }

                mob.getNavigation().moveTo(moveTarget.x, moveTarget.y, moveTarget.z, 1.22 + data.difficulty * 0.08);

                // Rusher / Flanker leap & vertical climb assist when close or stuck below player
                if (dist < 11.0 && dist > 3.2 && mob.onGround() && sl.random.nextFloat() < 0.35F && ("RUSHER".equals(role) || "FLANKER".equals(role))) {
                    mob.setDeltaMovement(horiz.x * 0.55, 0.42, horiz.z * 0.55);
                } else if (mob.horizontalCollision && mob.onGround()) {
                    mob.setDeltaMovement(mob.getDeltaMovement().x, 0.48, mob.getDeltaMovement().z);
                }

                // Breacher breaks soft obstacles blocking path
                if ("BREACHER".equals(role) && mob.horizontalCollision && sl.random.nextFloat() < 0.4F) {
                    BlockPos front = mob.blockPosition().relative(mob.getDirection()).above();
                    if (sl.getBlockState(front).getDestroySpeed(sl, front) >= 0 && sl.getBlockState(front).getDestroySpeed(sl, front) <= 5.0F) {
                        sl.destroyBlock(front, true);
                    }
                }

                // Subtle crimson hunter beacon particle so pack coordination reads visually
                if (sl.random.nextFloat() < 0.4F) {
                    sl.sendParticles(ParticleTypes.CRIMSON_SPORE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.25, mob.getZ(), 2, 0.15, 0.1, 0.15, 0.01);
                }
                idx++;
            }
        }
    }

    private static void spawnSquadAround(ServerLevel level, ServerPlayer target, ManhuntSavedData data, int count) {
        for (int i = 0; i < count; i++) {
            double ang = level.random.nextDouble() * Math.PI * 2.0;
            double dist = 22.0 + level.random.nextDouble() * 14.0;
            int sx = Mth.floor(target.getX() + Math.cos(ang) * dist);
            int sz = Mth.floor(target.getZ() + Math.sin(ang) * dist);
            int sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            if (target.getY() < sy - 10) {
                // Player is underground in a cave! Try spawning near player's Y level in open air
                BlockPos caveSpot = findCaveSpawn(level, target.blockPosition(), 16);
                if (caveSpot != null) {
                    sx = caveSpot.getX();
                    sy = caveSpot.getY();
                    sz = caveSpot.getZ();
                }
            }

            int pick = level.random.nextInt(5);
            Mob mob;
            String role;
            if (pick == 0) {
                Skeleton sk = EntityType.SKELETON.create(level);
                if (sk != null) sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                mob = sk;
                role = "MARKSMAN";
            } else if (pick == 1) {
                Spider sp = EntityType.SPIDER.create(level);
                mob = sp;
                role = "FLANKER";
            } else if (pick == 2 && data.wave >= 2) {
                Vindicator vin = EntityType.VINDICATOR.create(level);
                if (vin != null) vin.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                mob = vin;
                role = "RUSHER";
            } else if (pick == 3 && data.difficulty >= 1) {
                Creeper cr = EntityType.CREEPER.create(level);
                mob = cr;
                role = "BREACHER";
            } else {
                Zombie zb = EntityType.ZOMBIE.create(level);
                if (zb != null) {
                    zb.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
                    zb.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                }
                mob = zb;
                role = (i % 2 == 0) ? "RUSHER" : "BREACHER";
            }

            if (mob == null) continue;
            mob.moveTo(sx + 0.5, sy, sz + 0.5, level.random.nextFloat() * 360F, 0F);
            recruitMob(mob, data, role);
            level.addFreshEntity(mob);
        }
    }

    private static BlockPos findCaveSpawn(ServerLevel level, BlockPos center, int radius) {
        for (int tries = 0; tries < 20; tries++) {
            int dx = level.random.nextInt(radius * 2) - radius;
            int dz = level.random.nextInt(radius * 2) - radius;
            if (dx * dx + dz * dz < 144) continue;
            for (int dy = -4; dy <= 6; dy++) {
                BlockPos p = center.offset(dx, dy, dz);
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isSolid()) {
                    return p;
                }
            }
        }
        return null;
    }

    private static void recruitMob(Mob mob, ManhuntSavedData data, String role) {
        mob.getPersistentData().putBoolean(TAG_HUNTER, true);
        mob.getPersistentData().putString(TAG_ROLE, role);
        mob.setPersistenceRequired();
        var follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (follow != null) follow.setBaseValue(128.0);
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 600, data.difficulty > 0 ? 1 : 0, false, false));
        mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, false, false));
        mob.setGlowingTag(true);
        data.hunterIds.add(mob.getUUID());
    }

    private static String assignRole(Monster m) {
        if (m instanceof Skeleton || m instanceof Pillager) return "MARKSMAN";
        if (m instanceof Spider) return "FLANKER";
        if (m instanceof Creeper) return "BREACHER";
        return "RUSHER";
    }

    public static void syncAll(MinecraftServer server) {
        ManhuntSavedData data = ManhuntSavedData.get(server.overworld());
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            Entity nearest = null;
            double bestDist = Double.MAX_VALUE;
            ServerLevel sl = sp.serverLevel();
            for (UUID id : data.hunterIds) {
                Entity e = sl.getEntity(id);
                if (e != null && e.isAlive()) {
                    double d = e.distanceTo(sp);
                    if (d < bestDist) {
                        bestDist = d;
                        nearest = e;
                    }
                }
            }
            // Fallback: if no active manhunt hunter yet, still let compass track nearest hostile monster!
            if (nearest == null) {
                List<Monster> mobs = sl.getEntitiesOfClass(Monster.class, sp.getBoundingBox().inflate(96.0));
                for (Monster m : mobs) {
                    if (m.isAlive()) {
                        double d = m.distanceTo(sp);
                        if (d < bestDist) {
                            bestDist = d;
                            nearest = m;
                        }
                    }
                }
            }

            boolean has = nearest != null;
            double nx = has ? nearest.getX() : 0;
            double ny = has ? nearest.getY() : 0;
            double nz = has ? nearest.getZ() : 0;
            double nd = has ? bestDist : 0;
            String role = has ? (nearest.getPersistentData().contains(TAG_ROLE)
                    ? nearest.getPersistentData().getString(TAG_ROLE) + " (" + nearest.getDisplayName().getString() + ")"
                    : nearest.getDisplayName().getString()) : "";

            ModNetwork.sendToPlayer(sp, new ManhuntStatusPacket(
                    data.state.ordinal(), data.difficulty, data.elapsedTicks, data.wave, data.hunterIds.size(),
                    has, nx, ny, nz, nd, role));
        }
    }

    private static List<ServerPlayer> alivePlayers(MinecraftServer server) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (sp.isAlive() && !sp.isSpectator()) out.add(sp);
        }
        return out;
    }

    private static ServerPlayer findNearestAlivePlayer(ServerLevel sl, Vec3 pos) {
        ServerPlayer best = null;
        double d2 = Double.MAX_VALUE;
        for (ServerPlayer sp : sl.players()) {
            if (sp.isAlive() && !sp.isSpectator() && !sp.isCreative()) {
                double d = sp.position().distanceToSqr(pos);
                if (d < d2) { d2 = d; best = sp; }
            }
        }
        if (best == null) {
            for (ServerPlayer sp : sl.players()) {
                if (sp.isAlive() && !sp.isSpectator()) {
                    double d = sp.position().distanceToSqr(pos);
                    if (d < d2) { d2 = d; best = sp; }
                }
            }
        }
        return best;
    }

    private static void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.sendSystemMessage(msg);
        }
    }
}

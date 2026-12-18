package com.shangrilafrontier.world;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.core.SLFEntities;
import com.shangrilafrontier.core.SLFItems;
import com.shangrilafrontier.entity.ClownSpiderEntity;
import com.shangrilafrontier.entity.GoblinEntity;
import com.shangrilafrontier.entity.MudFrogEntity;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = ShangriLaFrontierMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SLFWorldEvents {
    private static int spawnTicker = 0;

    @SubscribeEvent
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType());
        if (key != null && key.getNamespace().equals("minecraft")) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType());
        if (key != null && key.getNamespace().equals("minecraft")) {
            MobSpawnType reason = event.getSpawnType();
            if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION
                || reason == MobSpawnType.SPAWNER || reason == MobSpawnType.REINFORCEMENT
                || reason == MobSpawnType.PATROL || reason == MobSpawnType.EVENT) {
                event.setSpawnCancelled(true);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        CompoundTag d = SLFPlayerData.get(sp);
        if (!d.getBoolean("started")) {
            d.putBoolean("started", true);
            // Iconic Sunraku loadout: Vorpal Bird Mask equipped directly on HEAD + twin Vorpal Choppers!
            sp.setItemSlot(EquipmentSlot.HEAD, new ItemStack(SLFItems.VORPAL_MASK.get()));
            sp.getInventory().add(new ItemStack(SLFItems.VORPAL_CHOPPERS.get()));
            sp.getInventory().add(new ItemStack(SLFItems.ERISTELLA_HOLY_WATER.get()));
            sp.getInventory().add(new ItemStack(SLFItems.STORY_TOME.get()));

            ServerLevel sl = sp.serverLevel();
            SLFWorldData wd = SLFWorldData.get(sl);
            if (!wd.plazaBuilt) {
                wd.plazaBuilt = true;
                wd.setDirty();
                SLFLandmarkBuilder.ensureFirstiaPlaza(sl, sp.blockPosition());
            }
            sp.sendSystemMessage(Component.literal("\u00a7b[Shangri-La Frontier] \u00a7fF / RMB = Talk to NPCs | RMB = Weapon Skill | R = Dash | G = Twin Moon | Z = Parry | C = Tempest | K = Skills | J = Story"));
            SLFNetwork.sendCutscene(sp, "opening_anime_prologue");
        }
        SLFPlayerData.applySkillAttributes(sp);
        SLFNetwork.syncPlayer(sp);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        spawnTicker++;
        if (spawnTicker % 240 == 0) {
            for (ServerPlayer sp : event.getServer().getPlayerList().getPlayers()) {
                SLFPlayerData.decayCombo(sp);
                SLFNetwork.syncPlayer(sp);
                spawnNearbySLFMobs(sp);
            }
        }
    }

    private static void spawnNearbySLFMobs(ServerPlayer sp) {
        ServerLevel sl = sp.serverLevel();
        if (sl.dimension() != Level.OVERWORLD) return;
        int nearby = sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(36)).size();
        if (nearby >= 10) return;
        double ang = sl.random.nextDouble() * Math.PI * 2;
        double dist = 16 + sl.random.nextDouble() * 14;
        int x = (int) (sp.getX() + Math.cos(ang) * dist);
        int z = (int) (sp.getZ() + Math.sin(ang) * dist);
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y < sl.getMinBuildHeight() + 4) return;
        int roll = sl.random.nextInt(3);
        if (roll == 0) {
            GoblinEntity e = SLFEntities.GOBLIN.get().create(sl);
            if (e != null) { e.moveTo(x + 0.5, y, z + 0.5, sl.random.nextFloat() * 360f, 0f); sl.addFreshEntity(e); }
        } else if (roll == 1) {
            MudFrogEntity e = SLFEntities.MUD_FROG.get().create(sl);
            if (e != null) { e.moveTo(x + 0.5, y, z + 0.5, sl.random.nextFloat() * 360f, 0f); sl.addFreshEntity(e); }
        } else {
            ClownSpiderEntity e = SLFEntities.CLOWN_SPIDER.get().create(sl);
            if (e != null) { e.moveTo(x + 0.5, y, z + 0.5, sl.random.nextFloat() * 360f, 0f); sl.addFreshEntity(e); }
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SLFCommands.register(event.getDispatcher());
    }

    private SLFWorldEvents() {}
}

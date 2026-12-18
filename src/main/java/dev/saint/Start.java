package dev.saint;

import dev.saint.world.Sites;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

/** First arrival: the player lands in the Saint Frontier by meteor. No vanilla creatures ever spawn. */
public final class Start {
    private Start() {
    }

    public static ServerLevel world(ServerPlayer p) {
        return p.server.getLevel(SaintFrontier.DIM);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var data = p.getPersistentData();
        if (data.getBoolean("sfArrived")) return;
        ServerLevel level = world(p);
        if (level == null) {
            LogManager.getLogger().warn("Saint Frontier world is missing; is the mod's data pack enabled?");
            return;
        }
        data.putBoolean("sfArrived", true);
        int x = Sites.CRATER[0] + 16, z = Sites.CRATER[1] + 2;
        int y = Sites.height(x, z) + 1;
        p.teleportTo(level, x + 0.5, y, z + 0.5, 90, 10);
        p.setRespawnPosition(SaintFrontier.DIM, new net.minecraft.core.BlockPos(x, y, z), 90, true, false);
        dev.saint.cut.Cuts.arrived(p);
    }

    @SubscribeEvent
    public static void noVanillaMobs(MobSpawnEvent.FinalizeSpawn e) {
        MobSpawnType t = e.getSpawnType();
        if (t != MobSpawnType.NATURAL && t != MobSpawnType.CHUNK_GENERATION && t != MobSpawnType.PATROL && t != MobSpawnType.REINFORCEMENT
                && t != MobSpawnType.STRUCTURE && t != MobSpawnType.JOCKEY) return;
        var key = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getEntity().getType());
        if (key != null && key.getNamespace().equals("minecraft")) e.setSpawnCancelled(true);
    }
}

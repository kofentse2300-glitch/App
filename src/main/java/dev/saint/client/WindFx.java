package dev.saint.client;

import dev.saint.Wind;
import dev.saint.world.Sites;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** Things the wind carries past you, and a push when it gusts. */
@Mod.EventBusSubscriber(modid = dev.saint.SaintFrontier.ID, value = Dist.CLIENT)
public final class WindFx {
    private static final Random R = new Random();

    private WindFx() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused() || !p.level().dimension().location().getPath().equals("world")) return;
        double time = mc.level.getGameTime();
        double wx = Wind.vx(time, p.getX(), p.getY(), p.getZ()), wz = Wind.vz(time, p.getX(), p.getY(), p.getZ());
        double s = Math.sqrt(wx * wx + wz * wz);
        var reg = Sites.nearestRegion(p.getX(), p.getZ());
        int n = (int) Math.ceil(s * 3);
        for (int i = 0; i < n; i++) {
            // spawn upwind of the player so everything drifts across the view
            double ox = -wx / Math.max(0.1, s) * (6 + R.nextDouble() * 10) + (R.nextDouble() - 0.5) * 22;
            double oz = -wz / Math.max(0.1, s) * (6 + R.nextDouble() * 10) + (R.nextDouble() - 0.5) * 22;
            double x = p.getX() + ox, y = p.getY() + 0.5 + R.nextDouble() * 7, z = p.getZ() + oz;
            switch (reg) {
                case PEAKS -> mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, wx * 0.4, -0.02, wz * 0.4);
                case HELL -> mc.level.addParticle(R.nextInt(3) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.ASH, x, y, z, wx * 0.25, 0.03, wz * 0.25);
                case DOCKS -> {
                    if (R.nextInt(3) == 0) mc.level.addParticle(ParticleTypes.CLOUD, x, y - 3, z, wx * 0.3, 0, wz * 0.3);
                }
                default -> mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z, wx * 0.3, -0.03, wz * 0.3);
            }
        }
        // a strong gust leans on you a little, more in the air
        if (s > 0.9 && !p.onGround() && !ClientCombat.climbing && !ClientCombat.gliding) {
            p.setDeltaMovement(p.getDeltaMovement().add(wx * 0.004, 0, wz * 0.004));
        }
    }
}

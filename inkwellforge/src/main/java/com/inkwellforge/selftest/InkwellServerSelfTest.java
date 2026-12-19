package com.inkwellforge.selftest;

import com.inkwellforge.core.BossType;
import com.inkwellforge.core.SuperArtType;
import com.inkwellforge.core.WeaponType;
import com.inkwellforge.entity.boss.AbstractCupBossEntity;
import com.inkwellforge.entity.projectile.BossAttackProjectile;
import com.inkwellforge.registry.InkwellBlocks;
import com.inkwellforge.registry.InkwellEntities;
import com.inkwellforge.registry.InkwellItems;
import com.inkwellforge.world.ArenaManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class InkwellServerSelfTest {
    private static final Logger LOG = LoggerFactory.getLogger("inkwell-selftest");
    private static int ticks = 0;
    private static boolean done = false;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || done) return;
        ticks++;
        if (ticks < 40) return;
        done = true;

        MinecraftServer server = event.getServer();
        try {
            LOG.info("SELFTEST START: Inkwell Forge 1.20.1 live server verification");

            // 1. Verify registries
            require(InkwellBlocks.BARON_ROOT_SIGN.isPresent(), "baron_root_sign block missing");
            require(InkwellBlocks.BRASS_AUTOMATON_SIGN.isPresent(), "brass_automaton_sign block missing");
            require(InkwellBlocks.KING_ROLLER_SIGN.isPresent(), "king_roller_sign block missing");
            require(InkwellBlocks.ARENA_EXIT_SIGN.isPresent(), "arena_exit_sign block missing");
            require(InkwellItems.PEASHOOTER.isPresent(), "peashooter item missing");
            require(InkwellItems.SPREAD_SHOT.isPresent(), "spread_shot item missing");
            require(InkwellItems.CHASER.isPresent(), "chaser item missing");
            require(InkwellItems.LOBBER.isPresent(), "lobber item missing");
            LOG.info("SELFTEST REGISTRIES ok (blocks, items, entities, 4 weapons, 3 bosses)");

            // 2. Verify custom Arena dimension loads cleanly
            ServerLevel arena = server.getLevel(ArenaManager.ARENA_DIMENSION);
            require(arena != null, "inkwell_arena dimension did not load!");
            LOG.info("SELFTEST DIMENSION ok: {}", ArenaManager.ARENA_DIMENSION.location());

            // 3. Build stage & spawn all 3 bosses and test phase transitions
            for (BossType type : BossType.values()) {
                int cx = type.getArenaOffsetX();
                ArenaManager.buildArenaStage(arena, cx, ArenaManager.STAGE_Y, ArenaManager.STAGE_Z);
                AbstractCupBossEntity boss = switch (type) {
                    case BARON_ROOT -> InkwellEntities.BARON_ROOT.get().create(arena);
                    case BRASS_AUTOMATON -> InkwellEntities.BRASS_AUTOMATON.get().create(arena);
                    case KING_ROLLER -> InkwellEntities.KING_ROLLER.get().create(arena);
                };
                require(boss != null, "Failed to create boss " + type.getId());
                boss.setPos(cx + 9.0, ArenaManager.STAGE_Y + 1.5, ArenaManager.STAGE_Z + 0.5);
                boss.anchorToStage(cx + 9.0, ArenaManager.STAGE_Y + 1.5, ArenaManager.STAGE_Z + 0.5);
                arena.addFreshEntity(boss);

                // Phase 1 -> 2 -> 3
                require(boss.getPhase() == 1, type.getId() + " should start in phase 1");
                boss.getPhaseEngine().updateHealth(type.getMaxHealth() * 0.50f, type.getMaxHealth());
                require(boss.getPhaseEngine().getPhase() == 2, type.getId() + " should enter phase 2");
                boss.getPhaseEngine().updateHealth(type.getMaxHealth() * 0.20f, type.getMaxHealth());
                require(boss.getPhaseEngine().getPhase() == 3, type.getId() + " should enter phase 3");
                LOG.info("SELFTEST BOSS {} ok (3 phases verified, hp={})", type.getId(), type.getMaxHealth());
                boss.discard();
            }

            // 4. Verify pink parryable projectile entity creation
            BossAttackProjectile pink = new BossAttackProjectile(arena, null, true, 0xFF5CE1, 0, 2.0f);
            pink.setPos(0, ArenaManager.STAGE_Y + 2, 0.5);
            require(pink.isPinkParryable(), "Pink projectile flag failed");
            arena.addFreshEntity(pink);
            AABB found = new AABB(-5, ArenaManager.STAGE_Y, -5, 5, ArenaManager.STAGE_Y + 6, 5);
            require(!arena.getEntitiesOfClass(BossAttackProjectile.class, found).isEmpty(), "Boss projectile spawn failed");
            pink.discard();
            LOG.info("SELFTEST PARRY ok (pink projectile + weapons={}, supers={})",
                    WeaponType.values().length, SuperArtType.values().length);

            LOG.info("SELFTEST OK: Inkwell Forge 1.20.1 passed all checks!");
        } catch (Throwable t) {
            LOG.error("SELFTEST FAILED", t);
        } finally {
            server.halt(false);
        }
    }

    private static void require(boolean cond, String msg) {
        if (!cond) throw new IllegalStateException(msg);
    }

    private InkwellServerSelfTest() {}
}

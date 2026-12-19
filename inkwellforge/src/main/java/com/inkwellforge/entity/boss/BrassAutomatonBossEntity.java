package com.inkwellforge.entity.boss;

import com.inkwellforge.core.BossType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class BrassAutomatonBossEntity extends AbstractCupBossEntity {
    public BrassAutomatonBossEntity(EntityType<? extends BrassAutomatonBossEntity> type, Level level) {
        super(type, level, BossType.BRASS_AUTOMATON);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseAttributes(BossType.BRASS_AUTOMATON.getMaxHealth());
    }

    @Override
    protected void performPhaseAttack(Player target, int phase, int attackIndex) {
        double dx = target.getX() - this.getX();
        double dy = (target.getY() + 0.8) - (this.getY() + 1.8);
        if (phase == 1) {
            // Horizontal cogwheel volleys
            fireProjectile(-1.0, -0.08, 0.52, false, 0xF0A23A, 1, 3.0f, false, false);
            fireProjectile(-1.0, 0.16, 0.50, attackIndex % 2 == 0, 0xF0A23A, 1, 3.0f, false, false);
        } else if (phase == 2) {
            // Dynamo rivet arcs & electric bounce spheres
            for (int i = -1; i <= 1; i++) {
                fireProjectile(-1.0, 0.28 + i * 0.22, 0.50, i == 1, 0x45E5FF, 0, 3.5f, true, true);
            }
        } else {
            // Overclocked furnace plasma wave
            for (int i = -2; i <= 2; i++) {
                fireProjectile(dx, dy + i * 1.9, 0.58, i == -1 || i == 1, 0xFF473A, 2, 4.0f, false, false);
            }
        }
    }
}

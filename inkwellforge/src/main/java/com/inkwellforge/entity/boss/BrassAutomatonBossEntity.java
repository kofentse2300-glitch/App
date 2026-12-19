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
        double dy = (target.getY() + 1.0) - (this.getY() + 2.0);
        if (phase == 1) {
            if (attackIndex == 2) triggerLunge(24);
            fireProjectile(-1.0, -0.06, 0.54, false, 0xF0A23A, 1, 3.0f, false, false);
            fireProjectile(-1.0, 0.18, 0.52, attackIndex != 0, 0xFF5CE1, 1, 3.0f, false, false);
        } else if (phase == 2) {
            // Sky rivet rain + bouncing dynamo arc
            for (int i = -1; i <= 1; i++) {
                fireFrom(target.getX() + i * 4.0, this.stageAnchorY + 12.0, -0.1, -1.0, 0.44, i == 0, 0x45E5FF, 0, 3.0f, true, true);
            }
            fireProjectile(-1.0, 0.12, 0.56, true, 0xFF5CE1, 0, 3.0f, false, false);
        } else {
            // Overclocked crimson furnace burst
            triggerLunge(20);
            for (int i = -2; i <= 2; i++) {
                fireProjectile(dx, dy + i * 1.9, 0.60, i == -1 || i == 1, 0xFF473A, 2, 4.0f, false, false);
            }
        }
    }
}

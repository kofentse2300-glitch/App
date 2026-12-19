package com.inkwellforge.entity.boss;

import com.inkwellforge.core.BossType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class BaronRootBossEntity extends AbstractCupBossEntity {
    public BaronRootBossEntity(EntityType<? extends BaronRootBossEntity> type, Level level) {
        super(type, level, BossType.BARON_ROOT);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseAttributes(BossType.BARON_ROOT.getMaxHealth());
    }

    @Override
    protected void performPhaseAttack(Player target, int phase, int attackIndex) {
        double dx = target.getX() - this.getX();
        double dy = (target.getY() + 0.8) - (this.getY() + 1.8);
        if (phase == 1) {
            // Sweeping root spores & bouncing carrot bombs with 1 pink parryable spore
            fireProjectile(-1.0, 0.0, 0.44, attackIndex == 1, 0x8BE05C, 0, 2.5f, false, false);
            fireProjectile(-1.0, 0.35, 0.40, false, 0xE6903B, 1, 2.5f, true, true);
        } else if (phase == 2) {
            // Weeping-onion tear ring with pink parryable tear
            for (int i = -1; i <= 1; i++) {
                fireProjectile(-1.0, i * 0.28, 0.48, i == 0, 0x5CC8FF, 0, 3.0f, false, false);
            }
        } else {
            // Hypnotic radish vortex barrage
            for (int i = -2; i <= 2; i++) {
                fireProjectile(dx, dy + i * 2.2, 0.54, i == 0 || i == 2, 0x9EE06F, 2, 3.5f, i == -1, i == -1);
            }
        }
    }
}

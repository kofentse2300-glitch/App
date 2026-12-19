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
        double dy = (target.getY() + 1.0) - (this.getY() + 2.0);
        if (phase == 1) {
            if (attackIndex == 0) {
                fireProjectile(-1.0, 0.02, 0.48, false, 0x8BE05C, 0, 2.5f, false, false);
                fireProjectile(-1.0, 0.36, 0.42, false, 0xE6903B, 1, 2.5f, true, true);
            } else {
                // High-low bouncing pair + pink parryable heart spore
                fireProjectile(-1.0, -0.10, 0.46, true, 0xFF5CE1, 0, 2.5f, false, false);
                fireProjectile(-1.0, 0.25, 0.44, false, 0x9EE06F, 0, 2.5f, true, true);
            }
        } else if (phase == 2) {
            if (attackIndex == 1) triggerLunge(24);
            // Weeping-onion tear ring with pink parryable core
            for (int i = -1; i <= 1; i++) {
                fireProjectile(-1.0, i * 0.28, 0.52, i == 0, 0x5CC8FF, 0, 3.0f, i == -1, i == -1);
            }
            // Falling spore mortar
            fireFrom(target.getX() + 1.5, this.stageAnchorY + 11.0, 0.0, -1.0, 0.40, attackIndex == 2, 0x9EE06F, 1, 2.5f, false, true);
        } else {
            // Enraged spiral radish vortex + twin pink spheres!
            triggerLunge(22);
            for (int i = -2; i <= 2; i++) {
                fireProjectile(dx, dy + i * 2.2, 0.56, i == 0 || i == 2, 0x9EE06F, 2, 3.5f, i == -2, i == -2);
            }
        }
    }
}

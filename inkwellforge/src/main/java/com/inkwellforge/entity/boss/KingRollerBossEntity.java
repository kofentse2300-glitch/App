package com.inkwellforge.entity.boss;

import com.inkwellforge.core.BossType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class KingRollerBossEntity extends AbstractCupBossEntity {
    public KingRollerBossEntity(EntityType<? extends KingRollerBossEntity> type, Level level) {
        super(type, level, BossType.KING_ROLLER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseAttributes(BossType.KING_ROLLER.getMaxHealth());
    }

    @Override
    protected void performPhaseAttack(Player target, int phase, int attackIndex) {
        if (phase == 1) {
            // Marching card parade — middle sphere is glowing pink heart!
            for (int i = 0; i < 3; i++) {
                fireProjectile(-1.0, (i - 1) * 0.11, 0.48 + i * 0.05, i == 1, 0xF53B7D, 2, 3.0f, false, false);
            }
        } else if (phase == 2) {
            if (attackIndex == 0) triggerLunge(24);
            // 8-way spinning roulette chip ring!
            for (int i = 0; i < 8; i++) {
                double ang = (Math.PI * 2.0 * i) / 8.0;
                fireProjectile(Math.cos(ang), Math.sin(ang), 0.44, i % 4 == 0, 0xFFD452, 1, 3.5f, false, false);
            }
        } else {
            // Grand finale star-chip bullet curtain + twin pink chandeliers
            triggerLunge(20);
            for (int i = -2; i <= 2; i++) {
                boolean pink = (i == -2 || i == 2);
                fireProjectile(-1.0, i * 0.22, 0.58, pink, 0xE63BFF, 0, 4.0f, i == 0, i == 0);
            }
        }
    }
}

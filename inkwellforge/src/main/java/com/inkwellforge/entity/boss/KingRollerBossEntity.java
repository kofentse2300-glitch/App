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
            // Marching card parade — middle card is pink parryable heart!
            for (int i = 0; i < 3; i++) {
                fireProjectile(-1.0, (i - 1) * 0.08, 0.46 + i * 0.04, i == 1, 0xF53B7D, 2, 3.0f, false, false);
            }
        } else if (phase == 2) {
            // Roulette bouncing poker chips
            for (int i = -1; i <= 1; i++) {
                fireProjectile(-1.0, 0.35 + i * 0.14, 0.48, i == 0, 0xFFD452, 1, 3.5f, true, true);
            }
        } else {
            // Grand finale star-chip bullet curtain with twin pink parryable chandeliers
            for (int i = -2; i <= 2; i++) {
                boolean pink = (i == -2 || i == 2);
                fireProjectile(-1.0, i * 0.22, 0.56, pink, 0xE63BFF, 0, 4.0f, false, false);
            }
        }
    }
}

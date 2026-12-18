package com.shangrilafrontier.entity;

import com.shangrilafrontier.network.SLFNetwork;
import com.shangrilafrontier.world.SLFPlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class EmulNpcEntity extends PathfinderMob {
    public EmulNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        SLFBaseMob.addBasicPassiveGoals(this);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 80.0)
            .add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    @Override
    public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            int stage = SLFPlayerData.getStoryStage(sp);
            if (stage <= 1) {
                SLFNetwork.sendOpenDialogue(sp, "emul_intro");
            } else if (stage == 2) {
                SLFNetwork.sendOpenDialogue(sp, "emul_rabituza");
            } else {
                SLFNetwork.sendOpenDialogue(sp, "emul_colossi");
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}

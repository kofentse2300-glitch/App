package com.shangrilafrontier.entity;

import com.shangrilafrontier.network.SLFNetwork;
import com.shangrilafrontier.world.SLFPlayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class EmulNpcEntity extends PathfinderMob {
    public EmulNpcEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        // Stays anchored near Firstia / player so you can ALWAYS find and talk to Emul!
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12.0f));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 80.0)
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override public boolean removeWhenFarAway(double dist) { return false; }
    @Override public boolean isInvulnerableTo(DamageSource source) { return true; }

    public void openDialogueFor(ServerPlayer sp) {
        int stage = SLFPlayerData.getStoryStage(sp);
        if (stage <= 1) {
            SLFNetwork.sendOpenDialogue(sp, "emul_intro");
        } else if (stage == 2) {
            SLFNetwork.sendOpenDialogue(sp, "emul_rabituza");
        } else {
            SLFNetwork.sendOpenDialogue(sp, "emul_colossi");
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            openDialogueFor(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}

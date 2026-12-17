package com.blockbody.mixin;

import com.blockbody.body.BodyState;
import com.blockbody.body.IBodyHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin implements IBodyHolder {
    @Unique
    private BodyState blockbody$bodyState;

    @Override
    public BodyState blockbody$getBodyState() {
        if (this.blockbody$bodyState == null) {
            this.blockbody$bodyState = new BodyState();
        }
        return this.blockbody$bodyState;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void blockbody$saveBody(CompoundTag tag, CallbackInfo ci) {
        tag.put("BlockBodyData", this.blockbody$getBodyState().save());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void blockbody$loadBody(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("BlockBodyData", Tag.TAG_COMPOUND)) {
            this.blockbody$getBodyState().load(tag.getCompound("BlockBodyData"));
        }
    }
}

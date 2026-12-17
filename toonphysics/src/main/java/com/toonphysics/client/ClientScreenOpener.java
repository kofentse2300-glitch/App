package com.toonphysics.client;

import com.toonphysics.client.gui.SketchpadScreen;
import com.toonphysics.client.gui.ToonStudioScreen;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.network.PlaceDoodleC2SPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public final class ClientScreenOpener {
    private ClientScreenOpener() {}

    public static void openSketchpad(BlockPos pos, Direction face) {
        Minecraft.getInstance().setScreen(new SketchpadScreen(pos, face));
    }

    /** Instant Shift+Right-Click quick-stamp of the last doodle without opening the GUI! */
    public static void quickStamp(BlockPos pos, Direction face) {
        DoodleKind kind = ClientCartoonState.lastSketchKind == null ? DoodleKind.SPRING : ClientCartoonState.lastSketchKind;
        byte[] px = ClientCartoonState.lastSketchPixels;
        if (px == null || px.length != ShapeRecognizer.PIXEL_COUNT || ShapeRecognizer.isEmpty(px)) {
            px = ShapeRecognizer.stencil(kind);
        }
        ToonNetwork.CHANNEL.sendToServer(new PlaceDoodleC2SPacket(
                pos, face.get3DDataValue(), kind.ordinal(), ClientCartoonState.lastSketchPhysics.ordinal(), px));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GUI_CLICK.get(), 1.2F));
    }

    public static void openStudio(LivingEntity target) {
        if (target == null) return;
        Minecraft.getInstance().setScreen(new ToonStudioScreen(target));
    }

    public static void openStudioForEntity(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.level.getEntity(entityId) instanceof LivingEntity living) {
            openStudio(living);
        }
    }

    public static void openStudioForLookedOrSelf() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        Vec3 eye = mc.player.getEyePosition(1.0F);
        Vec3 look = mc.player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(14.0));
        AABB box = mc.player.getBoundingBox().expandTowards(look.scale(14.0)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                mc.player, eye, end, box, e -> e instanceof LivingEntity && e.isPickable() && e.isAlive(), 196.0);
        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            openStudio(living);
        } else {
            openStudio(mc.player);
        }
    }
}

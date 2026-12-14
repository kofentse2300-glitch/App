package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.regen.Body;
import dev.regen.entity.Corpse;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Dead and abandoned bodies. */
public class CorpseRenderer extends EntityRenderer<Corpse> {
    /** Creatures whose bodies are built in code and can only tumble as a whole. */
    private static boolean rigid(String kind) {
        return kind.endsWith(":ender_dragon") || kind.endsWith("slime") || kind.endsWith("magma_cube") || kind.endsWith(":sheep");
    }

    private static final class State {
        Ragdoll doll;
        LivingEntity puppet;
    }

    public CorpseRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4f;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void render(Corpse e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean player = e.kind().equals("minecraft:player");
        if (!(e.client instanceof State)) {
            State s = new State();
            s.doll = new Ragdoll(-0.09f);
            s.doll.snapped = e.snapped();
            if (!player) s.puppet = Puppets.make(e.level(), e.kind(), e.look());
            e.client = s;
        }
        State s = (State) e.client;
        // catch up with the entity, one physics step per tick
        for (int i = 0; s.doll.age < e.tickCount && i < 40; i++) s.doll.step(e.onGround() && s.doll.age > 3);
        float age = e.tickCount + partial;
        pose.pushPose();
        if (player) {
            boolean[] gone = new boolean[Body.PARTS];
            float[] grow = new float[Body.PARTS];
            for (int i = 0; i < Body.PARTS; i++) {
                float rotting = Mth.clamp((age - 100 - i * 35) / 160, 0, 1);
                boolean lost = (e.missing() & 1 << i) != 0;
                gone[i] = lost || rotting > 0;
                grow[i] = lost ? 0 : 1 - rotting * 0.55f;   // skin, then muscle, until only bone is left
            }
            var skin = Puppets.skin(e.owner());
            s.doll.place(pose, e.facing(), 1.8f, partial);
            s.doll.drawPlayer(pose, buffers, light, skin.texture(), skin.slim(), gone, grow, new int[Body.PARTS],
                    Mth.clamp(age / 250, 0, 1), false, partial);
        } else if (s.puppet != null) {
            s.doll.place(pose, e.facing(), s.puppet.getBbHeight(), partial);
            EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) entityRenderDispatcher.getRenderer(s.puppet);
            Models.Tree tree = rigid(e.kind()) ? null : Models.tree(e.kind());
            if (tree != null) {
                s.doll.drawMob(pose, buffers, light, tree, renderer.getTextureLocation(s.puppet), Models.scale(e.kind()), partial);
            } else {
                s.puppet.setPos(e.getX(), e.getY(), e.getZ());
                s.puppet.tickCount = e.tickCount;
                s.puppet.walkAnimation.update(Math.max(0, 1 - age / 30), 1);
                renderer.render(s.puppet, 0, partial, pose, buffers, light);
            }
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Corpse e) {
        return DefaultPlayerSkin.getDefaultSkin();
    }
}

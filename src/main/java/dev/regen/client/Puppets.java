package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.regen.Body;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Stand-in creatures that exist only on screen: the body you are wearing, and dead ones. */
final class Puppets {
    record Skin(ResourceLocation texture, boolean slim) {}

    static final class Worn {
        LivingEntity mob;
        String type;
        int swing;
    }

    private static final Map<Integer, Worn> WORN = new HashMap<>();

    static Skin skin(UUID owner) {
        var connection = Minecraft.getInstance().getConnection();
        if (owner != null && connection != null) {
            PlayerInfo info = connection.getPlayerInfo(owner);
            if (info != null) return new Skin(info.getSkinLocation(), "slim".equals(info.getModelName()));
        }
        return new Skin(DefaultPlayerSkin.getDefaultSkin(), false);
    }

    static LivingEntity make(Level level, String type, CompoundTag look) {
        var kind = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(type));
        Entity e = kind == null ? null : kind.create(level);
        if (!(e instanceof LivingEntity living)) return null;
        try {
            living.load(look.copy());
        } catch (RuntimeException ignored) {
            // the plain version of the creature will do
        }
        living.setCustomName(null);
        return living;
    }

    static void clear() {
        WORN.clear();
    }

    private static Worn worn(AbstractClientPlayer p, Body b) {
        Worn w = WORN.get(p.getId());
        if (w == null || !w.type.equals(b.host)) {
            w = new Worn();
            w.type = b.host;
            w.mob = make(p.level(), b.host, b.look);
            if (w.mob != null) w.mob.setId(-1000 - p.getId());
            WORN.put(p.getId(), w);
        }
        return w;
    }

    static void swing(AbstractClientPlayer p, Body b, boolean special) {
        Worn w = worn(p, b);
        w.swing = 8;
        // some creatures have their own attack animations
        if (w.mob != null && b.host.equals("minecraft:warden")) w.mob.handleEntityEvent((byte) (special ? 62 : 4));
    }

    static void tick(AbstractClientPlayer p, Body b) {
        if (!b.hosting()) {
            WORN.remove(p.getId());
            return;
        }
        Worn w = worn(p, b);
        if (w.mob == null) return;
        w.mob.tickCount = p.tickCount;
        w.mob.walkAnimation.update(p.walkAnimation.speed(), 1);
        w.mob.oAttackAnim = w.mob.attackAnim;
        if (w.swing > 0) w.swing--;
        w.mob.attackAnim = w.swing == 0 ? 0 : 1 - w.swing / 8f;
        if (w.mob instanceof EnderDragon d) {
            d.oFlapTime = d.flapTime;
            d.flapTime += 0.025f;
        }
    }

    /** Draws the creature you are wearing, in your skin, moving as you move. */
    @SuppressWarnings("unchecked")
    static void draw(AbstractClientPlayer p, Body b, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        Worn w = worn(p, b);
        LivingEntity mob = w.mob;
        if (mob == null) return;
        mob.setPos(p.getX(), p.getY(), p.getZ());
        mob.xo = mob.xOld = p.xo;
        mob.yo = mob.yOld = p.yo;
        mob.zo = mob.zOld = p.zo;
        mob.setYRot(p.getYRot());
        mob.yBodyRot = p.yBodyRot;
        mob.yBodyRotO = p.yBodyRotO;
        mob.yHeadRot = p.yHeadRot;
        mob.yHeadRotO = p.yHeadRotO;
        mob.setXRot(p.getXRot());
        mob.xRotO = p.xRotO;
        mob.setOnGround(p.onGround());
        if (mob instanceof EnderDragon dragon)
            for (double[] past : dragon.positions) {   // it flies facing the other way to everything else
                past[0] = p.yBodyRot + 180;
                past[1] = p.getY();
            }
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob);
        ResourceLocation base = renderer.getTextureLocation(mob);
        int stage = Math.min(SkinSuit.STAGES, 1 + b.hostAge / 10);
        ResourceLocation suit = SkinSuit.texture(b.host, base, skin(p.getUUID()).texture(), stage);
        String wanted = base.toString();
        MultiBufferSource dressed = type -> {
            String t = type.toString();
            if (!t.contains("textures/entity")) return buffers.getBuffer(type);   // held items and armour
            // the body gets your skin; the creature's own eyes, fur and markings are left off
            return t.contains(wanted) ? buffers.getBuffer(RenderType.entityCutoutNoCull(suit)) : new SkinSuit.Quads();
        };
        renderer.render(mob, p.yBodyRot, partial, pose, dressed, light);
    }
}

package dev.regen.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec3;

/** A falling drop that splats flat where it lands, or a pool that is flat from the start. */
public class BloodParticle extends TextureSheetParticle {
    private final boolean pool;
    private final SpriteSet sprites;
    private boolean flat;

    BloodParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, boolean pool, SpriteSet sprites) {
        super(level, x, y, z);
        this.pool = pool;
        this.sprites = sprites;
        this.xd = xd;
        this.yd = pool ? 0 : yd + 0.04;
        this.zd = zd;
        gravity = pool ? 0 : 0.9f;
        friction = 0.98f;
        quadSize = pool ? 0.16f + random.nextFloat() * 0.14f : 0.035f + random.nextFloat() * 0.05f;
        lifetime = pool ? 500 + random.nextInt(200) : 40 + random.nextInt(30);
        flat = pool;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!flat && onGround) {
            flat = true;
            gravity = 0;
            xd = yd = zd = 0;
            quadSize *= 2.2f;
            lifetime = age + 200 + random.nextInt(100);
        }
        if (flat) {
            xd = yd = zd = 0;
            if (lifetime - age < 40) alpha = Math.max(0, (lifetime - age) / 40f);
        }
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float partial) {
        if (!flat) {
            super.render(out, camera, partial);
            return;
        }
        Vec3 c = camera.getPosition();
        float px = (float) (x - c.x), py = (float) (y - c.y) + 0.012f + (quadSize % 0.01f), pz = (float) (z - c.z), s = quadSize;
        int light = getLightColor(partial);
        float[][] q = {{-s, -s, getU0(), getV0()}, {-s, s, getU0(), getV1()}, {s, s, getU1(), getV1()}, {s, -s, getU1(), getV0()}};
        for (float[] v : q)
            out.vertex(px + v[0], py, pz + v[1]).uv(v[2], v[3]).color(rCol, gCol, bCol, alpha).uv2(light).endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}

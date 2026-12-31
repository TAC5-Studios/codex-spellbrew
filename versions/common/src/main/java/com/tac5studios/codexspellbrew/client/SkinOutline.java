package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.ShapeParticle;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Second Skin: a pale outline that snaps out from the wearer's body and follows them while it fades. */
final class SkinOutline extends ShapeParticle {
    private final float width;
    private final float height;
    private final LivingEntity wearer;

    SkinOutline(ClientLevel level, SpriteSet sprites, double x, double y, double z, double width, double height) {
        super(level, x, y, z, sprites);
        this.width = (float) width;
        this.height = (float) height;
        lifetime = 16;
        wearer = Bodies.at(level, x, y - height / 2, z, height);
        if (wearer != null && wearer == Minecraft.getInstance().player) {
            SecondSkinFlash.show();
        }
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
        } else if (wearer != null && wearer.isAlive()) {
            setPos(wearer.getX(), wearer.getY() + height / 2, wearer.getZ());
        }
    }

    @Override
    protected void draw(VertexConsumer buffer, Camera camera, Vec3 eye, float partialTick) {
        if (Bodies.insideOf(wearer, camera)) {
            return;
        }
        float k = Math.min(1F, (age + partialTick) / lifetime);
        float grow = 1.12F + 0.38F * (1 - (1 - k) * (1 - k));
        float light = 1 - k * k;
        Vector3f middle = new Vector3f((float) (xo + (x - xo) * partialTick - eye.x), (float) (yo + (y - yo) * partialTick - eye.y), (float) (zo + (z - zo) * partialTick - eye.z));
        // Upright like the body it wraps, turned to the camera around the vertical only.
        Vector3f side = new Vector3f(middle.z, 0, -middle.x);
        if (side.lengthSquared() < 1.0E-4F) {
            side.set(1, 0, 0);
        }
        side.normalize().mul(Math.max(width, height * 0.42F) * 0.72F * grow);
        float up = height * 0.56F * grow;
        corner(buffer, middle, side, 1, -up, getU0(), getV1(), light);
        corner(buffer, middle, side, -1, -up, getU1(), getV1(), light);
        corner(buffer, middle, side, -1, up, getU1(), getV0(), light);
        corner(buffer, middle, side, 1, up, getU0(), getV0(), light);
    }

    private void corner(VertexConsumer buffer, Vector3f middle, Vector3f side, int sign, float up, float u, float v, float light) {
        buffer.addVertex(middle.x + side.x * sign, middle.y + up, middle.z + side.z * sign).setUv(u, v).setColor(rCol, gCol, bCol, light).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    protected AABB reach() {
        return new AABB(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1);
    }
}

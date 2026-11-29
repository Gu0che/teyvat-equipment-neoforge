package com.guoche.teyvat_equipment.combat.pines;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** A deterministic Lightfall ring, rendered locally with the original dust samples. */
public record PinesRing(Vec3 center, double radius, int phase, boolean wave) {
    public static final int BOUNDARY_SEGMENTS = 96;
    public static final double PARTICLE_RANGE = 32;

    public interface Dot {
        void add(double x, double y, double z, boolean white);
    }

    public boolean valid() {
        return Double.isFinite(center.x) && Double.isFinite(center.y) && Double.isFinite(center.z)
                && Double.isFinite(radius) && radius >= 0 && radius <= 32
                && (wave ? phase >= 1 && phase <= 4 : phase >= 0 && phase < 4);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeDouble(center.x);
        buffer.writeDouble(center.y);
        buffer.writeDouble(center.z);
        buffer.writeDouble(radius);
        buffer.writeByte(phase);
        buffer.writeBoolean(wave);
    }

    public static PinesRing read(FriendlyByteBuf buffer) {
        var center = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        return new PinesRing(center, buffer.readDouble(), buffer.readUnsignedByte(), buffer.readBoolean());
    }

    public static Vec3 boundaryPoint(Vec3 center, double radius, int index, int phase) {
        double angle = (index + Math.floorMod(phase, 4) * .25) * Math.PI * 2 / BOUNDARY_SEGMENTS;
        double distance = Math.min(32, Math.max(.1, radius));
        return center.add(Math.cos(angle) * distance, .2, Math.sin(angle) * distance);
    }

    public void render(Dot dot) {
        if (wave) {
            double distance = radius * phase / 4;
            double y = center.y + .2 + (phase % 2) * .15;
            for (int i = 0; i < 64; i++) {
                double angle = i * Math.PI / 32;
                dot.add(center.x + Math.cos(angle) * distance, y,
                        center.z + Math.sin(angle) * distance, phase % 2 == 0);
            }
            return;
        }
        for (int i = 0; i < BOUNDARY_SEGMENTS; i++) {
            Vec3 point = boundaryPoint(center, radius, i, phase);
            dot.add(point.x, point.y, point.z, i % 3 == 0);
            if (i % 12 == 0) {
                dot.add(point.x, point.y + .45, point.z, true);
                dot.add(point.x, point.y + .95, point.z, true);
            }
        }
    }
}

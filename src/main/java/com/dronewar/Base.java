package com.dronewar;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public abstract class Base extends Entity {
    private int steps;
    private double lx, ly, lz;
    private float lyaw;

    protected Base(EntityType<?> t, Level l) { super(t, l); }

    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 65536; }

    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int s, boolean teleport) {
        lx = x; ly = y; lz = z; lyaw = yaw; steps = 3;
    }

    protected void smooth() {
        if (steps <= 0) return;
        setPos(getX() + (lx - getX()) / steps, getY() + (ly - getY()) / steps, getZ() + (lz - getZ()) / steps);
        setYRot(getYRot() + Mth.wrapDegrees(lyaw - getYRot()) / steps);
        steps--;
    }

    protected void face(float yaw) { setYRot(yRotO + Mth.wrapDegrees(yaw - yRotO)); }

    void fx(ParticleOptions type, Vec3 v, int count, double spread, double speed) {
        if (level() instanceof ServerLevel sl)
            for (ServerPlayer p : sl.players())
                sl.sendParticles(p, type, true, v.x, v.y, v.z, count, spread, spread, spread, speed);
    }

    void tracer(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        for (double i = 2; i < d.length(); i += 2.5) fx(ParticleTypes.CRIT, from.add(d.normalize().scale(i)), 1, 0, 0);
    }
}

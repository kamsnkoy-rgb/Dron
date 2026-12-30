package com.dronewar;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Shell extends Base {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Shell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Shell.class, EntityDataSerializers.INT);
    private int life;

    public Shell(EntityType<? extends Shell> t, Level l) { super(t, l); }

    @Override protected void defineSynchedData() { entityData.define(KIND, 0); entityData.define(COLOR, 0); }
    public int kind() { return entityData.get(KIND); }
    public int color() { return entityData.get(COLOR); }

    static void spawn(Level l, int kind, int color, Vec3 at, Vec3 velocity) {
        Shell s = DroneWar.SHELL.get().create(l);
        s.entityData.set(KIND, kind);
        s.entityData.set(COLOR, color);
        s.setPos(at.x, at.y, at.z);
        s.setDeltaMovement(velocity);
        l.addFreshEntity(s);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            smooth();
            if (kind() != 1) level().addParticle(kind() == 2 ? ParticleTypes.FLAME : ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
            return;
        }
        life++;
        Vec3 v = getDeltaMovement();
        if (kind() != 2) v = v.add(0, -0.05, 0);
        setDeltaMovement(v);
        move(MoverType.SELF, v);
        boolean hit = horizontalCollision || verticalCollision;
        if (kind() == 0) {
            if (hit) setDeltaMovement(v.scale(0.3));
            if (life > 60) discard();
        } else if (hit || life > 200 || !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4)).isEmpty()) {
            discard();
            level().explode(this, getX(), getY(), getZ(), kind() == 1 ? 3.5f : 2.5f, Level.ExplosionInteraction.TNT);
        }
    }
}

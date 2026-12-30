package com.dronewar;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Drone extends Base {
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(Drone.class, EntityDataSerializers.INT);
    UUID owner;
    private float hp = 12;
    private int tx, tz, weapon, ammo;
    private boolean ordered;

    public Drone(EntityType<? extends Drone> t, Level l) { super(t, l); noPhysics = true; }

    @Override protected void defineSynchedData() { entityData.define(TYPE, 0); }
    public int type() { return entityData.get(TYPE); }
    void setup(int type, UUID player) { entityData.set(TYPE, type); owner = player; hp = maxHp(); }
    private float maxHp() { return type() == 1 ? 30 : type() == 0 ? 14 : 8; }

    void order(int x, int z, int w) {
        tx = x; tz = z; ordered = true;
        weapon = type() == 0 ? 3 : (type() == 2 && w == 1 ? 0 : w);
        ammo = weapon == 1 ? 8 : 6;
    }

    private double ground(double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        return level().hasChunk(bx >> 4, bz >> 4) ? level().getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) : 64;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) { smooth(); return; }
        if (hp < maxHp() / 2 && tickCount % 2 == 0) fx(ParticleTypes.LARGE_SMOKE, position(), 2, 0.2, 0.01);
        if (!ordered) return;

        Vec3 p = position();
        Vec3 aim = new Vec3(tx + 0.5, ground(tx, tz), tz + 0.5);
        double flat = Math.hypot(aim.x - p.x, aim.z - p.z);
        double alt = type() == 2 ? 10 : 22;
        boolean dive = weapon == 3 && flat < alt * 1.2;
        Vec3 goal = dive ? aim : new Vec3(aim.x, Math.max(aim.y, ground(p.x, p.z)) + alt, aim.z);
        double speed = type() == 0 ? 0.8 : type() == 1 ? 0.55 : 0.35;
        Vec3 step = goal.subtract(p);
        if (step.length() > speed) step = step.normalize().scale(speed);
        setPos(p.x + step.x, p.y + step.y, p.z + step.z);
        if (Math.hypot(step.x, step.z) > 0.03) face((float) Math.toDegrees(Math.atan2(-step.x, step.z)));

        if (dive) {
            BlockPos here = blockPosition();
            if (position().distanceTo(aim) < 1.5 || !level().getBlockState(here).getCollisionShape(level(), here).isEmpty())
                destroy(5, Level.ExplosionInteraction.TNT);
            return;
        }
        Vec3 below = position().add(0, -0.5, 0);
        if (weapon == 0 && flat < 3 && ammo > 0 && tickCount % 12 == 0) {
            ammo--;
            Shell.spawn(level(), 1, 0x33401F, below, Vec3.ZERO);
        }
        if (weapon == 1 && flat < 30 && ammo > 0 && tickCount % 10 == 0) {
            ammo--;
            Vec3 v = aim.subtract(below).normalize().scale(1.4).add(random.nextGaussian() * 0.03, 0, random.nextGaussian() * 0.03);
            Shell.spawn(level(), 2, 0xDDDDDD, below, v);
        }
        if (weapon == 2 && flat < 30 && tickCount % 4 == 0) shoot(aim);
    }

    private void shoot(Vec3 aim) {
        List<LivingEntity> list = level().getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(aim)).inflate(10),
                e -> e.isAlive() && !e.getUUID().equals(owner));
        Vec3 hit = aim.add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2);
        if (!list.isEmpty()) {
            LivingEntity e = list.get(0);
            hit = e.getBoundingBox().getCenter();
            e.hurt(damageSources().generic(), 4);
        }
        tracer(position(), hit);
        level().playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.HOSTILE, 2, 1.6f);
    }

    void damage(float amount) {
        if (isRemoved()) return;
        hp -= amount;
        fx(ParticleTypes.LAVA, position(), 3, 0.2, 0);
        if (hp <= 0) destroy(2, Level.ExplosionInteraction.NONE);
    }

    private void destroy(float power, Level.ExplosionInteraction mode) {
        Vec3 c = position();
        int color = type() == 0 ? 0xB8B8A8 : type() == 1 ? 0x8C939A : 0x2B2B2B;
        discard();
        level().explode(this, c.x, c.y, c.z, power, mode);
        fx(ParticleTypes.EXPLOSION_EMITTER, c, 2, 0.5, 0);
        fx(ParticleTypes.FLAME, c, 120, 0.3, 0.35);
        fx(ParticleTypes.LARGE_SMOKE, c, 60, 0.8, 0.08);
        fx(ParticleTypes.FIREWORK, c, 80, 0.2, 0.5);
        for (int i = 0; i < 18; i++)
            Shell.spawn(level(), 0, i % 3 == 0 ? 0x222222 : color, c,
                    new Vec3(random.nextGaussian() * 0.35, random.nextDouble() * 0.6, random.nextGaussian() * 0.35));
    }

    @Override public boolean isPickable() { return !isRemoved(); }

    @Override public boolean hurt(DamageSource s, float amount) {
        if (!level().isClientSide) damage(amount);
        return true;
    }

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        t.putInt("type", type());
        t.putFloat("hp", hp);
        if (owner != null) t.putUUID("owner", owner);
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) {
        entityData.set(TYPE, t.getInt("type"));
        hp = t.getFloat("hp");
        if (t.hasUUID("owner")) owner = t.getUUID("owner");
    }
}

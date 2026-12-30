package com.dronewar;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AirDefense extends Base {
    private float forward, turn;
    private boolean fire;
    private int idle;

    public AirDefense(EntityType<? extends AirDefense> t, Level l) { super(t, l); setMaxUpStep(1.0f); blocksBuilding = true; }

    void input(float f, float t, boolean shooting) {
        forward = Mth.clamp(f, -1, 1);
        turn = Mth.clamp(t, -1, 1);
        fire = shooting;
        idle = 0;
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) { smooth(); return; }
        if (++idle > 5 || !isVehicle()) { forward = 0; turn = 0; fire = false; }
        face(getYRot() - turn * 4);
        Vec3 dir = Vec3.directionFromRotation(0, getYRot()).scale(forward * 0.35);
        setDeltaMovement(dir.x, onGround() ? -0.08 : getDeltaMovement().y - 0.08, dir.z);
        move(MoverType.SELF, getDeltaMovement());
        if (fire && tickCount % 2 == 0 && getFirstPassenger() instanceof Player p) shoot(p);
    }

    private void shoot(Player p) {
        Vec3 from = p.getEyePosition();
        Vec3 dir = p.getLookAngle().add(random.nextGaussian() * 0.008, random.nextGaussian() * 0.008, random.nextGaussian() * 0.008).normalize();
        Vec3 to = level().clip(new ClipContext(from, from.add(dir.scale(160)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        Drone best = null;
        Vec3 hit = to;
        for (Drone d : level().getEntitiesOfClass(Drone.class, new AABB(from, to).inflate(2))) {
            var h = d.getBoundingBox().inflate(0.7).clip(from, to);
            if (h.isPresent() && from.distanceToSqr(h.get()) < from.distanceToSqr(hit)) { best = d; hit = h.get(); }
        }
        tracer(from.add(0, -0.7, 0), hit);
        if (best != null) best.damage(3);
        fx(ParticleTypes.SMOKE, from.add(dir.scale(1.5)).add(0, -0.8, 0), 4, 0.1, 0.02);
        level().playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 3, 1.4f);
    }

    @Override public InteractionResult interact(Player p, InteractionHand hand) {
        if (!level().isClientSide && !p.isShiftKeyDown()) p.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public double getPassengersRidingOffset() { return 1.25; }
    @Override public boolean isPickable() { return !isRemoved(); }

    @Override public boolean hurt(DamageSource s, float amount) {
        if (!level().isClientSide && !isRemoved() && s.getEntity() instanceof Player p && p.getVehicle() != this) {
            spawnAtLocation(DroneWar.PVO_ITEM.get());
            discard();
        }
        return true;
    }
}

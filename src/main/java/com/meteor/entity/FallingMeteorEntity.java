package com.meteor.entity;

import com.meteor.event.MeteorEventManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class FallingMeteorEntity extends Entity {

    private BlockPos targetPos;
    private Vec3d fixedVelocity;
    private boolean hasImpacted = false;
    private int ticksAlive = 0;

    public FallingMeteorEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
        this.ignoreCameraFrustum = true;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    public void setTargetPos(BlockPos target) {
        this.targetPos = target;
        
        // Start closer and lower so player can see it
        double startX = target.getX() + 60;
        double startZ = target.getZ() + 60;
        double startY = target.getY() + 100;
        this.setPosition(startX, startY, startZ);
        
        Vec3d start = new Vec3d(startX, startY, startZ);
        Vec3d end = Vec3d.ofCenter(target);
        Vec3d dir = end.subtract(start).normalize();
        
        this.fixedVelocity = dir.multiply(1.8);
        this.setVelocity(fixedVelocity);
    }

    @Override
    public void tick() {
        this.prevX = this.getX();
        this.prevY = this.getY();
        this.prevZ = this.getZ();
        
        super.tick();
        ticksAlive++;

        if (hasImpacted) {
            if (ticksAlive > 10) {
                this.discard();
            }
            return;
        }

        if (fixedVelocity == null) {
            this.discard();
            return;
        }

        this.setVelocity(fixedVelocity);
        this.setPosition(
            this.getX() + fixedVelocity.x,
            this.getY() + fixedVelocity.y,
            this.getZ() + fixedVelocity.z
        );

        World world = this.getWorld();
        Vec3d pos = this.getPos();

        // MASSIVE particle effects - both server and client
        if (world instanceof ServerWorld sw) {
            // Giant fireball core
            sw.spawnParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 80, 4, 4, 4, 0.1);
            
            // Huge smoke plume
            sw.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, 30, 3, 3, 3, 0.05);
            
            // Lava spray
            sw.spawnParticles(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 20, 3, 3, 3, 0);
            
            // Bright glow particles
            sw.spawnParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 15, 2, 2, 2, 0.2);
            
            // Trail behind - spawn particles along the path
            Vec3d trailDir = fixedVelocity.normalize().multiply(-1);
            for (int i = 1; i <= 10; i++) {
                double tx = pos.x + trailDir.x * i * 2;
                double ty = pos.y + trailDir.y * i * 2;
                double tz = pos.z + trailDir.z * i * 2;
                sw.spawnParticles(ParticleTypes.FLAME, tx, ty, tz, 10, 1.5, 1.5, 1.5, 0.02);
                sw.spawnParticles(ParticleTypes.LARGE_SMOKE, tx, ty, tz, 5, 2, 2, 2, 0.01);
            }
            
            // Explosion particles for extra visibility
            sw.spawnParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 2, 1, 1, 1, 0);
            
            // Very loud sound
            if (ticksAlive % 3 == 0) {
                sw.playSound(null, this.getBlockPos(), SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 
                    SoundCategory.AMBIENT, 8.0f, 0.1f);
            }
        }

        // Impact check
        if (targetPos != null) {
            double dist = pos.distanceTo(Vec3d.ofCenter(targetPos));
            if (dist < 15 || pos.y <= targetPos.getY() + 5) {
                impact();
            }
        }
        
        if (ticksAlive > 200) {
            impact();
        }
    }

    @Override
    public boolean shouldRender(double distance) {
        return true;
    }

    private void impact() {
        if (hasImpacted) return;
        hasImpacted = true;
        
        if (getWorld() instanceof ServerWorld sw && targetPos != null) {
            MeteorEventManager.createImpact(sw, targetPos);
        }
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.contains("TargetX")) {
            targetPos = new BlockPos(nbt.getInt("TargetX"), nbt.getInt("TargetY"), nbt.getInt("TargetZ"));
        }
        if (nbt.contains("VelX")) {
            fixedVelocity = new Vec3d(nbt.getDouble("VelX"), nbt.getDouble("VelY"), nbt.getDouble("VelZ"));
        }
        hasImpacted = nbt.getBoolean("HasImpacted");
        ticksAlive = nbt.getInt("TicksAlive");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (targetPos != null) {
            nbt.putInt("TargetX", targetPos.getX());
            nbt.putInt("TargetY", targetPos.getY());
            nbt.putInt("TargetZ", targetPos.getZ());
        }
        if (fixedVelocity != null) {
            nbt.putDouble("VelX", fixedVelocity.x);
            nbt.putDouble("VelY", fixedVelocity.y);
            nbt.putDouble("VelZ", fixedVelocity.z);
        }
        nbt.putBoolean("HasImpacted", hasImpacted);
        nbt.putInt("TicksAlive", ticksAlive);
    }
}

package com.meteor.event;

import com.meteor.MeteorMod;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.*;

public class MeteorEventManager {

    private static final int MIN_INTERVAL_TICKS = 24000 * 2;
    private static final int MAX_INTERVAL_TICKS = 24000 * 5;
    private static final int CRATER_RADIUS = 10;
    private static final int NOTIFICATION_RADIUS = 256;
    private static final int MOB_SPAWN_COUNT = 4;

    private static final Map<ServerWorld, Long> nextMeteorTime = new HashMap<>();
    private static final Map<ServerWorld, List<BlockPos>> meteorSites = new HashMap<>();
    
    // Active meteor animations
    private static final Map<ServerWorld, List<MeteorAnimation>> activeMeteors = new HashMap<>();

    public static void tick(ServerWorld world) {
        if (world.getDimension().natural()) {
            long currentTime = world.getTime();
            
            if (!nextMeteorTime.containsKey(world)) {
                scheduleNextMeteor(world);
            }

            if (currentTime >= nextMeteorTime.get(world)) {
                long timeOfDay = world.getTimeOfDay() % 24000;
                boolean isNight = timeOfDay >= 13000 && timeOfDay <= 23000;
                
                if (isNight || world.getRandom().nextFloat() < 0.3f) {
                    spawnMeteor(world);
                    scheduleNextMeteor(world);
                }
            }
        }
        
        // Tick active meteor animations
        tickMeteorAnimations(world);
    }
    
    private static void tickMeteorAnimations(ServerWorld world) {
        List<MeteorAnimation> meteors = activeMeteors.get(world);
        if (meteors == null) return;
        
        Iterator<MeteorAnimation> iter = meteors.iterator();
        while (iter.hasNext()) {
            MeteorAnimation meteor = iter.next();
            meteor.tick(world);
            if (meteor.isComplete()) {
                iter.remove();
            }
        }
    }

    private static void scheduleNextMeteor(ServerWorld world) {
        long interval = MIN_INTERVAL_TICKS + world.getRandom().nextInt(MAX_INTERVAL_TICKS - MIN_INTERVAL_TICKS);
        nextMeteorTime.put(world, world.getTime() + interval);
    }

    private static void spawnMeteor(ServerWorld world) {
        List<ServerPlayerEntity> players = world.getPlayers();
        if (players.isEmpty()) return;

        ServerPlayerEntity targetPlayer = players.get(world.getRandom().nextInt(players.size()));
        
        int distance = 64 + world.getRandom().nextInt(128);
        double angle = world.getRandom().nextDouble() * Math.PI * 2;
        
        int x = (int) (targetPlayer.getX() + Math.cos(angle) * distance);
        int z = (int) (targetPlayer.getZ() + Math.sin(angle) * distance);
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);

        BlockPos impactPos = new BlockPos(x, y, z);
        launchMeteorAt(world, impactPos);
    }

    public static void launchMeteorAt(ServerWorld world, BlockPos targetPos) {
        // Create meteor animation
        MeteorAnimation meteor = new MeteorAnimation(targetPos);
        activeMeteors.computeIfAbsent(world, k -> new ArrayList<>()).add(meteor);
        
        // Notify players
        for (ServerPlayerEntity player : world.getPlayers()) {
            double distance = player.getBlockPos().getSquaredDistance(targetPos);
            if (distance <= NOTIFICATION_RADIUS * NOTIFICATION_RADIUS) {
                player.sendMessage(Text.literal("§c§lA METEOR IS FALLING FROM THE SKY!"), false);
            }
        }
        
        MeteorMod.LOGGER.info("Meteor launched towards {} {} {}", targetPos.getX(), targetPos.getY(), targetPos.getZ());
    }

    public static void triggerMeteorNearPlayer(ServerWorld world, ServerPlayerEntity player, int distance) {
        // Impact point is at distance, but meteor comes from ABOVE THE PLAYER
        double angle = world.getRandom().nextDouble() * Math.PI * 2;
        int x = (int) (player.getX() + Math.cos(angle) * distance);
        int z = (int) (player.getZ() + Math.sin(angle) * distance);
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
        
        BlockPos impactPos = new BlockPos(x, y, z);
        
        // Create meteor that starts above the PLAYER (so they can see it)
        MeteorAnimation meteor = new MeteorAnimation(impactPos, player.getBlockPos());
        activeMeteors.computeIfAbsent(world, k -> new ArrayList<>()).add(meteor);
        
        // Notify
        player.sendMessage(Text.literal("§c§lLOOK UP! A METEOR IS FALLING!"), false);
        
        MeteorMod.LOGGER.info("Meteor launched towards {} {} {}", impactPos.getX(), impactPos.getY(), impactPos.getZ());
    }

    public static void createImpact(ServerWorld world, BlockPos center) {
        // Play big explosion sound
        world.playSound(null, center, SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                SoundCategory.AMBIENT, 5.0f, 0.5f);
        
        // Notify players
        for (ServerPlayerEntity player : world.getPlayers()) {
            double distance = player.getBlockPos().getSquaredDistance(center);
            if (distance <= NOTIFICATION_RADIUS * NOTIFICATION_RADIUS) {
                player.sendMessage(Text.literal("§6§lMETEOR IMPACT!"), false);
            }
        }

        // Create crater
        createCrater(world, center);

        // Spawn mobs
        spawnGuardianMobs(world, center);

        // Store for compass
        meteorSites.computeIfAbsent(world, k -> new ArrayList<>()).add(center);

        MeteorMod.LOGGER.info("Meteor impact at {} {} {}", center.getX(), center.getY(), center.getZ());
    }

    private static void createCrater(ServerWorld world, BlockPos center) {
        // Create bowl-shaped crater
        for (int dx = -CRATER_RADIUS; dx <= CRATER_RADIUS; dx++) {
            for (int dz = -CRATER_RADIUS; dz <= CRATER_RADIUS; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq <= CRATER_RADIUS * CRATER_RADIUS) {
                    int depth = (int) (6 * (1 - Math.sqrt(distSq) / CRATER_RADIUS));
                    
                    for (int dy = -depth; dy <= 3; dy++) {
                        BlockPos pos = center.add(dx, dy, dz);
                        if (dy <= 0) {
                            world.setBlockState(pos, Blocks.AIR.getDefaultState());
                        }
                    }
                }
            }
        }

        // Place meteor block at center bottom
        BlockPos meteorPos = center.down(5);
        world.setBlockState(meteorPos, MeteorMod.METEOR_BLOCK.getDefaultState());

        // Spawn loot
        spawnLoot(world, center);

        // Add fire
        for (int i = 0; i < 12; i++) {
            int fx = center.getX() + world.getRandom().nextInt(CRATER_RADIUS * 2) - CRATER_RADIUS;
            int fz = center.getZ() + world.getRandom().nextInt(CRATER_RADIUS * 2) - CRATER_RADIUS;
            int fy = world.getTopY(Heightmap.Type.WORLD_SURFACE, fx, fz);
            BlockPos firePos = new BlockPos(fx, fy, fz);
            
            if (world.getBlockState(firePos).isAir() && world.getBlockState(firePos.down()).isSolidBlock(world, firePos.down())) {
                world.setBlockState(firePos, Blocks.FIRE.getDefaultState());
            }
        }

        // Massive explosion particles
        Vec3d particlePos = Vec3d.ofCenter(center);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, particlePos.x, particlePos.y, particlePos.z, 10, 3, 3, 3, 0);
        world.spawnParticles(ParticleTypes.FLAME, particlePos.x, particlePos.y, particlePos.z, 200, 6, 6, 6, 0.3);
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, particlePos.x, particlePos.y, particlePos.z, 100, 8, 8, 8, 0.1);
        world.spawnParticles(ParticleTypes.LAVA, particlePos.x, particlePos.y, particlePos.z, 50, 5, 5, 5, 0);
    }

    private static void spawnLoot(ServerWorld world, BlockPos center) {
        int shardCount = 3 + world.getRandom().nextInt(4);
        for (int i = 0; i < shardCount; i++) {
            double offsetX = (world.getRandom().nextDouble() - 0.5) * 6;
            double offsetZ = (world.getRandom().nextDouble() - 0.5) * 6;
            Vec3d pos = Vec3d.ofCenter(center).add(offsetX, 0, offsetZ);
            
            ItemEntity shardEntity = new ItemEntity(world, pos.x, pos.y, pos.z, 
                new ItemStack(MeteorMod.METEOR_SHARD, 1));
            shardEntity.setVelocity(
                (world.getRandom().nextDouble() - 0.5) * 0.3,
                0.3 + world.getRandom().nextDouble() * 0.2,
                (world.getRandom().nextDouble() - 0.5) * 0.3
            );
            world.spawnEntity(shardEntity);
        }

        if (world.getRandom().nextFloat() < 0.25f) {
            Vec3d pos = Vec3d.ofCenter(center);
            ItemEntity fragmentEntity = new ItemEntity(world, pos.x, pos.y, pos.z,
                new ItemStack(MeteorMod.STAR_FRAGMENT, 1));
            fragmentEntity.setVelocity(0, 0.4, 0);
            world.spawnEntity(fragmentEntity);
        }
    }

    private static void spawnGuardianMobs(ServerWorld world, BlockPos center) {
        for (int i = 0; i < MOB_SPAWN_COUNT; i++) {
            int spawnX = center.getX() + world.getRandom().nextInt(10) - 5;
            int spawnZ = center.getZ() + world.getRandom().nextInt(10) - 5;
            int spawnY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, spawnX, spawnZ);
            BlockPos spawnPos = new BlockPos(spawnX, spawnY, spawnZ);

            if (world.getRandom().nextBoolean()) {
                ZombieEntity zombie = EntityType.ZOMBIE.create(world);
                if (zombie != null) {
                    zombie.refreshPositionAndAngles(spawnPos, 0, 0);
                    zombie.setPersistent();
                    world.spawnEntity(zombie);
                }
            } else {
                SkeletonEntity skeleton = EntityType.SKELETON.create(world);
                if (skeleton != null) {
                    skeleton.refreshPositionAndAngles(spawnPos, 0, 0);
                    skeleton.setPersistent();
                    world.spawnEntity(skeleton);
                }
            }
        }
    }

    public static BlockPos getNearestMeteorSite(ServerWorld world, BlockPos playerPos) {
        List<BlockPos> sites = meteorSites.get(world);
        if (sites == null || sites.isEmpty()) {
            return null;
        }

        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (BlockPos site : sites) {
            double dist = site.getSquaredDistance(playerPos);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = site;
            }
        }

        return nearest;
    }

    public static void removeMeteorSite(ServerWorld world, BlockPos pos) {
        List<BlockPos> sites = meteorSites.get(world);
        if (sites != null) {
            sites.removeIf(site -> site.getSquaredDistance(pos) < 100);
        }
    }
    
    // Inner class for meteor animation using FallingBlockEntity
    private static class MeteorAnimation {
        private final BlockPos target;
        private Vec3d currentPos;
        private final Vec3d velocity;
        private int ticks = 0;
        private boolean complete = false;
        private List<net.minecraft.entity.FallingBlockEntity> fallingBlocks = new ArrayList<>();
        
        public MeteorAnimation(BlockPos target) {
            this(target, target);
        }
        
        public MeteorAnimation(BlockPos target, BlockPos playerPos) {
            this.target = target;
            
            // Start above player
            double startX = playerPos.getX();
            double startZ = playerPos.getZ();
            double startY = playerPos.getY() + 80;
            this.currentPos = new Vec3d(startX, startY, startZ);
            
            // Velocity towards target
            Vec3d end = Vec3d.ofCenter(target);
            Vec3d dir = end.subtract(currentPos).normalize();
            this.velocity = dir.multiply(1.2);
        }
        
        public void tick(ServerWorld world) {
            if (complete) return;
            ticks++;
            
            // First tick - spawn falling block entities
            if (ticks == 1) {
                spawnFallingBlocks(world);
            }
            
            // Update velocity of all falling blocks to move together
            for (net.minecraft.entity.FallingBlockEntity fb : fallingBlocks) {
                if (fb.isAlive()) {
                    fb.setVelocity(velocity);
                    fb.velocityModified = true;
                }
            }
            
            // Update current position
            currentPos = currentPos.add(velocity);
            
            // Spawn particles at meteor position AND along trail
            // Use EXPLOSION particles - these are visible from far away
            world.spawnParticles(ParticleTypes.EXPLOSION, 
                currentPos.x, currentPos.y, currentPos.z, 
                3, 2, 2, 2, 0);
            
            // Core flames - spawn many individual ones spread out
            for (int i = 0; i < 80; i++) {
                double ox = (world.random.nextDouble() - 0.5) * 10;
                double oy = (world.random.nextDouble() - 0.5) * 10;
                double oz = (world.random.nextDouble() - 0.5) * 10;
                world.spawnParticles(ParticleTypes.FLAME, 
                    currentPos.x + ox, currentPos.y + oy, currentPos.z + oz, 
                    1, 0, 0, 0, 0.08);
            }
            
            // Campfire smoke - bigger and more visible than regular smoke
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, 
                currentPos.x, currentPos.y, currentPos.z, 
                25, 4, 4, 4, 0.05);
            
            // Lava drips
            world.spawnParticles(ParticleTypes.LAVA, 
                currentPos.x, currentPos.y, currentPos.z, 
                20, 5, 5, 5, 0);
            
            // TRAIL - spawn along the path behind
            Vec3d trailDir = velocity.normalize().multiply(-1);
            for (int i = 1; i <= 12; i++) {
                double tx = currentPos.x + trailDir.x * i * 4;
                double ty = currentPos.y + trailDir.y * i * 4;
                double tz = currentPos.z + trailDir.z * i * 4;
                
                // Explosion particles along trail for visibility
                if (i % 2 == 0) {
                    world.spawnParticles(ParticleTypes.EXPLOSION, tx, ty, tz, 1, 1, 1, 1, 0);
                }
                
                int count = Math.max(8, 45 - i * 3);
                for (int j = 0; j < count; j++) {
                    double ox = (world.random.nextDouble() - 0.5) * 6;
                    double oy = (world.random.nextDouble() - 0.5) * 6;
                    double oz = (world.random.nextDouble() - 0.5) * 6;
                    world.spawnParticles(ParticleTypes.FLAME, 
                        tx + ox, ty + oy, tz + oz, 
                        1, 0, 0, 0, 0.03);
                }
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, tx, ty, tz, count / 3, 4, 4, 4, 0.02);
            }
            
            // Sound
            if (ticks % 3 == 0) {
                world.playSound(null, BlockPos.ofFloored(currentPos), 
                    SoundEvents.ENTITY_BLAZE_SHOOT, 
                    SoundCategory.AMBIENT, 5.0f, 0.5f);
            }
            
            // Check for impact
            double dist = currentPos.distanceTo(Vec3d.ofCenter(target));
            if (dist < 12 || currentPos.y <= target.getY() + 8) {
                cleanup(world);
                complete = true;
                createImpact(world, target);
            }
            
            if (ticks > 250) {
                cleanup(world);
                complete = true;
                createImpact(world, target);
            }
        }
        
        private void spawnFallingBlocks(ServerWorld world) {
            int size = 2;
            for (int dx = -size; dx <= size; dx++) {
                for (int dy = -size; dy <= size; dy++) {
                    for (int dz = -size; dz <= size; dz++) {
                        if (dx*dx + dy*dy + dz*dz <= size*size + 1) {
                            net.minecraft.entity.FallingBlockEntity fb = net.minecraft.entity.FallingBlockEntity.spawnFromBlock(
                                world, 
                                BlockPos.ofFloored(currentPos).add(dx, dy, dz),
                                MeteorMod.METEOR_BLOCK.getDefaultState()
                            );
                            if (fb != null) {
                                fb.setNoGravity(true);
                                fb.dropItem = false;
                                fb.setVelocity(velocity);
                                fallingBlocks.add(fb);
                            }
                        }
                    }
                }
            }
        }
        
        private void cleanup(ServerWorld world) {
            for (net.minecraft.entity.FallingBlockEntity fb : fallingBlocks) {
                if (fb.isAlive()) {
                    fb.discard();
                }
            }
            fallingBlocks.clear();
        }
        
        public boolean isComplete() {
            return complete;
        }
    }
}

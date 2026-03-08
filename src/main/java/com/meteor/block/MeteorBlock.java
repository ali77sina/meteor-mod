package com.meteor.block;

import com.meteor.MeteorMod;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

public class MeteorBlock extends Block {

    public MeteorBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, net.minecraft.loot.context.LootContextParameterSet.Builder builder) {
        List<ItemStack> drops = new java.util.ArrayList<>();
        
        // Always drop 2-4 meteor shards
        int shardCount = 2 + builder.getWorld().getRandom().nextInt(3);
        drops.add(new ItemStack(MeteorMod.METEOR_SHARD, shardCount));
        
        // 15% chance to drop a star fragment
        if (builder.getWorld().getRandom().nextFloat() < 0.15f) {
            drops.add(new ItemStack(MeteorMod.STAR_FRAGMENT, 1));
        }
        
        return drops;
    }
}

package com.meteor.item;

import com.meteor.event.MeteorEventManager;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

import java.util.Optional;

public class MeteorCompassItem extends Item {

    public MeteorCompassItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            BlockPos nearestMeteor = MeteorEventManager.getNearestMeteorSite(serverWorld, entity.getBlockPos());
            if (nearestMeteor != null) {
                RegistryKey<World> worldKey = serverWorld.getRegistryKey();
                GlobalPos globalPos = GlobalPos.create(worldKey, nearestMeteor);
                stack.set(DataComponentTypes.LODESTONE_TRACKER, 
                    new LodestoneTrackerComponent(Optional.of(globalPos), false));
            } else {
                stack.remove(DataComponentTypes.LODESTONE_TRACKER);
            }
        }
    }
}

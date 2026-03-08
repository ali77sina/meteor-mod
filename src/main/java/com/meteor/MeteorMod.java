package com.meteor;

import com.meteor.block.MeteorBlock;
import com.meteor.command.MeteorCommand;
import com.meteor.entity.FallingMeteorEntity;
import com.meteor.event.MeteorEventManager;
import com.meteor.item.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MeteorMod implements ModInitializer {
    public static final String MOD_ID = "meteor";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Entity
    public static final EntityType<FallingMeteorEntity> FALLING_METEOR = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "falling_meteor"),
            EntityType.Builder.<FallingMeteorEntity>create(FallingMeteorEntity::new, SpawnGroup.MISC)
                    .dimensions(1.0f, 1.0f)
                    .build()
    );

    // Block
    public static final Block METEOR_BLOCK = Registry.register(
            Registries.BLOCK,
            Identifier.of(MOD_ID, "meteor_block"),
            new MeteorBlock(AbstractBlock.Settings.create()
                    .strength(3.0f, 6.0f)
                    .requiresTool()
                    .luminance(state -> 12)
                    .sounds(BlockSoundGroup.STONE))
    );

    public static final Item METEOR_BLOCK_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "meteor_block"),
            new BlockItem(METEOR_BLOCK, new Item.Settings())
    );

    // Items
    public static final Item METEOR_SHARD = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "meteor_shard"),
            new Item(new Item.Settings())
    );

    public static final Item STAR_FRAGMENT = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "star_fragment"),
            new Item(new Item.Settings().rarity(net.minecraft.util.Rarity.RARE))
    );

    // Tools
    public static final Item METEOR_SWORD = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "meteor_sword"),
            new MeteorSwordItem(new Item.Settings())
    );

    public static final Item METEOR_PICKAXE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "meteor_pickaxe"),
            new MeteorPickaxeItem(new Item.Settings())
    );

    public static final Item METEOR_COMPASS = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "meteor_compass"),
            new MeteorCompassItem(new Item.Settings().maxCount(1))
    );

    public static final Item METEOR_LANTERN = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "meteor_lantern"),
            new MeteorLanternItem(new Item.Settings())
    );

    public static final Item STAR_BLADE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "star_blade"),
            new StarBladeItem(new Item.Settings())
    );

    @Override
    public void onInitialize() {
        LOGGER.info("Meteor Impact Events initialized!");

        // Register meteor command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            MeteorCommand.register(dispatcher);
        });

        // Register meteor event tick
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getWorlds().forEach(world -> {
                MeteorEventManager.tick(world);
            });
        });

        // Add items to creative tabs
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(content -> {
            content.add(METEOR_BLOCK_ITEM);
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(content -> {
            content.add(METEOR_SHARD);
            content.add(STAR_FRAGMENT);
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(content -> {
            content.add(METEOR_SWORD);
            content.add(STAR_BLADE);
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(content -> {
            content.add(METEOR_PICKAXE);
            content.add(METEOR_COMPASS);
            content.add(METEOR_LANTERN);
        });
    }
}

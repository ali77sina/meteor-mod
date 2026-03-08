package com.meteor.item;

import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.ToolComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

public class StarBladeItem extends Item {

    private static final float BASE_ATTACK_DAMAGE = 6.0f;
    private static final float NIGHT_BONUS_DAMAGE = 4.0f;
    private static final float ATTACK_SPEED = -2.4f;

    public StarBladeItem(Settings settings) {
        super(settings
                .maxDamage(600)
                .rarity(net.minecraft.util.Rarity.RARE)
                .component(DataComponentTypes.TOOL, createToolComponent())
                .attributeModifiers(createAttributeModifiers()));
    }

    private static ToolComponent createToolComponent() {
        return new ToolComponent(
                List.of(
                        ToolComponent.Rule.ofAlwaysDropping(BlockTags.SWORD_EFFICIENT, 1.5f)
                ),
                1.0f,
                2
        );
    }

    private static AttributeModifiersComponent createAttributeModifiers() {
        return AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(
                                Identifier.ofVanilla("base_attack_damage"),
                                BASE_ATTACK_DAMAGE,
                                EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                        new EntityAttributeModifier(
                                Identifier.ofVanilla("base_attack_speed"),
                                ATTACK_SPEED,
                                EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND)
                .build();
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        // Apply bonus night damage
        World world = attacker.getWorld();
        if (!world.isClient) {
            long timeOfDay = world.getTimeOfDay() % 24000;
            boolean isNight = timeOfDay >= 13000 && timeOfDay <= 23000;
            
            if (isNight) {
                target.damage(world.getDamageSources().magic(), NIGHT_BONUS_DAMAGE);
            }
        }
        
        stack.damage(1, attacker, LivingEntity.getSlotForHand(Hand.MAIN_HAND));
        return true;
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!world.isClient && state.getHardness(world, pos) != 0.0F) {
            stack.damage(2, miner, LivingEntity.getSlotForHand(Hand.MAIN_HAND));
        }
        return true;
    }
}

package com.example.customenchants;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

import java.util.Optional;

public class ModEnchantEffects {
    public static final Identifier LIFESTEAL_ID = Identifier.of(CustomEnchantsMod.MOD_ID, "lifesteal");

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) {
                return ActionResult.PASS;
            }

            if (!(entity instanceof LivingEntity target) || !target.isAlive()) {
                return ActionResult.PASS;
            }

            ItemStack stack = player.getStackInHand(hand);
            if (stack.isEmpty()) {
                return ActionResult.PASS;
            }

            Optional<RegistryEntry.Reference<Enchantment>> lifestealEntry = world.getRegistryManager()
                    .getOrThrow(RegistryKeys.ENCHANTMENT)
                    .getOptional(RegistryKey.of(RegistryKeys.ENCHANTMENT, LIFESTEAL_ID));

            if (lifestealEntry.isEmpty()) {
                return ActionResult.PASS;
            }

            int level = EnchantmentHelper.getLevel(lifestealEntry.get(), stack);
            if (level > 0) {
                player.heal(level * 2.0f);
            }

            return ActionResult.PASS;
        });
    }
}

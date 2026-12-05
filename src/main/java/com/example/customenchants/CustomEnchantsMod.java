package com.example.customenchants;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Optional;

public class CustomEnchantsMod implements ModInitializer {
    public static final String MOD_ID = "customenchants";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final List<String> PVP_ENCHANTS = List.of(
            "lifesteal", "critical", "thunder_strike", "poison_aspect",
            "wither_aspect", "frostbite", "execute", "bleed",
            "disarm", "armor_shred", "cleave", "rage"
    );

    private static final List<String> MINE_ENCHANTS = List.of(
            "double_drop", "drill_3x3", "xp_boost", "haste_aura",
            "auto_repair", "obsidian_breaker", "vein_miner", "telepathy"
    );

    private static final List<String> ARMOR_ENCHANTS = List.of(
            "mending_plus", "thorns_aura", "knockback_resist", "fire_ward",
            "magnet", "night_vision", "water_breathing", "auto_feed",
            "speed_boost", "jump_boost", "no_fall", "water_walker"
    );

    @Override
    public void onInitialize() {
        ModEnchantEffects.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("ce")
                    .requires(source -> source.hasPermissionLevel(2))
                    .then(CommandManager.literal("give")
                            .then(CommandManager.argument("enchant", IdentifierArgumentType.identifier())
                                    .suggests((ctx, builder) -> CommandSource.suggestIdentifiers(
                                            ctx.getSource().getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getIds(),
                                            builder
                                    ))
                                    .executes(ctx -> giveEnchantToHand(ctx, 1))
                                    .then(CommandManager.argument("level", IntegerArgumentType.integer(1, 10))
                                            .executes(ctx -> giveEnchantToHand(ctx, IntegerArgumentType.getInteger(ctx, "level"))))))
                    .then(CommandManager.literal("pvp").executes(ctx -> applyPresetSword(ctx, PVP_ENCHANTS, 3, "PvP")))
                    .then(CommandManager.literal("mine").executes(ctx -> applyPresetPickaxe(ctx, MINE_ENCHANTS, 5, "Mine")))
                    .then(CommandManager.literal("armor").executes(ctx -> applyPresetArmor(ctx, ARMOR_ENCHANTS, 3, "Armor"))));
        });

        LOGGER.info("CustomEnchants initialized!");
    }

    private static int giveEnchantToHand(CommandContext<ServerCommandSource> ctx, int level) {
        ServerCommandSource source = ctx.getSource();
        if (!(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player)) {
            source.sendError(Text.literal("Chi nguoi choi moi dung duoc lenh nay."));
            return 0;
        }

        ItemStack stack = player.getMainHandStack();
        if (stack.isEmpty()) {
            source.sendError(Text.literal("Hay cam vat pham tren tay chinh."));
            return 0;
        }

        Identifier id = IdentifierArgumentType.getIdentifier(ctx, "enchant");
        Registry<Enchantment> registry = source.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        Optional<RegistryEntry.Reference<Enchantment>> entry = registry.getOptional(RegistryKey.of(RegistryKeys.ENCHANTMENT, id));

        if (entry.isEmpty()) {
            source.sendError(Text.literal("Khong tim thay enchant: " + id));
            return 0;
        }

        stack.addEnchantment(entry.get(), level);
        source.sendFeedback(() -> Text.literal("Da ep " + id + " lv." + level), false);
        return 1;
    }

    private static int applyPresetSword(CommandContext<ServerCommandSource> ctx, List<String> enchants, int level, String name) {
        ServerCommandSource source = ctx.getSource();
        if (!(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player)) {
            return 0;
        }

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        addEnchantList(source, sword, enchants, level);
        player.giveItemStack(sword);
        source.sendFeedback(() -> Text.literal("Da nhan kiem preset " + name), false);
        return 1;
    }

    private static int applyPresetPickaxe(CommandContext<ServerCommandSource> ctx, List<String> enchants, int level, String name) {
        ServerCommandSource source = ctx.getSource();
        if (!(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player)) {
            return 0;
        }

        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        addEnchantList(source, pickaxe, enchants, level);
        player.giveItemStack(pickaxe);
        source.sendFeedback(() -> Text.literal("Da nhan cup preset " + name), false);
        return 1;
    }

    private static int applyPresetArmor(CommandContext<ServerCommandSource> ctx, List<String> enchants, int level, String name) {
        ServerCommandSource source = ctx.getSource();
        if (!(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player)) {
            return 0;
        }

        List<Item> pieces = List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
        for (Item item : pieces) {
            ItemStack stack = new ItemStack(item);
            addEnchantList(source, stack, enchants, level);
            player.giveItemStack(stack);
        }
        source.sendFeedback(() -> Text.literal("Da nhan bo giap preset " + name), false);
        return 1;
    }

    private static void addEnchantList(ServerCommandSource source, ItemStack stack, List<String> names, int level) {
        Registry<Enchantment> registry = source.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        for (String name : names) {
            Identifier id = Identifier.of(MOD_ID, name);
            registry.getOptional(RegistryKey.of(RegistryKeys.ENCHANTMENT, id))
                    .ifPresent(entry -> stack.addEnchantment(entry, level));
        }
    }
}

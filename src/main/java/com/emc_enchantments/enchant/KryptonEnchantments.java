package com.emc_enchantments.enchant;

import com.emc_enchantments.EmcEnchantmentsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

import java.util.List;

public final class KryptonEnchantments {
    public static final ResourceKey<Enchantment> SHIELD = key("krypton_shield");
    public static final ResourceKey<Enchantment> BUFFER = key("krypton_buffer");
    public static final ResourceKey<Enchantment> RESPIRATION = key("krypton_respiration");
    public static final ResourceKey<Enchantment> FLIGHT = key("krypton_flight");
    public static final ResourceKey<Enchantment> SOLAR = key("krypton_solar");
    public static final ResourceKey<Enchantment> HIGH_DIMENSIONAL = key("krypton_high_dimensional");
    public static final ResourceKey<Enchantment> DAMAGE = key("krypton_damage");
    public static final ResourceKey<Enchantment> HARVEST_CROP = key("krypton_harvest_crop");
    public static final ResourceKey<Enchantment> HARVEST_MINERAL = key("krypton_harvest_mineral");
    public static final List<ResourceKey<Enchantment>> ALL =
            List.of(SHIELD, BUFFER, RESPIRATION, FLIGHT, SOLAR, HIGH_DIMENSIONAL, DAMAGE, HARVEST_CROP, HARVEST_MINERAL);

    private KryptonEnchantments() {
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(EmcEnchantmentsMod.MOD_ID, path));
    }

    public static Holder<Enchantment> holder(Level level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    public static Holder<Enchantment> holder(HolderLookup.Provider registries, ResourceKey<Enchantment> key) {
        return registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    public static int level(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack.isEmpty()) {
            return 0;
        }
        return EnchantmentHelper.getItemEnchantmentLevel(holder(level, key), stack);
    }

    public static int level(HolderLookup.Provider registries, ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack.isEmpty()) {
            return 0;
        }
        return EnchantmentHelper.getItemEnchantmentLevel(holder(registries, key), stack);
    }

    public static boolean has(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
        return level(level, stack, key) > 0;
    }

    public static boolean isKrypton(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().map(key -> key.location().getNamespace().equals(EmcEnchantmentsMod.MOD_ID)).orElse(false);
    }
}

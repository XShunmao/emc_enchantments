package com.emc_enchantments.harvest;

import com.emc_enchantments.EmcEnchantmentsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class KryptonTags {
    public static final TagKey<Item> CROP_UNCHANGED = item("crop_unchanged");
    public static final TagKey<Item> MINERAL_DROPS = item("mineral_drops");
    public static final TagKey<Item> ELYTRAS = item("elytras");
    public static final TagKey<Item> KLEIN_STAR_TARGETS = item("enchantable/klein_stars");
    public static final TagKey<Block> MINERAL_ORES = BlockTags.create(id("mineral_ores"));
    public static final TagKey<DamageType> SHIELD_EXCLUDED = TagKey.create(Registries.DAMAGE_TYPE, id("shield_excluded"));
    public static final ResourceKey<DamageType> FLIGHT_EXHAUSTION =
            ResourceKey.create(Registries.DAMAGE_TYPE, id("flight_exhaustion"));

    private KryptonTags() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(EmcEnchantmentsMod.MOD_ID, path);
    }

    private static TagKey<Item> item(String path) {
        return ItemTags.create(id(path));
    }
}

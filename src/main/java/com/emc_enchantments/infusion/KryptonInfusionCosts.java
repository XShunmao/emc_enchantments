package com.emc_enchantments.infusion;

import com.emc_enchantments.harvest.KryptonTags;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.HashSet;
import java.util.Set;

/** Pure cost rules shared by the server validation and the Infuser display hook. */
public final class KryptonInfusionCosts {
    private KryptonInfusionCosts() {
    }

    public static boolean isKrypton(Holder<Enchantment> holder) {
        return holder.unwrapKey().map(key -> key.location().getNamespace().equals("emc_enchantments")).orElse(false);
    }

    public static int maxLevel(Holder<Enchantment> holder) {
        String path = holder.unwrapKey().map(key -> key.location().getPath()).orElse("");
        return switch (path) {
            case "krypton_solar", "krypton_high_dimensional" -> 5;
            default -> 1;
        };
    }

    public static int levelCost(Holder<Enchantment> holder, int targetLevel) {
        String path = holder.unwrapKey().map(key -> key.location().getPath()).orElse("");
        return levelCost(path, targetLevel);
    }

    public static int levelCost(String path, int targetLevel) {
        if (targetLevel <= 0) {
            return 0;
        }
        return switch (path) {
            case "krypton_solar" -> switch (targetLevel) {
                case 1 -> 5;
                case 2 -> 10;
                case 3 -> 15;
                case 4 -> 20;
                case 5 -> 25;
                default -> -1;
            };
            case "krypton_high_dimensional" -> switch (targetLevel) {
                case 1 -> 50;
                case 2 -> 60;
                case 3 -> 70;
                case 4 -> 80;
                case 5 -> 90;
                default -> -1;
            };
            case "krypton_shield", "krypton_buffer", "krypton_respiration", "krypton_flight",
                    "krypton_damage", "krypton_harvest_crop", "krypton_harvest_mineral" -> targetLevel == 1 ? 1 : -1;
            default -> -1;
        };
    }

    public static Set<Holder<Enchantment>> changed(ItemEnchantments pending, ItemEnchantments original) {
        Set<Holder<Enchantment>> changed = new HashSet<>();
        Set<Holder<Enchantment>> all = new HashSet<>(pending.keySet());
        all.addAll(original.keySet());
        for (Holder<Enchantment> holder : all) {
            if (pending.getLevel(holder) != original.getLevel(holder)) {
                changed.add(holder);
            }
        }
        return changed;
    }

    /**
     * Infuser normally only accepts items that vanilla considers enchantable. Krypton stars are
     * deliberately special targets, and plain books create Krypton books for the anvil route.
     */
    public static boolean needsTargetAllowance(ItemStack stack) {
        return stack.is(KryptonTags.KLEIN_STAR_TARGETS)
                || stack.is(Items.BOOK)
                || (stack.is(Items.ENCHANTED_BOOK) && containsKrypton(stack));
    }

    public static boolean isBookTarget(ItemStack stack) {
        return stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
    }

    public static boolean containsKrypton(ItemStack stack) {
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        return stored.keySet().stream().anyMatch(KryptonInfusionCosts::isKrypton);
    }

    public static boolean hasKryptonChange(ItemEnchantments pending, ItemEnchantments original) {
        return changed(pending, original).stream().anyMatch(KryptonInfusionCosts::isKrypton);
    }

    /**
     * Returns the exact cost for a transaction containing only Krypton additions/upgrades.
     * Returns -1 when this is not a Krypton-only transaction and the Infuser should use its own logic.
     */
    public static int exactCost(ItemEnchantments pending, ItemEnchantments original) {
        Set<Holder<Enchantment>> changes = changed(pending, original);
        if (changes.isEmpty() || changes.stream().noneMatch(KryptonInfusionCosts::isKrypton)) {
            return -1;
        }
        if (changes.stream().anyMatch(holder -> !isKrypton(holder))) {
            return -1;
        }
        int total = 0;
        for (Holder<Enchantment> holder : changes) {
            int target = pending.getLevel(holder);
            if (target <= original.getLevel(holder)) {
                return -1;
            }
            int cost = levelCost(holder, target);
            if (cost < 0) {
                return -1;
            }
            total += cost;
        }
        return total;
    }

    /**
     * Server-side gate for the Infuser's confirm button. It deliberately forbids combining a
     * Krypton change with vanilla enchantment edits or downgrades. Book targets are allowed so
     * players can create the Krypton books that the anvil route consumes.
     */
    public static boolean validOperation(ItemEnchantments pending, ItemEnchantments original) {
        Set<Holder<Enchantment>> changes = changed(pending, original);
        if (changes.stream().noneMatch(KryptonInfusionCosts::isKrypton)) {
            return true;
        }
        for (Holder<Enchantment> holder : changes) {
            if (!isKrypton(holder)) {
                return false;
            }
            int target = pending.getLevel(holder);
            int before = original.getLevel(holder);
            if (target <= before || target > maxLevel(holder)) {
                return false;
            }
            if (levelCost(holder, target) < 0) {
                return false;
            }
        }
        return true;
    }
}

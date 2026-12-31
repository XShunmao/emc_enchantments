package com.emc_enchantments.emc;

import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage.EmcAction;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;

/**
 * All Krypton powers draw from the same equipped Curios wallet. No cached numeric balance exists:
 * every operation reads and mutates the real ProjectE item stacks on the server thread.
 */
public final class EmcWallet {
    public static final TagKey<Item> KLEIN_STAR =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("projecte", "klein_stars"));

    private EmcWallet() {
    }

    public static boolean isEmcStar(ItemStack stack) {
        return !stack.isEmpty() && stack.is(KLEIN_STAR) && stack.getItem() instanceof IItemEmcHolder;
    }

    public static List<ItemStack> equippedStars(Player player) {
        List<ItemStack> result = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) {
                ItemStack stack = equipped.getStackInSlot(i);
                if (isEmcStar(stack)) {
                    result.add(stack);
                }
            }
        });
        return result;
    }

    public static long balance(Player player) {
        long total = 0;
        for (ItemStack stack : equippedStars(player)) {
            total += ((IItemEmcHolder) stack.getItem()).getStoredEmc(stack);
        }
        return total;
    }

    /**
     * Atomically pays from equipped stars. If any holder does not honour extraction, amounts already
     * taken are returned before reporting failure.
     */
    public static boolean pay(Player player, long amount) {
        if (amount <= 0 || balance(player) < amount) {
            return false;
        }
        long remaining = amount;
        List<Partial> taken = new ArrayList<>();
        for (ItemStack stack : equippedStars(player)) {
            if (remaining <= 0) {
                break;
            }
            IItemEmcHolder holder = (IItemEmcHolder) stack.getItem();
            long got = holder.extractEmc(stack, remaining, EmcAction.EXECUTE);
            if (got > 0) {
                taken.add(new Partial(stack, holder, got));
                remaining -= got;
            }
        }
        if (remaining > 0) {
            for (Partial partial : taken) {
                partial.holder().insertEmc(partial.stack(), partial.amount(), EmcAction.EXECUTE);
            }
            return false;
        }
        return true;
    }

    private record Partial(ItemStack stack, IItemEmcHolder holder, long amount) {
    }
}

package com.emc_enchantments.emc;

import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage.EmcAction;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosTags;

import java.util.ArrayList;
import java.util.List;

/**
 * All Krypton powers draw from the same equipped Curios wallet. No cached numeric balance exists:
 * every operation reads and mutates the real ProjectE item stacks on the server thread.
 */
public final class EmcWallet {
    /**
     * ProjectE registers its stars in projecte:klein_stars, while ProjectEX Arcanum's
     * Magnum/Colossal/Gargantuan stars and Final Star are only registered in the Curios
     * klein_star slot tag. ProjectE also feeds its own stars into that Curios tag, so
     * the Curios tag is the common union used for the wallet and for charging.
     */
    public static final TagKey<Item> KLEIN_STAR = CuriosTags.createItemTag("klein_star");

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

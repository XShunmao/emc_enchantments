package com.emc_enchantments.emc;

import com.emc_enchantments.enchant.KryptonEnchantments;
import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage.EmcAction;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.IdentityHashMap;
import java.util.Map;

public final class StarChargingHandler {
    public static final int PERIOD_TICKS = 1200;
    private static final long[] SOLAR = {10, 20, 40, 80, 160};
    private static final long[] HIGH_DIMENSIONAL = {10_000, 20_000, 40_000, 80_000, 160_000};

    private StarChargingHandler() {
    }

    public static void tick(Player player) {
        if (player.level().isClientSide() || player.tickCount == 0 || player.tickCount % PERIOD_TICKS != 0) {
            return;
        }
        Map<ItemStack, Boolean> seen = new IdentityHashMap<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            charge(player, player.getInventory().getItem(i), seen);
        }
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            var equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) {
                charge(player, equipped.getStackInSlot(i), seen);
            }
        });
    }

    private static void charge(Player player, ItemStack stack, Map<ItemStack, Boolean> seen) {
        if (!EmcWallet.isEmcStar(stack) || seen.put(stack, Boolean.TRUE) != null) {
            return;
        }
        int solar = KryptonEnchantments.level(player.level(), stack, KryptonEnchantments.SOLAR);
        int high = KryptonEnchantments.level(player.level(), stack, KryptonEnchantments.HIGH_DIMENSIONAL);
        long gain = solar > 0 ? value(SOLAR, solar) : high > 0 ? value(HIGH_DIMENSIONAL, high) : 0;
        if (gain > 0) {
            ((IItemEmcHolder) stack.getItem()).insertEmc(stack, gain, EmcAction.EXECUTE);
        }
    }

    private static long value(long[] table, int level) {
        return table[Math.max(1, Math.min(table.length, level)) - 1];
    }
}

package com.emc_enchantments.combat;

import com.emc_enchantments.emc.EmcWallet;
import com.emc_enchantments.enchant.KryptonEnchantments;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class RespirationHandler {
    private RespirationHandler() {
    }

    public static void tick(Player player) {
        if (player.level().isClientSide() || player.getAirSupply() >= 1) {
            return;
        }
        ItemStack helmet = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        if (!KryptonEnchantments.has(player.level(), helmet, KryptonEnchantments.RESPIRATION)) {
            return;
        }
        if (EmcWallet.pay(player, 1)) {
            player.setAirSupply(player.getMaxAirSupply());
        }
    }
}

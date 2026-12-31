package com.emc_enchantments;

import com.emc_enchantments.combat.CombatHandler;
import com.emc_enchantments.combat.DurabilityGuard;
import com.emc_enchantments.combat.RespirationHandler;
import com.emc_enchantments.effect.ModEffects;
import com.emc_enchantments.emc.StarChargingHandler;
import com.emc_enchantments.flight.FlightHandler;
import com.emc_enchantments.harvest.HarvestChains;
import com.emc_enchantments.harvest.HarvestHandler;
import com.emc_enchantments.harvest.OneKeyMinerCompat;
import com.emc_enchantments.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod(EmcEnchantmentsMod.MOD_ID)
public final class EmcEnchantmentsMod {
    public static final String MOD_ID = "emc_enchantments";

    public EmcEnchantmentsMod(IEventBus modBus) {
        ModEffects.EFFECTS.register(modBus);
        modBus.addListener(NetworkHandler::register);
        NeoForge.EVENT_BUS.addListener(CombatHandler::onIncoming);
        NeoForge.EVENT_BUS.addListener(CombatHandler::onDamagePre);
        NeoForge.EVENT_BUS.addListener(HarvestHandler::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(HarvestHandler::onBlockDrops);
        NeoForge.EVENT_BUS.addListener(EmcEnchantmentsMod::onPlayerTick);
        if (ModList.get().isLoaded("onekeyminer")) {
            OneKeyMinerCompat.register();
        }
        // Eagerly verify the pinned Infuser mixin at startup instead of failing when a player first opens the menu.
        try {
            Class.forName("fuzs.enchantinginfuser.world.inventory.InfuserMenu");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Enchanting Infuser menu is unavailable", e);
        }
        if (FMLEnvironment.dist.isClient()) {
            com.emc_enchantments.client.ClientBootstrap.registerRenderers();
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        StarChargingHandler.tick(player);
        DurabilityGuard.onPlayerTick(player);
        FlightHandler.tick(player);
        CombatHandler.tickOffence(player);
        RespirationHandler.tick(player);
        if (player instanceof ServerPlayer serverPlayer) {
            HarvestChains.tick(serverPlayer);
            HarvestHandler.tick(serverPlayer);
        }
    }
}

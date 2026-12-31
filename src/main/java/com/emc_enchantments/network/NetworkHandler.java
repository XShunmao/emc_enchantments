package com.emc_enchantments.network;

import com.emc_enchantments.EmcEnchantmentsMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class NetworkHandler {
    public static final int HALO_TICKS = 7;

    private NetworkHandler() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        if (FMLEnvironment.dist.isClient()) {
            com.emc_enchantments.client.ClientBootstrap.registerPayload(event);
        } else {
            event.registrar("1").playToClient(HaloPayload.TYPE, HaloPayload.STREAM_CODEC, (payload, context) -> {
            });
        }
    }

    public static void sendHalo(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HaloPayload(player.getId(), HALO_TICKS));
    }
}

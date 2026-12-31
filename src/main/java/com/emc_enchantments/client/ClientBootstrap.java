package com.emc_enchantments.client;

import com.emc_enchantments.EmcEnchantmentsMod;
import com.emc_enchantments.network.HaloPayload;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ClientBootstrap {
    private ClientBootstrap() {
    }

    public static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(HaloPayload.TYPE, HaloPayload.STREAM_CODEC,
                (payload, context) -> ClientHalo.accept(payload));
    }

    public static void registerRenderers() {
        NeoForge.EVENT_BUS.addListener(ClientBootstrap::onRenderLiving);
    }

    private static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        ClientHalo.render(event);
    }
}

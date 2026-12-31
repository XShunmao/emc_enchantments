package com.emc_enchantments.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.emc_enchantments.EmcEnchantmentsMod;
import com.emc_enchantments.network.HaloPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Short-lived colored shell. The additive "eyes" pass uses a pure white texture and our exact RGB tint. */
public final class ClientHalo {
    private static final ResourceLocation WHITE =
            ResourceLocation.fromNamespaceAndPath(EmcEnchantmentsMod.MOD_ID, "textures/entity/halo_white.png");
    private static final Map<Integer, Long> UNTIL = new HashMap<>();

    private ClientHalo() {
    }

    public static void accept(HaloPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            UNTIL.put(payload.entityId(), minecraft.level.getGameTime() + payload.durationTicks());
        }
    }

    public static void render(RenderLivingEvent.Post<?, ?> event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(event.getEntity() instanceof AbstractClientPlayer player)) {
            return;
        }
        Long until = UNTIL.get(player.getId());
        long now = minecraft.level.getGameTime();
        if (until == null) {
            return;
        }
        if (until < now) {
            UNTIL.remove(player.getId());
            return;
        }
        if (player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        if (!(event.getRenderer() instanceof PlayerRenderer renderer)) {
            return;
        }
        long remaining = until - now;
        int alpha = (int) Mth.clamp(150 + remaining * 15L, 0, 235);
        int argb = (alpha << 24) | 0x9AD0BC;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        float h = player.getBbHeight();
        pose.translate(0.0f, h * 0.5f, 0.0f);
        pose.scale(1.018f, 1.018f, 1.018f);
        pose.translate(0.0f, -h * 0.5f, 0.0f);
        model.renderToBuffer(pose, event.getMultiBufferSource().getBuffer(RenderType.eyes(WHITE)),
                event.getPackedLight(), OverlayTexture.NO_OVERLAY, argb);
        pose.popPose();
    }
}

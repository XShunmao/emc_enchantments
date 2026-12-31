package com.emc_enchantments.network;

import com.emc_enchantments.EmcEnchantmentsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record HaloPayload(int entityId, int durationTicks) implements CustomPacketPayload {
    public static final Type<HaloPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EmcEnchantmentsMod.MOD_ID, "halo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HaloPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HaloPayload::entityId,
            ByteBufCodecs.VAR_INT, HaloPayload::durationTicks,
            HaloPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

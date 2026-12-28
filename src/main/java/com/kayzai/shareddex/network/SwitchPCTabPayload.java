package com.kayzai.shareddex.network;

import com.kayzai.shareddex.SharedDexMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SwitchPCTabPayload(boolean openGlobal, int requestedBox) implements CustomPacketPayload {
    public static final Type<SwitchPCTabPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SharedDexMod.MOD_ID, "switch_pc_tab"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwitchPCTabPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SwitchPCTabPayload::openGlobal,
            ByteBufCodecs.VAR_INT, SwitchPCTabPayload::requestedBox,
            SwitchPCTabPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

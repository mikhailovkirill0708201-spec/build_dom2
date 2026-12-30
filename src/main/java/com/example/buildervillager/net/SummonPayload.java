package com.example.buildervillager.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** C2S: нажата клавиша призыва. */
public record SummonPayload() implements CustomPayload {
    public static final Id<SummonPayload> ID = new Id<>(Identifier.of("buildervillager", "summon"));
    public static final PacketCodec<RegistryByteBuf, SummonPayload> CODEC = PacketCodec.unit(new SummonPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

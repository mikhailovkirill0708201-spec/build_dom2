package com.example.buildervillager.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** S2C: открыть меню выбора дома. */
public record OpenMenuPayload(int entityId) implements CustomPayload {
    public static final Id<OpenMenuPayload> ID = new Id<>(Identifier.of("buildervillager", "open_menu"));
    public static final PacketCodec<RegistryByteBuf, OpenMenuPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, OpenMenuPayload::entityId, OpenMenuPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

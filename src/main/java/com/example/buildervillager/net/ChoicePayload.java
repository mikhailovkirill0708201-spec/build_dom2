package com.example.buildervillager.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** C2S: choice 0..6 - тип дома, -1 - убрать строителя; tip - дать чаевые. */
public record ChoicePayload(int entityId, int choice, boolean tip) implements CustomPayload {
    public static final Id<ChoicePayload> ID = new Id<>(Identifier.of("buildervillager", "choice"));
    public static final PacketCodec<RegistryByteBuf, ChoicePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ChoicePayload::entityId,
            PacketCodecs.VAR_INT, ChoicePayload::choice,
            PacketCodecs.BOOLEAN, ChoicePayload::tip,
            ChoicePayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

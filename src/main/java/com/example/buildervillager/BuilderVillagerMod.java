package com.example.buildervillager;

import com.example.buildervillager.net.ChoicePayload;
import com.example.buildervillager.net.OpenMenuPayload;
import com.example.buildervillager.net.SummonPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;

public class BuilderVillagerMod implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(SummonPayload.ID, SummonPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ChoicePayload.ID, ChoicePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenMenuPayload.ID, OpenMenuPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SummonPayload.ID,
                (payload, context) -> BuilderManager.summon(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(ChoicePayload.ID,
                (payload, context) -> BuilderManager.choose(context.player(), payload.entityId(), payload.choice(), payload.tip()));

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() || !BuilderManager.isBuilder(entity) || player.isSpectator()) {
                return ActionResult.PASS;
            }
            if (player instanceof ServerPlayerEntity serverPlayer
                    && BuilderManager.isOwner(serverPlayer, entity)
                    && !BuilderManager.isBusy(entity)
                    && ServerPlayNetworking.canSend(serverPlayer, OpenMenuPayload.ID)) {
                ServerPlayNetworking.send(serverPlayer, new OpenMenuPayload(entity.getId()));
            }
            return ActionResult.SUCCESS;
        });

        // Неуязвимость, в том числе от игроков в творческом режиме (кроме /kill).
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !BuilderManager.isBuilder(entity) || source.isOf(DamageTypes.GENERIC_KILL));

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> BuilderManager.onLoad(entity));
        ServerTickEvents.END_SERVER_TICK.register(server -> BuilderManager.tick());
        // Если мир закрывают во время стройки, дом достраивается сразу.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> BuilderManager.finishAll());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BuilderManager.clear());
    }
}

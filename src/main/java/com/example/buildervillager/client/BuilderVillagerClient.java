package com.example.buildervillager.client;

import com.example.buildervillager.net.OpenMenuPayload;
import com.example.buildervillager.net.SummonPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class BuilderVillagerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("buildervillager", "main"));
        KeyBinding summonKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.buildervillager.summon", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (summonKey.wasPressed()) {
                if (client.player != null && ClientPlayNetworking.canSend(SummonPayload.ID)) {
                    ClientPlayNetworking.send(new SummonPayload());
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.ID,
                (payload, context) -> context.client().setScreen(new BuilderScreen(payload.entityId())));
    }
}

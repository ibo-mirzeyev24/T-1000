package com.t1000;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.util.Identifier;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class T1000Client implements ClientModInitializer {
    public static final Identifier TEXTURE = new Identifier(T1000Mod.MOD_ID, "textures/entity/t1000.png");
    private static final Set<UUID> CHROME = ConcurrentHashMap.newKeySet();

    public static boolean isT1000(UUID id) {
        return CHROME.contains(id);
    }

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(T1000Mod.T1000, T1000Renderer::new);

        ClientPlayNetworking.registerGlobalReceiver(T1000Mod.SYNC, (client, handler, buf, sender) -> {
            UUID id = buf.readUuid();
            boolean on = buf.readBoolean();
            client.execute(() -> {
                if (on) CHROME.add(id); else CHROME.remove(id);
            });
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CHROME.clear());
    }
}

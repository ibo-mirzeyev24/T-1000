package com.t1000;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class T1000Mod implements ModInitializer {
    public static final String MOD_ID = "t1000";
    public static final Identifier SYNC = new Identifier(MOD_ID, "sync");

    /** Игроки, которые сейчас являются T-1000. */
    public static final Set<UUID> PLAYERS = ConcurrentHashMap.newKeySet();

    public static final EntityType<T1000Entity> T1000 = Registry.register(
            Registries.ENTITY_TYPE,
            new Identifier(MOD_ID, "t1000"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, T1000Entity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.95f))
                    .trackRangeBlocks(64)
                    .build());

    public static final Item T1000_SPAWN_EGG = Registry.register(
            Registries.ITEM,
            new Identifier(MOD_ID, "t1000_spawn_egg"),
            new SpawnEggItem(T1000, 0xC8CCD0, 0x2B2E33, new Item.Settings()));

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(T1000, T1000Entity.createAttributes());
        SpawnRestriction.register(T1000, SpawnRestriction.Location.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, T1000, 1, 1, 1);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(e -> e.add(T1000_SPAWN_EGG));

        // /t1000 — включить/выключить режим T-1000 для себя
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("t1000")
                        .requires(src -> src.isExecutedByPlayer())
                        .executes(ctx -> {
                            toggle(ctx.getSource().getPlayerOrThrow());
                            return 1;
                        })));

        // Пули и стрелы проходят сквозь игрока-T-1000
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayerEntity p
                        && PLAYERS.contains(p.getUuid())
                        && source.isIn(DamageTypeTags.IS_PROJECTILE)));

        // Каждую секунду поддерживаем эффекты (после смерти, молока и т.д.)
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (UUID id : PLAYERS) {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
                if (p != null) ensureEffects(p);
            }
        });

        // Новым игрокам показываем, кто сейчас T-1000
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            for (UUID id : PLAYERS) {
                ServerPlayNetworking.send(handler.getPlayer(), SYNC, makePacket(id, true));
            }
        });
    }

    private static final StatusEffect[] EFFECTS = {
            StatusEffects.SPEED, StatusEffects.REGENERATION,
            StatusEffects.RESISTANCE, StatusEffects.STRENGTH, StatusEffects.JUMP_BOOST
    };
    private static final int[] AMPLIFIERS = {1, 1, 0, 1, 0};

    private static void ensureEffects(ServerPlayerEntity p) {
        for (int i = 0; i < EFFECTS.length; i++) {
            if (!p.hasStatusEffect(EFFECTS[i])) {
                p.addStatusEffect(new StatusEffectInstance(EFFECTS[i], -1, AMPLIFIERS[i], false, false, true));
            }
        }
    }

    private static PacketByteBuf makePacket(UUID id, boolean on) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeUuid(id);
        buf.writeBoolean(on);
        return buf;
    }

    public static void toggle(ServerPlayerEntity player) {
        boolean on = PLAYERS.add(player.getUuid());
        if (on) {
            ensureEffects(player);
            player.sendMessage(Text.literal("Ты теперь Т-1000."), true);
        } else {
            PLAYERS.remove(player.getUuid());
            for (StatusEffect e : EFFECTS) player.removeStatusEffect(e);
            player.sendMessage(Text.literal("Ты снова человек."), true);
        }
        MinecraftServer server = player.getServer();
        if (server != null) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                ServerPlayNetworking.send(p, SYNC, makePacket(player.getUuid(), on));
            }
        }
    }
}

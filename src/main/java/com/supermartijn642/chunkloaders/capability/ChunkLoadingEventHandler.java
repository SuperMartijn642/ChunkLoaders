package com.supermartijn642.chunkloaders.capability;

import com.supermartijn642.chunkloaders.ChunkLoaders;
import com.supermartijn642.chunkloaders.packet.PacketFullCapabilityData;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Created 26/06/2022 by SuperMartijn642
 */
public class ChunkLoadingEventHandler {

    public static void registerCallbacks(){
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> onPlayerEnterLevel(player));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onPlayerJoin(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> onPlayerEnterLevel(newPlayer));
        ServerLevelEvents.LOAD.register((server, world) -> ChunkLoadingCapability.get(world).castServer().onLoadLevel());
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> onChunkLoad(level, chunk));
    }

    public static void onChunkLoad(ServerLevel level, LevelChunk chunk){
        ChunkLoadingCapability.get(level).castServer().onChunkLoad(chunk);
    }

    public static void onPlayerEnterLevel(Player player){
        if(!(player instanceof ServerPlayer))
            return;

        ChunkLoadingCapability capability = ChunkLoadingCapability.get(((ServerPlayer)player).level());
        ChunkLoaders.CHANNEL.sendToPlayer(player, new PacketFullCapabilityData(capability.castServer().writeClientInfo()));
    }

    public static void onPlayerJoin(Player player){
        if(!(player instanceof ServerPlayer))
            return;

        ChunkLoadingCapability capability = ChunkLoadingCapability.get(player.level());
        ChunkLoaders.CHANNEL.sendToPlayer(player, new PacketFullCapabilityData(capability.castServer().writeClientInfo()));
    }
}

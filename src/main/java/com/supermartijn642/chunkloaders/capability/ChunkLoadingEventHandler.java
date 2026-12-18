package com.supermartijn642.chunkloaders.capability;

import com.supermartijn642.chunkloaders.ChunkLoaders;
import com.supermartijn642.chunkloaders.packet.PacketFullCapabilityData;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Created 26/06/2022 by SuperMartijn642
 */
@Mod.EventBusSubscriber
public class ChunkLoadingEventHandler {

    @SubscribeEvent
    public static void onPlayerEnterLevel(PlayerEvent.PlayerChangedDimensionEvent e){
        if(!(e.getPlayer() instanceof ServerPlayerEntity))
            return;

        ChunkLoadingCapability capability = ChunkLoadingCapability.get(((ServerPlayerEntity)e.getPlayer()).getLevel());
        ChunkLoaders.CHANNEL.sendToPlayer(e.getPlayer(), new PacketFullCapabilityData(capability.castServer().writeClientInfo()));
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent e){
        if(!(e.getPlayer() instanceof ServerPlayerEntity))
            return;

        ChunkLoadingCapability capability = ChunkLoadingCapability.get(((ServerPlayerEntity)e.getPlayer()).getLevel());
        ChunkLoaders.CHANNEL.sendToPlayer(e.getPlayer(), new PacketFullCapabilityData(capability.castServer().writeClientInfo()));
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load e){
        if(!(e.getChunk() instanceof Chunk))
            return;

        Chunk chunk = (Chunk)e.getChunk();
        if(chunk.getLevel().isClientSide())
            return;

        ChunkLoadingCapability.get(chunk.getLevel()).castServer().onChunkLoad(chunk);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent e){
        if(!(e.getPlayer() instanceof ServerPlayerEntity))
            return;

        ChunkLoadingCapability capability = ChunkLoadingCapability.get(((ServerPlayerEntity)e.getPlayer()).getLevel());
        ChunkLoaders.CHANNEL.sendToPlayer(e.getPlayer(), new PacketFullCapabilityData(capability.castServer().writeClientInfo()));
    }
}

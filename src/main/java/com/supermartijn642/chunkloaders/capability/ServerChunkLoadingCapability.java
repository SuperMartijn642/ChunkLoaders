package com.supermartijn642.chunkloaders.capability;

import com.supermartijn642.chunkloaders.ChunkLoaderBlock;
import com.supermartijn642.chunkloaders.ChunkLoaderBlockEntity;
import com.supermartijn642.chunkloaders.ChunkLoaderType;
import com.supermartijn642.chunkloaders.ChunkLoaders;
import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import com.supermartijn642.chunkloaders.packet.*;
import com.supermartijn642.core.network.BasePacket;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.concurrent.TickDelayedTask;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.world.ForgeChunkManager;

import java.util.*;

/**
 * Created 22/02/2022 by SuperMartijn642
 */
public class ServerChunkLoadingCapability extends ChunkLoadingCapability {

    private static final UUID CHUNK_LOADER_GLOBAL_UUID = UUID.fromString("399cf0ed-1eb4-4e3d-92ca-856f579aac84");

    public ServerChunkLoadingCapability(World level){
        super(level);
    }

    public void addChunkLoader(ChunkLoaderBlockEntity entity){
        BlockPos pos = entity.getBlockPos();
        UUID owner = entity.getOwner();
        if(!this.chunkLoadersPerPlayer.containsKey(owner) || !this.chunkLoadersPerPlayer.get(owner).contains(pos)){
            ChunkPos chunkPos = new ChunkPos(pos);
            this.chunkLoadersPerChunk.putIfAbsent(chunkPos, new HashSet<>());
            this.chunkLoadersPerChunk.get(chunkPos).add(pos);
            this.chunkLoadersPerPlayer.putIfAbsent(owner, new HashSet<>());
            this.chunkLoadersPerPlayer.get(owner).add(pos);
            this.chunkLoaderCacheMap.put(pos, new ChunkLoaderCache(pos, entity.getChunkLoaderType(), owner));

            int centerChunkX = entity.getBlockPos().getX() >> 4, centerChunkZ = entity.getBlockPos().getZ() >> 4;
            int range = entity.getChunkLoaderType().getRange();
            this.availableChunksPerPlayer.putIfAbsent(owner, new HashSet<>());
            for(int x = -range + 1; x < range; x++){
                for(int z = -range + 1; z < range; z++){
                    this.availableChunksPerPlayer.get(owner).add(new ChunkPos(centerChunkX + x, centerChunkZ + z));
                }
            }

            this.sendToAllPlayers(new PackedChunkLoaderAdded(pos, owner, entity.getChunkLoaderType()));
        }
    }

    public void removeChunkLoader(ChunkLoaderBlockEntity entity){
        this.removeChunkLoader(entity.getBlockPos());
    }

    public void removeChunkLoader(BlockPos pos){
        ChunkLoaderCache cache = this.chunkLoaderCacheMap.get(pos);
        if(cache == null)
            return;

        ChunkPos chunkPos = new ChunkPos(pos);
        Set<BlockPos> chunkLoadersPerChunk = this.chunkLoadersPerChunk.get(chunkPos);
        if(chunkLoadersPerChunk != null && chunkLoadersPerChunk.contains(pos)){
            chunkLoadersPerChunk.remove(pos);
            if(chunkLoadersPerChunk.isEmpty())
                this.chunkLoadersPerChunk.remove(chunkPos);
            UUID owner = cache.owner;
            Set<BlockPos> chunkLoadersPerPlayer = this.chunkLoadersPerPlayer.get(owner);
            if(chunkLoadersPerPlayer != null){
                chunkLoadersPerPlayer.remove(pos);
                if(chunkLoadersPerPlayer.isEmpty())
                    this.chunkLoadersPerPlayer.remove(owner);
            }
            this.chunkLoaderCacheMap.remove(pos);

            Set<ChunkPos> loadedChunksPerPlayer = this.loadedChunksPerPlayer.get(owner);
            Set<ChunkPos> availableChunksPerPlayer = this.availableChunksPerPlayer.get(owner);
            int radius = cache.chunkLoaderType.getRange();
            for(int x = -radius + 1; x < radius; x++){
                loop:
                for(int z = -radius + 1; z < radius; z++){
                    ChunkPos otherChunk = new ChunkPos(chunkPos.x + x, chunkPos.z + z);
                    if(this.chunkLoadersPerPlayer.containsKey(owner)){
                        for(BlockPos chunkLoaderPos : this.chunkLoadersPerPlayer.get(owner)){
                            ChunkLoaderCache otherCache = this.chunkLoaderCacheMap.get(chunkLoaderPos);
                            if(otherCache == null)
                                continue;
                            int chunkLoaderChunkX = chunkLoaderPos.getX() >> 4, chunkLoaderChunkZ = chunkLoaderPos.getZ() >> 4;
                            ChunkLoaderType type = otherCache.chunkLoaderType;
                            if(Math.abs(chunkLoaderChunkX - otherChunk.x) < type.getRange() && Math.abs(chunkLoaderChunkZ - otherChunk.z) < type.getRange())
                                continue loop;
                        }
                    }

                    if(loadedChunksPerPlayer != null && loadedChunksPerPlayer.contains(otherChunk))
                        this.stopLoadingChunk(owner, otherChunk);
                    if(availableChunksPerPlayer != null)
                        availableChunksPerPlayer.remove(otherChunk);
                }
            }
            if(availableChunksPerPlayer != null && availableChunksPerPlayer.isEmpty())
                this.availableChunksPerPlayer.remove(owner);

            this.sendToAllPlayers(new PackedChunkLoaderRemoved(pos, owner, cache.chunkLoaderType));
        }
    }

    public void onChunkLoad(Chunk chunk){
        Set<BlockPos> chunkLoaders = this.chunkLoadersPerChunk.get(chunk.getPos());
        if(chunkLoaders == null)
            return;

        // Find chunk loaders whose block is gone
        List<BlockPos> removedChunkLoaders = null;
        for(BlockPos pos : chunkLoaders){
            if(!(chunk.getBlockState(pos).getBlock() instanceof ChunkLoaderBlock)){
                if(removedChunkLoaders == null)
                    removedChunkLoaders = new ArrayList<>();
                removedChunkLoaders.add(pos);
            }
        }
        if(removedChunkLoaders == null || this.level.getServer() == null)
            return;

        // Remove them a tick later, as chunks may be loaded whilst the loaded chunks are being iterated
        ChunkPos chunkPos = chunk.getPos();
        List<BlockPos> positions = removedChunkLoaders;
        this.level.getServer().tell(new TickDelayedTask(1, () -> {
            Chunk loadedChunk = ((ServerWorld)this.level).getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
            if(loadedChunk == null)
                return;
            for(BlockPos pos : positions){
                if(!(loadedChunk.getBlockState(pos).getBlock() instanceof ChunkLoaderBlock))
                    this.removeChunkLoader(pos);
            }
        }));
    }

    public void startLoadingChunk(UUID player, ChunkPos chunkPos){
        if(!this.canPlayerLoadChunk(player, chunkPos))
            return;

        boolean active = PlayerActivityTracker.isPlayerActive(player);
        if(active){
            this.activePlayersPerLoadedChunk.putIfAbsent(chunkPos, new HashSet<>());
            this.activePlayersPerLoadedChunk.get(chunkPos).add(player);
        }else{
            this.inactivePlayersPerLoadedChunk.putIfAbsent(chunkPos, new HashSet<>());
            this.inactivePlayersPerLoadedChunk.get(chunkPos).add(player);
        }
        this.loadedChunksPerPlayer.putIfAbsent(player, new HashSet<>());
        this.loadedChunksPerPlayer.get(player).add(chunkPos);

        if(active)
            this.loadChunk(chunkPos);

        this.sendToAllPlayers(new PackedStartLoadingChunk(player, chunkPos, active));
    }

    public void stopLoadingChunk(UUID player, ChunkPos chunkPos){
        Set<UUID> inactivePlayer = this.inactivePlayersPerLoadedChunk.get(chunkPos);
        if(inactivePlayer != null){
            inactivePlayer.remove(player);
            if(inactivePlayer.isEmpty())
                this.inactivePlayersPerLoadedChunk.remove(chunkPos);
        }
        Set<UUID> players = this.activePlayersPerLoadedChunk.get(chunkPos);
        if(players != null){
            players.remove(player);
            if(players.isEmpty())
                this.activePlayersPerLoadedChunk.remove(chunkPos);
        }
        if(players == null || players.isEmpty())
            this.unloadChunk(chunkPos);
        Set<ChunkPos> loadedChunksPerPlayer = this.loadedChunksPerPlayer.get(player);
        if(loadedChunksPerPlayer != null){
            loadedChunksPerPlayer.remove(chunkPos);
            if(loadedChunksPerPlayer.isEmpty())
                this.loadedChunksPerPlayer.remove(player);
        }

        this.sendToAllPlayers(new PackedStopLoadingChunk(player, chunkPos));
    }

    /**
     * Called when a player becomes active/inactive
     */
    public boolean togglePlayerActivity(UUID player, boolean active){
        Set<ChunkPos> chunks = this.loadedChunksPerPlayer.get(player);
        if(chunks != null){
            if(active){
                for(ChunkPos chunk : chunks){
                    Set<UUID> inactivePlayers = this.inactivePlayersPerLoadedChunk.get(chunk);
                    if(inactivePlayers != null){
                        inactivePlayers.remove(player);
                        if(inactivePlayers.isEmpty())
                            this.inactivePlayersPerLoadedChunk.remove(chunk);
                    }

                    Set<UUID> activePlayers = this.activePlayersPerLoadedChunk.computeIfAbsent(chunk, c -> new HashSet<>());
                    if(activePlayers.isEmpty())
                        this.loadChunk(chunk);
                    activePlayers.add(player);
                }
            }else{
                for(ChunkPos chunk : chunks){
                    Set<UUID> activePlayers = this.activePlayersPerLoadedChunk.get(chunk);
                    if(activePlayers != null){
                        activePlayers.remove(player);
                        if(activePlayers.isEmpty()){
                            this.activePlayersPerLoadedChunk.remove(chunk);
                            this.unloadChunk(chunk);
                        }
                    }
                    this.inactivePlayersPerLoadedChunk.putIfAbsent(chunk, new HashSet<>());
                    this.inactivePlayersPerLoadedChunk.get(chunk).add(player);
                }
            }

            this.sendToAllPlayers(new PackedTogglePlayerActivity(player, active));
            return true;
        }
        return false;
    }

    public Set<ChunkPos> getChunksToBeTicked(){
        return this.activePlayersPerLoadedChunk.keySet();
    }

    private void loadChunk(ChunkPos pos){
        ForgeChunkManager.forceChunk((ServerWorld)this.level, "chunkloaders", CHUNK_LOADER_GLOBAL_UUID, pos.x, pos.z, true, ChunkLoadersConfig.doRandomTicks.get());
    }

    private void unloadChunk(ChunkPos pos){
        ForgeChunkManager.forceChunk((ServerWorld)this.level, "chunkloaders", CHUNK_LOADER_GLOBAL_UUID, pos.x, pos.z, false, true);
        ForgeChunkManager.forceChunk((ServerWorld)this.level, "chunkloaders", CHUNK_LOADER_GLOBAL_UUID, pos.x, pos.z, false, false);
    }

    public void onLoadLevel(ForgeChunkManager.TicketHelper ticketHelper){
        // Clear all tickets and reload the ones from the capability to naturally fix possible errors when the world is reloaded
        ticketHelper.removeAllTickets(CHUNK_LOADER_GLOBAL_UUID);
        for(ChunkPos pos : this.activePlayersPerLoadedChunk.keySet())
            this.loadChunk(pos);
    }

    private void sendToAllPlayers(BasePacket packet){
        ChunkLoaders.CHANNEL.sendToDimension(this.level, packet);
    }

    public CompoundNBT writeClientInfo(){
        CompoundNBT compound = new CompoundNBT();

        // Write chunkLoaderCacheMap
        ListNBT chunkLoaderCachesTag = new ListNBT();
        for(ChunkLoaderCache cache : this.chunkLoaderCacheMap.values())
            chunkLoaderCachesTag.add(cache.write());
        compound.put("chunkLoaderCaches", chunkLoaderCachesTag);

        // Write loadedChunksPerPlayer
        ListNBT loadedChunksPerActivePlayerTag = new ListNBT();
        ListNBT loadedChunksPerInactivePlayerTag = new ListNBT();
        for(Map.Entry<UUID,Set<ChunkPos>> entry : this.loadedChunksPerPlayer.entrySet()){
            CompoundNBT playerTag = new CompoundNBT();
            playerTag.putUUID("player", entry.getKey());
            playerTag.putLongArray("chunks", entry.getValue().stream().mapToLong(ChunkPos::toLong).toArray());
            if(PlayerActivityTracker.isPlayerActive(entry.getKey()))
                loadedChunksPerActivePlayerTag.add(playerTag);
            else
                loadedChunksPerInactivePlayerTag.add(playerTag);
        }
        compound.put("loadedChunksPerActivePlayer", loadedChunksPerActivePlayerTag);
        compound.put("loadedChunksPerInactivePlayer", loadedChunksPerInactivePlayerTag);

        return compound;
    }
}

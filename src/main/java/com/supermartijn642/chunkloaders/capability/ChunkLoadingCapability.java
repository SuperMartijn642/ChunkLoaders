package com.supermartijn642.chunkloaders.capability;

import com.supermartijn642.chunkloaders.ChunkLoaders;
import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;

import java.util.*;

/**
 * Created 26/06/2022 by SuperMartijn642
 */
@AutoRegisterCapability
public class ChunkLoadingCapability {

    public static ChunkLoadingCapability get(Level level){
        return level.getCapability(ChunkLoaders.CHUNK_LOADING_CAPABILITY).orElse(null);
    }

    protected final Level level;

    /**
     * Chunks actually loaded by players
     */
    protected final Map<ChunkPos,Set<UUID>> activePlayersPerLoadedChunk = new HashMap<>();
    /**
     * Chunks actually loaded by players who've been inactive too long
     */
    protected final Map<ChunkPos,Set<UUID>> inactivePlayersPerLoadedChunk = new HashMap<>();
    /**
     * Maps chunks to the chunk loaders placed in them
     */
    protected final Map<ChunkPos,Set<BlockPos>> chunkLoadersPerChunk = new HashMap<>();
    /**
     * Maps players to the chunks they're loading
     */
    protected final Map<UUID,Set<ChunkPos>> loadedChunksPerPlayer = new HashMap<>();
    /**
     * Maps players to the chunks which are in range their chunk loaders
     */
    protected final Map<UUID,Set<ChunkPos>> availableChunksPerPlayer = new HashMap<>();
    /**
     * Maps players to the chunk loaders they own
     */
    protected final Map<UUID,Set<BlockPos>> chunkLoadersPerPlayer = new HashMap<>();
    /**
     * Maps chunk loader position to a cache of their settings
     */
    protected final Map<BlockPos,ChunkLoaderCache> chunkLoaderCacheMap = new HashMap<>();

    public ChunkLoadingCapability(Level level){
        this.level = level;
    }

    public ServerChunkLoadingCapability castServer(){
        return (ServerChunkLoadingCapability)this;
    }

    public ClientChunkLoadingCapability castClient(){
        return (ClientChunkLoadingCapability)this;
    }

    public boolean isChunkLoadedByPlayer(UUID player, ChunkPos chunkPos){
        return this.loadedChunksPerPlayer.containsKey(player) && this.loadedChunksPerPlayer.get(player).contains(chunkPos);
    }

    public boolean isChunkLoaded(ChunkPos chunkPos){
        return this.activePlayersPerLoadedChunk.containsKey(chunkPos) || this.inactivePlayersPerLoadedChunk.containsKey(chunkPos);
    }

    public Set<ChunkPos> getChunksLoadedByPlayer(UUID player){
        return Collections.unmodifiableSet(this.loadedChunksPerPlayer.getOrDefault(player, Collections.emptySet()));
    }

    public Set<UUID> getActivePlayersLoadingChunk(ChunkPos chunkPos){
        return Collections.unmodifiableSet(this.activePlayersPerLoadedChunk.getOrDefault(chunkPos, Collections.emptySet()));
    }

    public Set<UUID> getInactivePlayersLoadingChunk(ChunkPos chunkPos){
        return Collections.unmodifiableSet(this.inactivePlayersPerLoadedChunk.getOrDefault(chunkPos, Collections.emptySet()));
    }

    public boolean canPlayerLoadChunk(UUID player, ChunkPos chunkPos){
        int maxLoadedChunks = ChunkLoadersConfig.maxLoadedChunksPerPlayer.get();
        return (maxLoadedChunks <= 0 || !this.loadedChunksPerPlayer.containsKey(player) || this.loadedChunksPerPlayer.get(player).size() < maxLoadedChunks)
            && this.availableChunksPerPlayer.containsKey(player) && this.availableChunksPerPlayer.get(player).contains(chunkPos);
    }

    public CompoundTag write(){
        CompoundTag compound = new CompoundTag();

        // Write chunkLoaderCacheMap
        ListTag chunkLoaderCachesTag = new ListTag();
        for(ChunkLoaderCache cache : this.chunkLoaderCacheMap.values())
            chunkLoaderCachesTag.add(cache.write());
        compound.put("chunkLoaderCaches", chunkLoaderCachesTag);

        // Write loadedChunksPerPlayer
        ListTag loadedChunksPerPlayerTag = new ListTag();
        for(Map.Entry<UUID,Set<ChunkPos>> entry : this.loadedChunksPerPlayer.entrySet()){
            CompoundTag playerTag = new CompoundTag();
            playerTag.putIntArray("player", UUIDUtil.uuidToIntArray(entry.getKey()));
            playerTag.putLongArray("chunks", entry.getValue().stream().mapToLong(ChunkPos::pack).toArray());
            loadedChunksPerPlayerTag.add(playerTag);
        }
        compound.put("loadedChunksPerPlayer", loadedChunksPerPlayerTag);

        return compound;
    }

    public void read(CompoundTag compound){
        // Read chunkLoaderCacheMap
        ListTag chunkLoaderCachesTag = compound.getListOrEmpty("chunkLoaderCaches");
        chunkLoaderCachesTag.stream().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).map(ChunkLoaderCache::read).forEach(
            cache -> {
                this.chunkLoaderCacheMap.put(cache.chunkLoaderPos, cache);
                this.chunkLoadersPerChunk.putIfAbsent(cache.chunkPos, new HashSet<>());
                this.chunkLoadersPerChunk.get(cache.chunkPos).add(cache.chunkLoaderPos);
                this.chunkLoadersPerPlayer.putIfAbsent(cache.owner, new HashSet<>());
                this.chunkLoadersPerPlayer.get(cache.owner).add(cache.chunkLoaderPos);

                int range = cache.chunkLoaderType.getRange();
                this.availableChunksPerPlayer.putIfAbsent(cache.owner, new HashSet<>());
                for(int x = -range + 1; x < range; x++){
                    for(int z = -range + 1; z < range; z++){
                        this.availableChunksPerPlayer.get(cache.owner).add(new ChunkPos(cache.chunkPos.x() + x, cache.chunkPos.z() + z));
                    }
                }
            }
        );

        // Read loadedChunksPerPlayer
        ListTag loadedChunksPerPlayerTag = compound.getListOrEmpty("loadedChunksPerPlayer");
        int[] removedChunks = {0};
        loadedChunksPerPlayerTag.stream().filter(CompoundTag.class::isInstance).map(CompoundTag.class::cast).forEach(
            playerTag -> {
                //noinspection OptionalGetWithoutIsPresent
                UUID player = UUIDUtil.uuidFromIntArray(playerTag.getIntArray("player").get());
                Collection<ChunkPos> chunks = Arrays.stream(playerTag.getLongArray("chunks").orElseGet(() -> new long[0])).mapToObj(ChunkPos::unpack).toList();
                Set<ChunkPos> available = this.availableChunksPerPlayer.get(player);
                boolean active = PlayerActivityTracker.isPlayerActive(player);
                for(ChunkPos chunk : chunks){
                    // Skip chunks which are no longer in range of the player's chunk loaders
                    if(available == null || !available.contains(chunk)){
                        removedChunks[0]++;
                        continue;
                    }
                    this.loadedChunksPerPlayer.computeIfAbsent(player, p -> new HashSet<>()).add(chunk);
                    if(active){
                        this.activePlayersPerLoadedChunk.putIfAbsent(chunk, new HashSet<>());
                        this.activePlayersPerLoadedChunk.get(chunk).add(player);
                    }else{
                        this.inactivePlayersPerLoadedChunk.putIfAbsent(chunk, new HashSet<>());
                        this.inactivePlayersPerLoadedChunk.get(chunk).add(player);
                    }
                }
            }
        );
        if(removedChunks[0] > 0)
            ChunkLoaders.LOGGER.info("Removed {} loaded chunks which are no longer in range of their chunk loaders", removedChunks[0]);
    }
}

package com.supermartijn642.chunkloaders.mixin;

import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import com.supermartijn642.chunkloaders.capability.ChunkLoadingCapability;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Created 21/02/2023 by SuperMartijn642
 */
@Mixin(ServerChunkCache.class)
public class ServerChunkCacheMixin {

    @Shadow
    private ServerLevel level;

    @Inject(
        method = "tickChunks",
        at = @At("TAIL")
    )
    private void tickChunks(CallbackInfo ci){
        if(!ChunkLoadersConfig.doRandomTicks.get())
            return;

        int randomTickSpeed = this.level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        if(randomTickSpeed <= 0)
            return;

        //noinspection DataFlowIssue
        ServerChunkCache cache = (ServerChunkCache)(Object)this;
        for(ChunkPos pos : ChunkLoadingCapability.get(this.level).castServer().getChunksToBeTicked()){
            // Vanilla already ticks chunks with a player close enough for spawning
            if(cache.chunkMap.anyPlayerCloseEnoughForSpawning(pos) && this.level.isNaturalSpawningAllowed(pos) && this.level.shouldTickBlocksAt(pos.toLong()))
                continue;
            LevelChunk chunk = cache.getChunkNow(pos.x, pos.z);
            if(chunk != null)
                this.level.tickChunk(chunk, randomTickSpeed);
        }
    }
}

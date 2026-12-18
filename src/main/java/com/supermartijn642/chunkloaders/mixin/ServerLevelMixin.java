package com.supermartijn642.chunkloaders.mixin;

import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import com.supermartijn642.chunkloaders.capability.ChunkLoadingCapability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {

    @Inject(
        method = "tickChunk(Lnet/minecraft/world/level/chunk/LevelChunk;I)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void tickChunk(LevelChunk chunk, int tickSpeed, CallbackInfo ci){
        if(!ChunkLoadersConfig.doRandomTicks.get()){
            //noinspection DataFlowIssue
            ServerLevel level = (ServerLevel)(Object)this;
            ChunkPos pos = chunk.getPos();
            // Only skip chunks which would not be random ticked without chunk loaders
            if(ChunkLoadingCapability.get(level).castServer().getChunksToBeTicked().contains(pos)
                && !level.anyPlayerCloseEnoughForSpawning(pos)
                && !level.getForceLoadedChunks().contains(pos.pack()))
                ci.cancel();
        }
    }
}

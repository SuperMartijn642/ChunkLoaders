package com.supermartijn642.chunkloaders.capability;

import com.supermartijn642.chunkloaders.ChunkLoaders;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChunkTickets {

    private final World world;
    private final List<ForgeChunkManager.Ticket> tickets = new ArrayList<>();
    private final Map<ChunkPos,ForgeChunkManager.Ticket> ticketPerChunk = new HashMap<>();
    private boolean warned = false;

    public ChunkTickets(World world){
        this.world = world;
    }

    public void forceChunk(ChunkPos pos){
        if(this.ticketPerChunk.containsKey(pos))
            return;

        // Find a ticket which still has room for another chunk
        ForgeChunkManager.Ticket ticket = null;
        for(ForgeChunkManager.Ticket other : this.tickets){
            int maxDepth = other.getMaxChunkListDepth();
            if(maxDepth <= 0 || other.getChunkList().size() < maxDepth){
                ticket = other;
                break;
            }
        }

        // Request a new ticket if all tickets are full
        if(ticket == null){
            if(ForgeChunkManager.ticketCountAvailableFor(ChunkLoaders.instance, this.world) > 0)
                ticket = ForgeChunkManager.requestTicket(ChunkLoaders.instance, this.world, ForgeChunkManager.Type.NORMAL);
            if(ticket == null){
                if(!this.warned){
                    ChunkLoaders.LOGGER.warn("Reached Forge's chunk loading ticket limit in dimension '" + this.world.provider.getDimension() + "', further chunks will not be loaded!");
                    this.warned = true;
                }
                return;
            }
            this.tickets.add(ticket);
        }

        ForgeChunkManager.forceChunk(ticket, pos);
        this.ticketPerChunk.put(pos, ticket);
    }

    public void unforceChunk(ChunkPos pos){
        ForgeChunkManager.Ticket ticket = this.ticketPerChunk.remove(pos);
        if(ticket == null)
            return;

        ForgeChunkManager.unforceChunk(ticket, pos);
        if(ticket.getChunkList().isEmpty()){
            ForgeChunkManager.releaseTicket(ticket);
            this.tickets.remove(ticket);
        }
    }

    public void releaseAll(){
        this.tickets.forEach(ForgeChunkManager::releaseTicket);
        this.tickets.clear();
        this.ticketPerChunk.clear();
        this.warned = false;
    }
}

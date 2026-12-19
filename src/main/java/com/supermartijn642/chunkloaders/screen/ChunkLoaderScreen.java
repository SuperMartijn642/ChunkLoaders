package com.supermartijn642.chunkloaders.screen;

import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import com.supermartijn642.chunkloaders.capability.ChunkLoadingCapability;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.gui.ScreenUtils;
import com.supermartijn642.core.gui.widget.BaseWidget;
import com.supermartijn642.core.util.playerprofile.PlayerProfileCache;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;

import java.util.UUID;

/**
 * Created 7/11/2020 by SuperMartijn642
 */
public class ChunkLoaderScreen extends BaseWidget {

    private static final ResourceLocation PLAYER_ARROW = new ResourceLocation("chunkloaders", "textures/gui/player_arrow.png");

    private final ChunkPos pos;
    private final UUID chunkLoaderOwner;
    private final int mapYLevel;
    private final int mapWidth, mapHeight;

    private ChunkPos topLeftChunk;
    private String chunkLoaderOwnerName;

    public ChunkLoaderScreen(ChunkPos centerPos, UUID chunkLoaderOwner, int mapYLevel, int mapWidth, int mapHeight){
        super(0, 0, 14 + mapWidth * 18, 14 + mapHeight * 18);
        if(mapWidth % 2 == 0 || mapHeight % 2 == 0)
            throw new IllegalArgumentException("Map width and height must be uneven!");
        this.pos = centerPos;
        this.chunkLoaderOwner = chunkLoaderOwner;
        this.mapYLevel = mapYLevel;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }

    @Override
    protected void addWidgets(){
        // Create a new chunk grid
        this.topLeftChunk = new ChunkPos(this.pos.x - (this.mapWidth - 1) / 2, this.pos.z - (this.mapHeight - 1) / 2);
        this.addWidget(new ChunkGrid(6, 6, this.mapHeight, this.mapWidth, this.topLeftChunk, this.chunkLoaderOwner, this.mapYLevel));
    }

    @Override
    public ITextComponent getNarrationMessage(){
        return TextComponents.translation("chunkloaders.gui.title").get();
    }

    @Override
    public void renderBackground(int mouseX, int mouseY){
        // Side panel
        if(this.chunkLoaderOwnerName == null)
            this.chunkLoaderOwnerName = PlayerProfileCache.get(true).getUsername(this.chunkLoaderOwner);
        int usernameWidth = this.chunkLoaderOwnerName == null ? 0 : ClientUtils.getFontRenderer().getStringWidth(TextComponents.string(this.chunkLoaderOwnerName).color(TextFormatting.WHITE).format());
        int ownerHintWidth = ClientUtils.getFontRenderer().getStringWidth(TextComponents.translation("chunkloaders.gui.owner").format());
        int loadedChunksHintWidth = ClientUtils.getFontRenderer().getStringWidth(TextComponents.translation("chunkloaders.gui.loaded_chunks").format());
        int sidePanelWidth = 22 + Math.max(39 + usernameWidth, Math.max(ownerHintWidth, loadedChunksHintWidth));
        ScreenUtils.drawScreenBackground(this.width - 10, this.height / 2f - 30, sidePanelWidth, 60);
        // Center grid background
        ScreenUtils.drawScreenBackground(0, 0, this.width, this.height);

        super.renderBackground(mouseX, mouseY);
    }

    @Override
    public void renderForeground(int mouseX, int mouseY){
        super.renderForeground(mouseX, mouseY);
        this.renderPlayerMarkers();
        // Side panel
        float panelX = this.width, panelY = this.height / 2f - 30;
        // Owner
        ScreenUtils.drawString(TextComponents.translation("chunkloaders.gui.owner").get(), panelX + 5, panelY + 7);
        ScreenUtils.drawPlayerHead(this.chunkLoaderOwner, (int)panelX + 5, (int)panelY + 18, 12, 12, true);
        if(this.chunkLoaderOwnerName != null)
            ScreenUtils.drawStringWithShadow(TextComponents.string(this.chunkLoaderOwnerName).color(TextFormatting.WHITE).get(), panelX + 21, panelY + 20);
        // Loaded chunks
        ScreenUtils.drawString(TextComponents.translation("chunkloaders.gui.loaded_chunks").get(), panelX + 5, panelY + 33);
        int loadedCount = ChunkLoadingCapability.get(ClientUtils.getWorld()).getChunksLoadedByPlayer(this.chunkLoaderOwner).size();
        int maxLoaded = ChunkLoadersConfig.maxLoadedChunksPerPlayer.get();
        TextComponents.TextComponentBuilder loadedText = maxLoaded > 0 ?
            TextComponents.translation("chunkloaders.gui.loaded_chunks.count_max", loadedCount, maxLoaded).color(loadedCount < maxLoaded ? TextFormatting.WHITE : TextFormatting.RED) :
            TextComponents.translation("chunkloaders.gui.loaded_chunks.count", loadedCount).color(TextFormatting.WHITE);
        ScreenUtils.drawStringWithShadow(loadedText.get(), panelX + 5, panelY + 44);
    }

    private void renderPlayerMarkers(){
        EntityPlayer localPlayer = ClientUtils.getPlayer();
        float partialTicks = ClientUtils.getMinecraft().getRenderPartialTicks();
        double minX = this.topLeftChunk.x * 16, minZ = this.topLeftChunk.z * 16;
        int mapBlockWidth = this.mapWidth * 16, mapBlockHeight = this.mapHeight * 16;

        // Other players
        for(EntityPlayer player : ClientUtils.getWorld().playerEntities){
            if(player == localPlayer || player.isInvisibleToPlayer(localPlayer) || (player.isSpectator() && !localPlayer.isSpectator()))
                continue;
            double offsetX = lerp(partialTicks, player.prevPosX, player.posX) - minX;
            double offsetZ = lerp(partialTicks, player.prevPosZ, player.posZ) - minZ;
            if(offsetX < 0 || offsetX >= mapBlockWidth || offsetZ < 0 || offsetZ >= mapBlockHeight)
                continue;
            renderPlayerMarker(player, toScreenCoordinate(offsetX), toScreenCoordinate(offsetZ), (float)lerp(partialTicks, player.prevRotationYaw, player.rotationYaw), true);
        }

        // Local player, clamped to the grid
        double offsetX = Math.max(0, Math.min(lerp(partialTicks, localPlayer.prevPosX, localPlayer.posX) - minX, mapBlockWidth - 1));
        double offsetZ = Math.max(0, Math.min(lerp(partialTicks, localPlayer.prevPosZ, localPlayer.posZ) - minZ, mapBlockHeight - 1));
        renderPlayerMarker(localPlayer, toScreenCoordinate(offsetX), toScreenCoordinate(offsetZ), (float)lerp(partialTicks, localPlayer.prevRotationYaw, localPlayer.rotationYaw), false);
    }

    private static void renderPlayerMarker(EntityPlayer player, int x, int y, float yaw, boolean translucent){
        float alpha = translucent ? 140 / 255f : 1;

        // Border
        ScreenUtils.fillRect(x - 5, y - 5, 10, 1, 0, 0, 0, alpha);
        ScreenUtils.fillRect(x - 5, y + 4, 10, 1, 0, 0, 0, alpha);
        ScreenUtils.fillRect(x - 5, y - 4, 1, 8, 0, 0, 0, alpha);
        ScreenUtils.fillRect(x + 4, y - 4, 1, 8, 0, 0, 0, alpha);

        // Head
        ScreenUtils.bindTexture(((AbstractClientPlayer)player).getLocationSkin());
        drawTexture(x - 4, y - 4, 8, 8, 1 / 8f, 1 / 8f, 1 / 8f, 1 / 8f, alpha);

        // Facing arrow, just outside the border
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.rotate(yaw + 180, 0, 0, 1);
        GlStateManager.translate(-2.5f, -10, 0);
        ScreenUtils.bindTexture(PLAYER_ARROW);
        drawTexture(0, 0, 5, 5, 0, 0, 1, 1, alpha);
        GlStateManager.popMatrix();
    }

    private static void drawTexture(float x, float y, float width, float height, float tx, float ty, float twidth, float theight, float alpha){
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.pos(x, y + height, 0).tex(tx, ty + theight).color(1f, 1f, 1f, alpha).endVertex();
        buffer.pos(x + width, y + height, 0).tex(tx + twidth, ty + theight).color(1f, 1f, 1f, alpha).endVertex();
        buffer.pos(x + width, y, 0).tex(tx + twidth, ty).color(1f, 1f, 1f, alpha).endVertex();
        buffer.pos(x, y, 0).tex(tx, ty).color(1f, 1f, 1f, alpha).endVertex();
        tessellator.draw();

        GlStateManager.disableBlend();
    }

    private static double lerp(float partialTicks, double previous, double current){
        return previous + (current - previous) * partialTicks;
    }

    private static int toScreenCoordinate(double blockOffset){
        double chunkOffset = Math.floor(blockOffset / 16);
        return (int)(8 + chunkOffset * 18 + blockOffset - chunkOffset * 16);
    }
}

package com.supermartijn642.chunkloaders.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import com.supermartijn642.chunkloaders.capability.ChunkLoadingCapability;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.gui.ScreenUtils;
import com.supermartijn642.core.gui.widget.BaseWidget;
import com.supermartijn642.core.util.playerprofile.PlayerProfileCache;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Matrix4f;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.Vector3f;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.PlayerEntity;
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
    public void renderBackground(MatrixStack poseStack, int mouseX, int mouseY){
        // Side panel
        if(this.chunkLoaderOwnerName == null)
            this.chunkLoaderOwnerName = PlayerProfileCache.get(true).getUsername(this.chunkLoaderOwner);
        int usernameWidth = this.chunkLoaderOwnerName == null ? 0 : ClientUtils.getFontRenderer().width(TextComponents.string(this.chunkLoaderOwnerName).color(TextFormatting.WHITE).format());
        int ownerHintWidth = ClientUtils.getFontRenderer().width(TextComponents.translation("chunkloaders.gui.owner").format());
        int loadedChunksHintWidth = ClientUtils.getFontRenderer().width(TextComponents.translation("chunkloaders.gui.loaded_chunks").format());
        int sidePanelWidth = 22 + Math.max(39 + usernameWidth, Math.max(ownerHintWidth, loadedChunksHintWidth));
        ScreenUtils.drawScreenBackground(poseStack, this.width - 10, this.height / 2f - 30, sidePanelWidth, 60);
        // Center grid background
        ScreenUtils.drawScreenBackground(poseStack, 0, 0, this.width, this.height);

        super.renderBackground(poseStack, mouseX, mouseY);
    }

    @Override
    public void renderForeground(MatrixStack poseStack, int mouseX, int mouseY){
        super.renderForeground(poseStack, mouseX, mouseY);
        this.renderPlayerMarkers(poseStack);
        // Side panel
        float panelX = this.width, panelY = this.height / 2f - 30;
        // Owner
        ScreenUtils.drawString(poseStack, TextComponents.translation("chunkloaders.gui.owner").get(), panelX + 5, panelY + 7);
        ScreenUtils.drawPlayerHead(this.chunkLoaderOwner, poseStack, (int)panelX + 5, (int)panelY + 18, 12, 12, true);
        if(this.chunkLoaderOwnerName != null)
            ScreenUtils.drawStringWithShadow(poseStack, TextComponents.string(this.chunkLoaderOwnerName).color(TextFormatting.WHITE).get(), panelX + 21, panelY + 20);
        // Loaded chunks
        ScreenUtils.drawString(poseStack, TextComponents.translation("chunkloaders.gui.loaded_chunks").get(), panelX + 5, panelY + 33);
        int loadedCount = ChunkLoadingCapability.get(ClientUtils.getWorld()).getChunksLoadedByPlayer(this.chunkLoaderOwner).size();
        int maxLoaded = ChunkLoadersConfig.maxLoadedChunksPerPlayer.get();
        TextComponents.TextComponentBuilder loadedText = maxLoaded > 0 ?
            TextComponents.translation("chunkloaders.gui.loaded_chunks.count_max", loadedCount, maxLoaded).color(loadedCount < maxLoaded ? TextFormatting.WHITE : TextFormatting.RED) :
            TextComponents.translation("chunkloaders.gui.loaded_chunks.count", loadedCount).color(TextFormatting.WHITE);
        ScreenUtils.drawStringWithShadow(poseStack, loadedText.get(), panelX + 5, panelY + 44);
    }

    private void renderPlayerMarkers(MatrixStack poseStack){
        PlayerEntity localPlayer = ClientUtils.getPlayer();
        float partialTicks = ClientUtils.getMinecraft().getFrameTime();
        double minX = this.topLeftChunk.x * 16, minZ = this.topLeftChunk.z * 16;
        int mapBlockWidth = this.mapWidth * 16, mapBlockHeight = this.mapHeight * 16;

        // Other players
        for(AbstractClientPlayerEntity player : ClientUtils.getMinecraft().level.players()){
            if(player == localPlayer || player.isInvisibleTo(localPlayer) || (player.isSpectator() && !localPlayer.isSpectator()))
                continue;
            double offsetX = lerp(partialTicks, player.xo, player.getX()) - minX;
            double offsetZ = lerp(partialTicks, player.zo, player.getZ()) - minZ;
            if(offsetX < 0 || offsetX >= mapBlockWidth || offsetZ < 0 || offsetZ >= mapBlockHeight)
                continue;
            renderPlayerMarker(poseStack, player, toScreenCoordinate(offsetX), toScreenCoordinate(offsetZ), player.getViewYRot(partialTicks), true);
        }

        // Local player, clamped to the grid
        double offsetX = Math.max(0, Math.min(lerp(partialTicks, localPlayer.xo, localPlayer.getX()) - minX, mapBlockWidth - 1));
        double offsetZ = Math.max(0, Math.min(lerp(partialTicks, localPlayer.zo, localPlayer.getZ()) - minZ, mapBlockHeight - 1));
        renderPlayerMarker(poseStack, (AbstractClientPlayerEntity)localPlayer, toScreenCoordinate(offsetX), toScreenCoordinate(offsetZ), localPlayer.getViewYRot(partialTicks), false);
    }

    private static void renderPlayerMarker(MatrixStack poseStack, AbstractClientPlayerEntity player, int x, int y, float yaw, boolean translucent){
        float alpha = translucent ? 140 / 255f : 1;

        // Border
        ScreenUtils.fillRect(poseStack, x - 5, y - 5, 10, 1, 0, 0, 0, alpha);
        ScreenUtils.fillRect(poseStack, x - 5, y + 4, 10, 1, 0, 0, 0, alpha);
        ScreenUtils.fillRect(poseStack, x - 5, y - 4, 1, 8, 0, 0, 0, alpha);
        ScreenUtils.fillRect(poseStack, x + 4, y - 4, 1, 8, 0, 0, 0, alpha);

        // Head
        ScreenUtils.bindTexture(player.getSkinTextureLocation());
        drawTexture(poseStack, x - 4, y - 4, 8, 8, 1 / 8f, 1 / 8f, 1 / 8f, 1 / 8f, alpha);

        // Facing arrow, just outside the border
        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.mulPose(Vector3f.ZP.rotationDegrees(yaw + 180));
        poseStack.translate(-2.5f, -10, 0);
        ScreenUtils.bindTexture(PLAYER_ARROW);
        drawTexture(poseStack, 0, 0, 5, 5, 0, 0, 1, 1, alpha);
        poseStack.popPose();
    }

    private static void drawTexture(MatrixStack poseStack, float x, float y, float width, float height, float tx, float ty, float twidth, float theight, float alpha){
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        Matrix4f matrix = poseStack.last().pose();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        buffer.vertex(matrix, x, y + height, 0).uv(tx, ty + theight).color(1f, 1f, 1f, alpha).endVertex();
        buffer.vertex(matrix, x + width, y + height, 0).uv(tx + twidth, ty + theight).color(1f, 1f, 1f, alpha).endVertex();
        buffer.vertex(matrix, x + width, y, 0).uv(tx + twidth, ty).color(1f, 1f, 1f, alpha).endVertex();
        buffer.vertex(matrix, x, y, 0).uv(tx, ty).color(1f, 1f, 1f, alpha).endVertex();
        tessellator.end();

        RenderSystem.disableBlend();
    }

    private static double lerp(float partialTicks, double previous, double current){
        return previous + (current - previous) * partialTicks;
    }

    private static int toScreenCoordinate(double blockOffset){
        double chunkOffset = Math.floor(blockOffset / 16);
        return (int)(8 + chunkOffset * 18 + blockOffset - chunkOffset * 16);
    }
}

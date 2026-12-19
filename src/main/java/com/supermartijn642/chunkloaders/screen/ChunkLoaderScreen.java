package com.supermartijn642.chunkloaders.screen;

import com.supermartijn642.chunkloaders.ChunkLoadersConfig;
import com.supermartijn642.chunkloaders.capability.ChunkLoadingCapability;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.TextComponents;
import com.supermartijn642.core.gui.GuiGraphicsHelper;
import com.supermartijn642.core.gui.widget.BaseWidget;
import com.supermartijn642.core.gui.widget.WidgetRenderContext;
import com.supermartijn642.core.util.playerprofile.PlayerProfileCache;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import org.joml.Matrix3x2fStack;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Created 7/11/2020 by SuperMartijn642
 */
public class ChunkLoaderScreen extends BaseWidget {

    public static final ResourceLocation PLAYER_ARROW = ResourceLocation.fromNamespaceAndPath("chunkloaders", "gui/player_arrow");

    private final ChunkPos pos;
    private final UUID chunkLoaderOwner;
    private final int mapYLevel;
    private final int mapWidth, mapHeight;

    private ChunkGrid grid;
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
        this.grid = this.addWidget(new ChunkGrid(6, 6, this.mapHeight, this.mapWidth, this.topLeftChunk, this.chunkLoaderOwner, this.mapYLevel));
    }

    @Override
    public Component getNarrationMessage(){
        return TextComponents.translation("chunkloaders.gui.title").get();
    }

    @Override
    public void renderBackground(WidgetRenderContext context, GuiGraphicsHelper graphics, int mouseX, int mouseY){
        // Side panel
        if(this.chunkLoaderOwnerName == null)
            this.chunkLoaderOwnerName = PlayerProfileCache.get(true).getUsername(this.chunkLoaderOwner);
        int usernameWidth = this.chunkLoaderOwnerName == null ? 0 : ClientUtils.getFontRenderer().width(TextComponents.string(this.chunkLoaderOwnerName).color(ChatFormatting.WHITE).get());
        int ownerHintWidth = ClientUtils.getFontRenderer().width(TextComponents.translation("chunkloaders.gui.owner").get());
        int loadedChunksHintWidth = ClientUtils.getFontRenderer().width(TextComponents.translation("chunkloaders.gui.loaded_chunks").get());
        int sidePanelWidth = 22 + Math.max(39 + usernameWidth, Math.max(ownerHintWidth, loadedChunksHintWidth));
        graphics.submitDefaultScreenBackground(this.width - 10, this.height / 2f - 30, sidePanelWidth, 60);
        // Center grid background
        graphics.submitDefaultScreenBackground(0, 0, this.width, this.height);

        super.renderBackground(context, graphics, mouseX, mouseY);
    }

    @SuppressWarnings("Convert2MethodRef")
    @Override
    public void renderForeground(WidgetRenderContext context, GuiGraphicsHelper graphics, int mouseX, int mouseY){
        super.renderForeground(context, graphics, mouseX, mouseY);
        this.renderPlayerMarkers(context, graphics);
        // Side panel
        float panelX = this.width, panelY = this.height / 2f - 30;
        // Owner
        graphics.submitText(TextComponents.translation("chunkloaders.gui.owner").get(), panelX + 5, panelY + 7);
        graphics.submitPlayerHead(this.chunkLoaderOwner, (int)panelX + 5, (int)panelY + 18, 12, 12, true);
        if(this.chunkLoaderOwnerName != null)
            graphics.submitText(TextComponents.string(this.chunkLoaderOwnerName).color(ChatFormatting.WHITE).get(), panelX + 21, panelY + 20, p -> p.shadow());
        // Loaded chunks
        graphics.submitText(TextComponents.translation("chunkloaders.gui.loaded_chunks").get(), panelX + 5, panelY + 33);
        int loadedCount = ChunkLoadingCapability.get(ClientUtils.getWorld()).getChunksLoadedByPlayer(this.chunkLoaderOwner).size();
        int maxLoaded = ChunkLoadersConfig.maxLoadedChunksPerPlayer.get();
        TextComponents.TextComponentBuilder loadedText = maxLoaded > 0 ?
            TextComponents.translation("chunkloaders.gui.loaded_chunks.count_max", loadedCount, maxLoaded).color(loadedCount < maxLoaded ? ChatFormatting.WHITE : ChatFormatting.RED) :
            TextComponents.translation("chunkloaders.gui.loaded_chunks.count", loadedCount).color(ChatFormatting.WHITE);
        graphics.submitText(loadedText.get(), panelX + 5, panelY + 44, p -> p.shadow());
    }

    private void renderPlayerMarkers(WidgetRenderContext context, GuiGraphicsHelper graphics){
        LocalPlayer localPlayer = ClientUtils.getMinecraft().player;
        float partialTicks = context.partialTicks();
        double minX = this.topLeftChunk.x * 16, minZ = this.topLeftChunk.z * 16;
        int mapBlockWidth = this.mapWidth * 16, mapBlockHeight = this.mapHeight * 16;

        // Other players
        for(Player otherPlayer : ClientUtils.getWorld().players()){
            if(!(otherPlayer instanceof AbstractClientPlayer player))
                continue;
            if(player == localPlayer || player.isInvisibleTo(localPlayer) || (player.isSpectator() && !localPlayer.isSpectator()))
                continue;
            double offsetX = Mth.lerp(partialTicks, player.xo, player.getX()) - minX;
            double offsetZ = Mth.lerp(partialTicks, player.zo, player.getZ()) - minZ;
            if(offsetX < 0 || offsetX >= mapBlockWidth || offsetZ < 0 || offsetZ >= mapBlockHeight)
                continue;
            renderPlayerMarker(graphics, player, toScreenCoordinate(offsetX), toScreenCoordinate(offsetZ), player.getViewYRot(partialTicks), true);
        }

        // Local player, clamped to the grid
        double offsetX = Math.clamp(Mth.lerp(partialTicks, localPlayer.xo, localPlayer.getX()) - minX, 0, mapBlockWidth - 1);
        double offsetZ = Math.clamp(Mth.lerp(partialTicks, localPlayer.zo, localPlayer.getZ()) - minZ, 0, mapBlockHeight - 1);
        renderPlayerMarker(graphics, localPlayer, toScreenCoordinate(offsetX), toScreenCoordinate(offsetZ), localPlayer.getViewYRot(partialTicks), false);
    }

    private static void renderPlayerMarker(GuiGraphicsHelper graphics, AbstractClientPlayer player, int x, int y, float yaw, boolean translucent){
        // Border
        Consumer<GuiGraphicsHelper.RectangleProperties> borderColor = translucent ? p -> p.color(0, 0, 0, 140) : p -> p.color(0, 0, 0, 255);
        graphics.submitRectangle(x - 5, y - 5, 10, 1, borderColor);
        graphics.submitRectangle(x - 5, y + 4, 10, 1, borderColor);
        graphics.submitRectangle(x - 5, y - 4, 1, 8, borderColor);
        graphics.submitRectangle(x + 4, y - 4, 1, 8, borderColor);

        // Head
        graphics.submitTexture(player.getSkin().texture(), x - 4, y - 4, 8, 8, translucent ? p -> p.uv(1 / 8f, 1 / 8f, 1 / 8f, 1 / 8f).color(255, 255, 255, 140) : p -> p.uv(1 / 8f, 1 / 8f, 1 / 8f, 1 / 8f));

        // Facing arrow, just outside the border
        Matrix3x2fStack poseStack = graphics.poseStack();
        poseStack.pushMatrix();
        poseStack.translate(x, y);
        poseStack.rotate((float)Math.toRadians(yaw + 180));
        poseStack.translate(-2.5f, -10);
        graphics.submitSprite(PLAYER_ARROW, 0, 0, 5, 5, translucent ? p -> p.color(255, 255, 255, 140) : null);
        poseStack.popMatrix();
    }

    private static int toScreenCoordinate(double blockOffset){
        double chunkOffset = Math.floor(blockOffset / 16);
        return (int)(8 + chunkOffset * 18 + blockOffset - chunkOffset * 16);
    }
}

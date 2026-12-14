package com.supermartijn642.chunkloaders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.supermartijn642.core.ClientUtils;
import com.supermartijn642.core.render.CustomBlockEntityRenderer;
import com.supermartijn642.core.render.RenderUtils;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Created 8/18/2020 by SuperMartijn642
 */
public class ChunkLoaderBlockEntityRenderer implements CustomBlockEntityRenderer<ChunkLoaderBlockEntity,ChunkLoaderBlockEntityRenderer.State> {

    private final Block block;
    private final boolean fullRotation;

    public ChunkLoaderBlockEntityRenderer(Block block, boolean fullRotation){
        this.block = block;
        this.fullRotation = fullRotation;
    }

    @Override
    public State createStateHolder(){
        return new State();
    }

    @Override
    public void updateState(State state, ChunkLoaderBlockEntity entity, UpdateContext context){
        state.animationOffset = entity.animationOffset;
        if(!state.hasBlockRenderState){
            BlockState blockState = this.block.defaultBlockState();
            BlockStateModel model = ClientUtils.getMinecraft().getModelManager().getBlockStateModelSet().get(blockState);
            RenderUtils.setupBlockModel(state.blockRenderState, model, BlockAndTintGetter.EMPTY, BlockPos.ZERO, blockState, blockState.getSeed(BlockPos.ZERO));
            state.hasBlockRenderState = true;
        }
    }

    @Override
    public void submit(SubmitNodeCollector output, State state, RenderContext context){
        if(!state.hasBlockRenderState)
            return;

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();

        int animationOffset = state.animationOffset;
        double offset = Math.sin((System.currentTimeMillis() + animationOffset) % 5000 / 5000f * 2 * Math.PI) * 0.1;
        poseStack.translate(0, offset, 0);

        poseStack.translate(0.5, 0.5, 0.5);
        if(this.fullRotation){
            poseStack.rotate(Axis.XP, (System.currentTimeMillis() + animationOffset) % 13000 / 13000f * 2 * (float)Math.PI);
            poseStack.rotate(Axis.YP, (System.currentTimeMillis() + animationOffset) % 15000 / 15000f * 2 * (float)Math.PI);
            poseStack.rotate(Axis.ZP, (System.currentTimeMillis() + animationOffset) % 16000 / 16000f * 2 * (float)Math.PI);
        }else
            poseStack.rotate(Axis.YP, (System.currentTimeMillis() + animationOffset) % 11000 / 11000f * 2 * (float)Math.PI);
        poseStack.translate(-0.5, -0.5, -0.5);

        ModelFeatureRenderer.CrumblingOverlay breakingOverlay = context.breakingOverlay();
        state.blockRenderState.submit(poseStack, output, context.packedLight(), breakingOverlay == null ? OverlayTexture.NO_OVERLAY : breakingOverlay.progress(), 0);

        poseStack.popPose();
    }

    public static class State {
        private final BlockModelRenderState blockRenderState = new BlockModelRenderState();
        private boolean hasBlockRenderState = false;
        private int animationOffset;
    }
}

package com.Infinity.Nexus.Miner.block.entity.renderer;

import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.block.entity.MinerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class MinerBlockEntityRenderer implements BlockEntityRenderer<MinerBlockEntity, MinerBlockEntityRenderer.MinerRenderState> {

    public MinerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public MinerRenderState createRenderState() {
        return new MinerRenderState();
    }

    @Override
    public void extractRenderState(MinerBlockEntity blockEntity, MinerRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        // Sempre chame o método base primeiro
        BlockEntityRenderState.extractBase(blockEntity, state, crumblingOverlay);

        // Extrai os dados do block entity para o estado
        state.itemStack = blockEntity.getRenderStack();
        state.rotation = blockEntity.getRotation();

        // Usa o ItemModelResolver para popular o ItemStackRenderState
        var itemModelResolver = Minecraft.getInstance().getItemModelResolver();

        // Resolve o item principal
        itemModelResolver.updateForTopItem(
                state.mainItem,
                state.itemStack,
                ItemDisplayContext.FIXED,
                blockEntity.getLevel(),
                null,
                0
        );

        // Resolve o item do vidro
        ItemStack glassStack = new ItemStack(ModBlocksMiner.WHITE_CLEAR_GLASS.get());
        itemModelResolver.updateForTopItem(
                state.glassItem,
                glassStack,
                ItemDisplayContext.FIXED,
                blockEntity.getLevel(),
                null,
                0
        );
    }

    @Override
    public void submit(MinerRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        // Verifica se o item existe
        if (state.itemStack == null || state.itemStack.isEmpty()) {
            return;
        }

        // Renderiza o item principal
        {
            poseStack.pushPose();
            poseStack.translate(0.5, 1.15, 0.5);
            poseStack.scale(0.5f, 0.5f, 0.5f);
            poseStack.mulPose(Axis.YN.rotationDegrees(state.rotation));

            state.mainItem.submit(
                    poseStack,
                    collector,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    0
            );
            poseStack.popPose();
        }

        // Renderiza o vidro
        {
            poseStack.pushPose();
            poseStack.translate(0.5, 1.15, 0.5);
            poseStack.scale(0.6f, 0.6f, 0.6f);
            poseStack.mulPose(Axis.YN.rotationDegrees(state.rotation));

            state.glassItem.submit(
                    poseStack,
                    collector,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY,
                    0
            );
            poseStack.popPose();
        }
    }

    // Classe de estado que armazena os dados necessários para renderização
    public static class MinerRenderState extends BlockEntityRenderState {
        public ItemStack itemStack = ItemStack.EMPTY;
        public float rotation = 0;
        public final ItemStackRenderState mainItem = new ItemStackRenderState();
        public final ItemStackRenderState glassItem = new ItemStackRenderState();
    }
}
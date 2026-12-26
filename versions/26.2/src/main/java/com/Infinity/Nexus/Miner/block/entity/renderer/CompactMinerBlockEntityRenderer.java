package com.Infinity.Nexus.Miner.block.entity.renderer;

import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.block.entity.CompactMinerBlockEntity;
import com.Infinity.Nexus.Miner.components.MinerDataComponents;
import com.Infinity.Nexus.Miner.components.OresCodec;
import com.Infinity.Nexus.Miner.item.ModItemsMiner;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class CompactMinerBlockEntityRenderer implements BlockEntityRenderer<CompactMinerBlockEntity, CompactMinerBlockEntityRenderer.CompactMinerRenderState> {

    public CompactMinerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public CompactMinerRenderState createRenderState() {
        return new CompactMinerRenderState();
    }

    @Override
    public void extractRenderState(CompactMinerBlockEntity blockEntity, CompactMinerRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderState.extractBase(blockEntity, state, crumblingOverlay);

        state.rotation = blockEntity.getRotation();
        state.hasDataCore = false;

        // Obtém o DataCore
        ItemStack dataCore = blockEntity.getDataCore();
        if (dataCore.isEmpty() || dataCore.getItem() != ModItemsMiner.DATA_CORE.get()) {
            state.oreItems.clear();
            return;
        }

        state.hasDataCore = true;

        // Obtém os minérios COMPLETOS do DataCore
        OresCodec.OresContainer container = MinerDataComponents.getOres(dataCore);
        List<OresCodec.OreData> completeOres = container.getCompleteOres();

        // Converte para ItemStacks (limita a 16)
        state.oreItems.clear();
        int count = 0;
        for (OresCodec.OreData oreData : completeOres) {
            if (count >= 4 * 4) break;
            BuiltInRegistries.BLOCK.getOptional(oreData.blockId())
                    .ifPresent(block -> {
                        ItemStack stack = new ItemStack(block.asItem());
                        if (!stack.isEmpty()) {
                            state.oreItems.add(stack);
                        }
                    });
            count++;
        }

        // Atualiza os ItemStackRenderStates
        var itemModelResolver = Minecraft.getInstance().getItemModelResolver();

        // Resolve o DataCore (item central)
        itemModelResolver.updateForTopItem(
                state.dataCoreItem,
                dataCore,
                ItemDisplayContext.FIXED,
                blockEntity.getLevel(),
                null,
                0
        );

        // Resolve os minérios
        state.itemRenderStates.clear();
        for (ItemStack stack : state.oreItems) {
            ItemStackRenderState renderState = new ItemStackRenderState();
            itemModelResolver.updateForTopItem(
                    renderState,
                    stack,
                    ItemDisplayContext.FIXED,
                    blockEntity.getLevel(),
                    null,
                    0
            );
            state.itemRenderStates.add(renderState);
        }

        // Resolve o vidro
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
    public void submit(CompactMinerRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!state.hasDataCore) return;

        int oreCount = state.itemRenderStates.size();

        if (oreCount > 0) {
            // Calcula o espaçamento para o grid 4x4 dentro do espaço 0.2 a 0.8
            float spacing = 0.2f - 0.2f / (15); // +1 para margens
            float startX = 0f + spacing;
            float startZ = 0f + spacing;

            for (int i = 0; i < oreCount; i++) {
                int row = i / 4;
                int col = i % 4;

                // Posição fixa no grid
                float x = startX + (col * spacing);
                float z = startZ + (row * spacing);
                float y = 1.04f - 0.1f;

                poseStack.pushPose();
                poseStack.translate(x, y, z);

                // Rotaciona para ficar deitado (face para cima)
                poseStack.mulPose(Axis.XP.rotationDegrees(90f));

                // Tamanho fixo para todos os itens
                poseStack.scale( 0.25f,  0.25f,  0.25f);

                state.itemRenderStates.get(i).submit(
                        poseStack,
                        collector,
                        state.lightCoords,
                        OverlayTexture.NO_OVERLAY,
                        0
                );
                poseStack.popPose();
            }
        }
    }

    // ============ RENDER STATE ============
    public static class CompactMinerRenderState extends BlockEntityRenderState {
        public boolean hasDataCore = false;
        public float rotation = 0;
        public final List<ItemStack> oreItems = new ArrayList<>();
        public final List<ItemStackRenderState> itemRenderStates = new ArrayList<>();
        public final ItemStackRenderState dataCoreItem = new ItemStackRenderState();
        public final ItemStackRenderState glassItem = new ItemStackRenderState();
    }
}
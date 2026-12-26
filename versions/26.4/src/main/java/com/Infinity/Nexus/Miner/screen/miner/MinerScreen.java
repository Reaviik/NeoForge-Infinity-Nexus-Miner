package com.Infinity.Nexus.Miner.screen.miner;

import com.Infinity.Nexus.Core.items.ModItems;
import com.Infinity.Nexus.Core.renderer.EnergyInfoArea;
import com.Infinity.Nexus.Core.renderer.InfoArea;
import com.Infinity.Nexus.Core.renderer.RenderScreenTooltips;
import com.Infinity.Nexus.Core.utils.MouseUtil;
import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.networking.packet.AssembleMinerC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.Collections;
import java.util.List;

public class MinerScreen extends AbstractContainerScreen<MinerMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(InfinityNexusMiner.MOD_ID, "textures/gui/miner_gui.png");
    private static final Identifier TEXTURE_SLOTS = Identifier.fromNamespaceAndPath(InfinityNexusMiner.MOD_ID, "textures/gui/miner_slots_gui.png");

    private static final int GUI_WIDTH = 176;
    private static final int GUI_HEIGHT = 166;

    private EnergyInfoArea energyInfoArea;
    private Button assembleButton;

    public MinerScreen(MinerMenu pMenu, Inventory pPlayerInventory, Component pTitle) {
        super(pMenu, pPlayerInventory, pTitle, GUI_WIDTH, GUI_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;
        assignEnergyInfoArea();

        this.assembleButton = addRenderableWidget(
                Button.builder(
                                Component.literal(" "),
                                this::handleExampleButton)
                        .bounds(this.leftPos + 152, this.topPos - 10, 8, 9)
                        .tooltip(Tooltip.create(Component.literal("Click a component on the outside of the Miner to assemble it")))
                        .build());
        this.assembleButton.setAlpha(0.0F);
    }

    private void assignEnergyInfoArea() {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        energyInfoArea = new EnergyInfoArea(x + 159, y + 6, menu.getEnergyStorage());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor pGuiGraphics) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        int mouseX = pGuiGraphics.mouseX();
        int mouseY = pGuiGraphics.mouseY();

        pGuiGraphics.textRenderer().accept(8, 74, this.playerInventoryTitle);
        pGuiGraphics.textRenderer().accept(8, -9, this.title);


        renderEnergyAreaTooltips(pGuiGraphics, mouseX, mouseY, x, y);
        renderTooltips(pGuiGraphics, mouseX, mouseY, x, y);

        InfoArea.draw(pGuiGraphics);
        super.extractLabels(pGuiGraphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor pGuiGraphics) {
        super.extractBackground(pGuiGraphics);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        int mouseX = pGuiGraphics.mouseX();
        int mouseY = pGuiGraphics.mouseY();

        drawStatusInfo(pGuiGraphics, x, y);

        pGuiGraphics.blit(GuiPipeline.TEXTURED, TEXTURE, x + 2, y - 14, 2, 167, 174, 64, 256, 256);
        pGuiGraphics.blit(GuiPipeline.TEXTURED, TEXTURE, x, y, 0, 0, imageWidth, imageHeight, 256, 256);

        if (Minecraft.getInstance().hasShiftDown()) {
            pGuiGraphics.blit(GuiPipeline.TEXTURED, TEXTURE_SLOTS, x, y, 0, 0, imageWidth, imageHeight, 256, 256);
            RenderScreenTooltips.renderComponentSlotTooltip(pGuiGraphics, TEXTURE, x - 15, y + 10, 193, 84, 18, 131);
            RenderScreenTooltips.renderComponentSlotTooltip(pGuiGraphics, TEXTURE_SLOTS, x - 15, y + 10, 193, 84, 18, 131);
        } else {
            if (isMouseAboveArea(mouseX, mouseY, x, y, -14, 10, 20, 52)) {
                RenderScreenTooltips.renderComponentSlotTooltip(pGuiGraphics, TEXTURE, x - 15, y + 10, 193, 84, 18, 131);
            } else {
                RenderScreenTooltips.renderComponentSlotTooltip(pGuiGraphics, TEXTURE, x - 3, y + 10, 193, 84, 4, 131);
            }
        }

        renderProgressArrow(pGuiGraphics, x, y);
        energyInfoArea.render(pGuiGraphics);
    }

    private void handleExampleButton(AbstractButton button) {
        if (menu.blockEntity != null && menu.blockEntity.getLevel() != null && menu.blockEntity.getLevel().isClientSide()) {
            ClientPacketDistributor.sendToServer(new AssembleMinerC2SPacket(menu.blockEntity.getBlockPos()));
        }
    }

    private void renderEnergyAreaTooltips(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, int x, int y) {

        if (isMouseAboveArea(pMouseX, pMouseY, x, y, 159, 6, 6, 62)) {
            RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, energyInfoArea.getTooltips(), pMouseX, pMouseY, x, y);
        }
    }

    private void renderTooltips(GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, int x, int y) {
        if (Minecraft.getInstance().hasShiftDown()) {
            if (isMouseAboveArea(pMouseX, pMouseY, x, y, -11, 10, 16, 52)) {
                RenderScreenTooltips.renderUpgradeSlotTooltipAndItems(this.font, pGuiGraphics, pMouseX, pMouseY, x, y);
            } else if (isMouseAboveArea(pMouseX, pMouseY, x, y, 7, 28, 17, 17)) {
                RenderScreenTooltips.renderComponentSlotTooltipAndItems(this.font, pGuiGraphics, pMouseX, pMouseY, x, y);
            } else if (isMouseAboveArea(pMouseX, pMouseY, x, y, 25, 28, 17, 17)) {
                //TODO Structure Slot
                List<Component> structureTooltip = List.of(Component.translatable("tooltip.infinity_nexus_miner.structure_slot_tooltip"));
                RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, structureTooltip, pMouseX, pMouseY, x, y);
            } else if (isMouseAboveArea(pMouseX, pMouseY, x, y, 79, 10, 53, 53)) {
                //TODO Output Slot
                List<Component> outputTooltip = List.of(Component.translatable("tooltip.infinity_nexus_miner.output_slot_tooltip"));
                RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, outputTooltip, pMouseX, pMouseY, x, y);
            } else if (isMouseAboveArea(pMouseX, pMouseY, x, y, 43, 10, 17, 17)) {
                //TODO Enchant Slot
                List<Component> enchantTooltip = List.of(Component.translatable("tooltip.infinity_nexus_miner.enchant_slot_tooltip"));
                RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, enchantTooltip, pMouseX, pMouseY, x, y);
            } else if (isMouseAboveArea(pMouseX, pMouseY, x, y, 43, 28, 17, 17)) {
                //TODO Linking Slot
                List<Component> linkingTooltip = List.of(Component.translatable("tooltip.infinity_nexus_miner.linking_slot_tooltip"));
                RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, linkingTooltip, pMouseX, pMouseY, x, y);
            } else if (isMouseAboveArea(pMouseX, pMouseY, x, y, 43, 46, 17, 17)) {
                //TODO Fuel Slot
                List<Component> fuelTooltip = List.of(Component.translatable("tooltip.infinity_nexus_miner.fuel_slot_tooltip"));
                RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, fuelTooltip, pMouseX, pMouseY, x, y);
            }
        }
        if (isMouseAboveArea(pMouseX, pMouseY, x, y, 146, 6, 6, 62)) {
            Component text = Component.literal((int) (((double) menu.getScaledProgress() / 61) * 100) + "%");

            RenderScreenTooltips.renderTooltipArea(this.font, pGuiGraphics, Collections.singletonList(text), pMouseX, pMouseY, x, y);
        }


    }

    private void renderProgressArrow(GuiGraphicsExtractor pGuiGraphics, int x, int y) {
        if (menu.isCrafting()) {
            pGuiGraphics.blit(GuiPipeline.TEXTURED, TEXTURE, x + 210, y + 68, 240, 62, -64, -menu.getScaledProgress(), 256, 256);
        }
    }

    private void drawStatusInfo(GuiGraphicsExtractor pGuiGraphics, int x, int y) {
        int index = y;

        int[] displayInfo = menu.getDisplayInfo();
        int hasRedstoneSignal = displayInfo[0];
        int hasComponent = displayInfo[1];
        int hasEnoughEnergy = displayInfo[2];
        int hasStructure = displayInfo[3];
        int hasSlotFree = displayInfo[4];
        int hasRecipe = displayInfo[5];

        String on = "§f]§a✅§f[ §e";
        String off = "§f]§4❎§f[ §c";

        String hasLink = menu.getHasLink();
        ItemStack linkedBlock = menu.getLikedBlock();

        if (hasRedstoneSignal == 1) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.redstone").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.redstone").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(Items.LEVER), x + 178, index - 4);
        index += 15;

        if (hasComponent == 0) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.component").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.component").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(ModItems.REDSTONE_COMPONENT.get()), x + 178, index - 4);
        index += 15;

        if (hasEnoughEnergy == 0) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.energy").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.energy").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(Items.REDSTONE), x + 178, index - 4);
        index += 15;

        if (hasStructure == 0) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.structure").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.structure").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(ModBlocksMiner.STRUCTURAL_BLOCK.get()), x + 178, index - 4);
        index += 15;

        if (hasSlotFree == 0) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.slot").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.slot").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(Items.CHEST), x + 178, index - 4);
        index += 15;

        if (hasRecipe == 1) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.ores").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.ores").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(Items.COAL_ORE), x + 178, index - 4);
        index += 15;

        if (linkedBlock != null && linkedBlock.getItem() != Items.AIR) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + hasLink));
            pGuiGraphics.fakeItem(linkedBlock, x + 178, index - 4);
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(off + "§c" + hasLink));
            pGuiGraphics.fakeItem(new ItemStack(ModItems.LINKING_TOOL.get()), x + 178, index - 4);
        }
        index += 15;

        if (hasRedstoneSignal == 0 && hasComponent == 1 && hasEnoughEnergy == 1 &&
                hasStructure == 1 && hasSlotFree == 1 && hasRecipe == 0) {
            pGuiGraphics.textRenderer().accept(x + 196, index, Component.nullToEmpty(on + "§e" + Component.translatable("gui.infinity_nexus_miner.mining").getString()));
        } else {
            pGuiGraphics.textRenderer().accept(x + 196, index,
                    Component.nullToEmpty(off + "§c" + Component.translatable("gui.infinity_nexus_miner.mining").getString()));
        }
        pGuiGraphics.fakeItem(new ItemStack(Items.IRON_PICKAXE), x + 178, index - 4);
    }

    private boolean isMouseAboveArea(int pMouseX, int pMouseY, int x, int y, int offsetX, int offsetY, int width, int height) {
        return MouseUtil.isMouseOver(pMouseX, pMouseY, x + offsetX, y + offsetY, width, height);
    }
}
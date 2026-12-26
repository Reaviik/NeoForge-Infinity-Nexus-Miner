package com.Infinity.Nexus.Miner.screen.compact;

import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import com.Infinity.Nexus.Core.screen.BaseAbstractContainerMenu;
import com.Infinity.Nexus.Core.slots.*;
import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.block.entity.CompactMinerBlockEntity;
import com.Infinity.Nexus.Miner.screen.ModMenuTypes;
import com.Infinity.Nexus.Miner.slots.DataCoreSlot;
import com.Infinity.Nexus.Miner.slots.EnchantSlot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

public class CompactMinerMenu extends BaseAbstractContainerMenu {
    public final CompactMinerBlockEntity blockEntity;
    private final Level level;
    private EnergyHandler energyStorage;
    private final ContainerData data;
    private static final int slots = 16;
    private IndexModifier<ItemResource> slotModifier = null;

    public CompactMinerMenu(int pContainerId, Inventory inv, FriendlyByteBuf extraData) {
        this(pContainerId, inv, (CompactMinerBlockEntity) inv.player.level().getBlockEntity(extraData.readBlockPos()), new SimpleContainerData(8), new RestrictedItemStackHandler(16));
    }

    public CompactMinerMenu(int pContainerId, Inventory inv, CompactMinerBlockEntity entity, ContainerData data, RestrictedItemStackHandler iItemHandler) {
        super(ModMenuTypes.COMPACT_MINER_MENU.get(), pContainerId, slots);
        checkContainerSize(inv, slots);
        blockEntity = entity;
        energyStorage = blockEntity.getEnergyStorage();
        level = inv.player.level();
        this.data = data;

        addPlayerInventory(inv);
        addPlayerHotbar(inv);

        // ============ OUTPUT SLOTS (9 slots - 3x3) ============
        this.addSlot(new ResultSlot(iItemHandler, 0, 80, 11));
        this.addSlot(new ResultSlot(iItemHandler, 1, 98, 11));
        this.addSlot(new ResultSlot(iItemHandler, 2, 116, 11));
        this.addSlot(new ResultSlot(iItemHandler, 3, 80, 29));
        this.addSlot(new ResultSlot(iItemHandler, 4, 98, 29));
        this.addSlot(new ResultSlot(iItemHandler, 5, 116, 29));
        this.addSlot(new ResultSlot(iItemHandler, 6, 80, 47));
        this.addSlot(new ResultSlot(iItemHandler, 7, 98, 47));
        this.addSlot(new ResultSlot(iItemHandler, 8, 116, 47));

        // ============ UPGRADE SLOTS (4 slots) ============
        this.addSlot(new UpgradeSlot(iItemHandler, 9, -11, 11));
        this.addSlot(new UpgradeSlot(iItemHandler, 10, -11, 23));
        this.addSlot(new UpgradeSlot(iItemHandler, 11, -11, 35));
        this.addSlot(new UpgradeSlot(iItemHandler, 12, -11, 47));

        // ============ COMPONENT SLOT ============
        this.addSlot(new ComponentSlot(iItemHandler, 13, 8, 29));

        // ============ DATA CORE SLOT ============
        this.addSlot(new DataCoreSlot(iItemHandler, 14, 26, 29));

        // ============ FORTUNE/ENCHANT SLOT ============
        this.addSlot(new EnchantSlot(iItemHandler, 15, 44, 29));

        addDataSlots(data);
    }

    public boolean isCrafting() {
        return data.get(0) > 0 && data.get(2) == 0; // progress > 0 e sem redstone
    }

    public int getScaledProgress() {
        int progress = this.data.get(0);
        int maxProgress = this.data.get(1);
        int progressArrowSize = 62;
        return maxProgress != 0 && progress != 0 ? progress * progressArrowSize / maxProgress : 0;
    }

    public CompactMinerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public EnergyHandler getEnergyStorage() {
        return energyStorage;
    }

    @Override
    public boolean stillValid(Player pPlayer) {
        return stillValid(ContainerLevelAccess.create(this.getBlockEntity().getLevel(), this.getBlockEntity().getBlockPos()),
                pPlayer, ModBlocksMiner.COMPACT_MINER.get());
    }

    public int[] getDisplayInfo() {
        return new int[]{
                data.get(2), // hasRedstoneSignal
                data.get(5), // hasComponent
                data.get(6), // hasEnoughEnergy
                data.get(4), // hasOutputSpace
                data.get(7), // hasRecipe (tem minério no DataCore)
                data.get(3)  // isWorking
        };
    }
}
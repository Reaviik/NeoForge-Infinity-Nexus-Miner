package com.Infinity.Nexus.Miner.block.entity;

import com.Infinity.Nexus.Core.component.CoreDataComponents;
import com.Infinity.Nexus.Core.block.entity.common.SetMachineLevel;
import com.Infinity.Nexus.Core.block.entity.common.SetUpgradeLevel;
import com.Infinity.Nexus.Core.fakePlayer.IFFakePlayer;
import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import com.Infinity.Nexus.Core.items.ModItems;
import com.Infinity.Nexus.Core.utils.ItemStackHandlerUtils;
import com.Infinity.Nexus.Core.utils.ModEnergyStorage;
import com.Infinity.Nexus.Core.utils.ModUtils;
import com.Infinity.Nexus.Miner.block.custom.Miner;
import com.Infinity.Nexus.Miner.config.Config;
import com.Infinity.Nexus.Miner.config.ConfigUtils;
import com.Infinity.Nexus.Miner.recipes.MinerRecipe;
import com.Infinity.Nexus.Miner.recipes.MinerRecipeInput;
import com.Infinity.Nexus.Miner.recipes.ModRecipes;
import com.Infinity.Nexus.Miner.screen.miner.MinerMenu;
import com.Infinity.Nexus.Miner.utils.MinerTierStructure;
import com.Infinity.Nexus.Miner.utils.ModUtilsMiner;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.loot.NeoForgeLootContextParams;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MinerBlockEntity extends BlockEntity implements MenuProvider, WorldlyContainer {
    float rotation = 0;
    private IFFakePlayer fakePlayer;
    private final RestrictedItemStackHandler itemHandler;



    // ============ CONSTANTES ============
    private static final int[] OUTPUT_SLOT = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final int[] UPGRADE_SLOTS = {9, 10, 11, 12};
    private static final int COMPONENT_SLOT = 13;
    private static final int LINK_SLOT = 15;
    private static final int FORTUNE_SLOT = 14;
    private static final int FUEL_SLOT = 16;
    private static final int STRUCTURE_SLOT = 17;
    private static final int RECIPE_SLOT = 18;

    private static final int[] AUTO_INPUTS = new int[]{9, 10, 11, 12, 13, 14, 15, 16, 17};
    private static final int[] AUTO_OUTPUTS = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8};

    private static final int ENERGY_CAPACITY = Config.miner_energy_capacity;
    private static final int ENERGY_TRANSFER = Config.miner_energy_transfer;

    // ============ ENERGY STORAGE ============
    private final ModEnergyStorage ENERGY_STORAGE = createEnergyStorage();

    private ModEnergyStorage createEnergyStorage() {
        return new ModEnergyStorage(ENERGY_CAPACITY, ENERGY_TRANSFER) {
            @Override
            public void onEnergyChanged() {
                setChanged();
                // level pode ser null durante o load (setEnergy via loadAdditional):
                // sem o guard o load falha com NPE e o inventário é perdido.
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 4);
                }
            }
        };
    }

    // ============ CONTAINER DATA ============
    protected final ContainerData data;

    private int progress = 0;
    private int maxProgress = 5;
    private int verify = 0;
    private int maxVerify = 15;
    private int structure = 0;

    private int hasRedstoneSignal = 0;
    private int stillCrafting = 0;
    private int hasSlotFree = 0;
    private int hasComponent = 0;
    private int hasEnoughEnergy = 0;
    private int hasRecipe = 0;

    private int linkx = 0;
    private int linky = 0;
    private int linkz = 0;
    private int linkFace = 0;

    private String owner;
    private int delay = (20 * 60);

    // ============ CONSTRUTOR ============
    public MinerBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlockEntities.MINER_BE.get(), pPos, pBlockState);

        this.itemHandler = new RestrictedItemStackHandler(19) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                // level é null durante loadAdditional: sem o guard o load inteiro falha com
                // NPE e o inventário é perdido (ver "Failed to load data for block entity").
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
                    if (slot == LINK_SLOT) {
                        parseLinkPos();
                    }
                }
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                if (stack.isEmpty()) return false;

                return switch (slot) {
                    case 0, 1, 2, 3, 4, 5, 6, 7, 8 -> !ModUtils.isComponent(stack) && !ModUtils.isUpgrade(stack);
                    case 9, 10, 11, 12 -> ModUtils.isUpgrade(stack);
                    case 13 -> ModUtils.isComponent(stack);
                    case 14 -> stack.getItem() == Items.ENCHANTED_BOOK || stack.isEnchanted();
                    case 15 -> stack.is(ModItems.LINKING_TOOL.get().asItem());
                    case 16 -> stack.has(DataComponents.COOKING_FUEL);
                    case 17 -> ConfigUtils.isStructure(stack);
                    default -> false;
                };
            }

            @Override
            public int[] getSlotsForFace(Direction dir) {
                if (dir == null) {
                    return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18};
                }
                // Upgrades/componente/itens de serviço entram por qualquer face,
                // sempre no slot correto (canPlaceItem valida o tipo).
                return switch (dir) {
                    case UP -> AUTO_INPUTS;
                    case DOWN -> MachineFaceConfig.concat(AUTO_OUTPUTS, AUTO_INPUTS);
                    default -> MachineFaceConfig.concat(AUTO_INPUTS, AUTO_OUTPUTS);
                };
            }

            @Override
            public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, Direction dir) {
                if (!MachineFaceConfig.canInsertThroughFace(slot, AUTO_INPUTS)) {
                    return false;
                }
                return super.canPlaceItemThroughFace(slot, stack, dir) && canPlaceItem(slot, stack);
            }

            @Override
            public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, Direction dir) {
                if (!MachineFaceConfig.canExtractThroughFace(slot, AUTO_OUTPUTS, dir)) {
                    return false;
                }
                return super.canTakeItemThroughFace(slot, stack, dir);
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, TransactionContext transaction, boolean simulate, boolean fromAutomation) {
                if (fromAutomation && !MachineFaceConfig.contains(AUTO_OUTPUTS, slot)) {
                    return ItemStack.EMPTY;
                }
                if (MachineFaceConfig.contains(AUTO_OUTPUTS, slot)) {
                    return super.extractItem(slot, amount, transaction, simulate, false);
                }
                return super.extractItem(slot, amount, transaction, simulate, fromAutomation);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, TransactionContext transaction, boolean simulate, boolean fromAutomation) {
                if (fromAutomation && !MachineFaceConfig.canInsertThroughFace(slot, AUTO_INPUTS)) {
                    return stack;
                }
                if (fromAutomation && !canPlaceItem(slot, stack)) {
                    return stack;
                }
                return super.insertItem(slot, stack, transaction, simulate, fromAutomation);
            }
        };

        // Upgrades/componente/itens de serviço entram por qualquer face (sempre no slot
        // correto); outputs saem por baixo e pelos lados, nunca por cima.
        MachineFaceConfig.configure(itemHandler, AUTO_INPUTS, AUTO_OUTPUTS);

        // Configura callback para mudanças
        this.itemHandler.setOnChangeCallback(() -> {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        });
        this.data = new ContainerData() {
            @Override
            public int get(int pIndex) {
                return switch (pIndex) {
                    case 0 -> MinerBlockEntity.this.progress;
                    case 1 -> MinerBlockEntity.this.maxProgress;
                    case 2 -> MinerBlockEntity.this.verify;
                    case 3 -> MinerBlockEntity.this.maxVerify;
                    case 4 -> MinerBlockEntity.this.structure;
                    case 5 -> MinerBlockEntity.this.hasRedstoneSignal;
                    case 6 -> MinerBlockEntity.this.stillCrafting;
                    case 7 -> MinerBlockEntity.this.hasSlotFree;
                    case 8 -> MinerBlockEntity.this.hasComponent;
                    case 9 -> MinerBlockEntity.this.hasEnoughEnergy;
                    case 10 -> MinerBlockEntity.this.hasRecipe;
                    case 11 -> MinerBlockEntity.this.linkx;
                    case 12 -> MinerBlockEntity.this.linky;
                    case 13 -> MinerBlockEntity.this.linkz;
                    case 14 -> MinerBlockEntity.this.linkFace;
                    case 15 -> MinerBlockEntity.this.owner == null ? 0 : 1;
                    default -> 0;
                };
            }

            @Override
            public void set(int pIndex, int pValue) {
                switch (pIndex) {
                    case 0 -> MinerBlockEntity.this.progress = pValue;
                    case 1 -> MinerBlockEntity.this.maxProgress = pValue;
                    case 2 -> MinerBlockEntity.this.verify = pValue;
                    case 3 -> MinerBlockEntity.this.maxVerify = pValue;
                    case 4 -> MinerBlockEntity.this.structure = pValue;
                    case 5 -> MinerBlockEntity.this.hasRedstoneSignal = pValue;
                    case 6 -> MinerBlockEntity.this.stillCrafting = pValue;
                    case 7 -> MinerBlockEntity.this.hasSlotFree = pValue;
                    case 8 -> MinerBlockEntity.this.hasComponent = pValue;
                    case 9 -> MinerBlockEntity.this.hasEnoughEnergy = pValue;
                    case 10 -> MinerBlockEntity.this.hasRecipe = pValue;
                    case 11 -> MinerBlockEntity.this.linkx = pValue;
                    case 12 -> MinerBlockEntity.this.linky = pValue;
                    case 13 -> MinerBlockEntity.this.linkz = pValue;
                    case 14 -> MinerBlockEntity.this.linkFace = pValue;
                }
            }

            @Override
            public int getCount() {
                return 16;
            }
        };
    }
// ============ IMPLEMENTAÇÃO WORLDLYCONTAINER ============

    @Override
    public int @NotNull [] getSlotsForFace(Direction direction) {
        if (direction == null) {
            return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18};
        }
        return switch (direction) {
            case UP -> AUTO_INPUTS;
            case DOWN -> MachineFaceConfig.concat(AUTO_OUTPUTS, AUTO_INPUTS);
            default -> MachineFaceConfig.concat(AUTO_INPUTS, AUTO_OUTPUTS);
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        if (!MachineFaceConfig.canInsertThroughFace(slot, AUTO_INPUTS)) {
            return false;
        }
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return MachineFaceConfig.canExtractThroughFace(slot, AUTO_OUTPUTS, direction);
    }

    // ============ MÉTODOS CONTAINER ============

    @Override
    public int getContainerSize() {
        return itemHandler.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return itemHandler.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return itemHandler.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return itemHandler.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return itemHandler.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        itemHandler.setItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return itemHandler.canPlaceItem(slot, stack);
    }

    @Override
    public void clearContent() {
        itemHandler.clearContent();
    }


    // ============ MÉTODO PARA OBTER O HANDLER ============

    public WorldlyContainer getItemHandler(@Nullable Direction direction) {
        return itemHandler;
    }

    public RestrictedItemStackHandler getInternalItemHandler() {
        return itemHandler;
    }

    public EnergyHandler getEnergyStorage(@Nullable Direction direction) {
        if (direction == null) {
            return ENERGY_STORAGE;
        }
        return MachineFaceConfig.insertOnly(ENERGY_STORAGE);
    }

    public static int getComponentSlot() {
        return COMPONENT_SLOT;
    }

    public static int getStructureSlot() {
        return STRUCTURE_SLOT;
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getContainerSize());
        for (int i = 0; i < itemHandler.getContainerSize() - 1; i++) {
            // .copy(): nunca guardar a referência viva do handler (extract esvazia
            // o stack interno e count 0 quebra o codec ao salvar o item dropado).
            inventory.setItem(i, itemHandler.getItem(i).copy());
        }
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.infinity_nexus_miner.miner").append(" LV " + getMachineLevel());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int pContainerId, Inventory pPlayerInventory, Player pPlayer) {
        return new MinerMenu(pContainerId, pPlayerInventory, this, this.data, this.itemHandler);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
    }

    public EnergyHandler getEnergyStorage() {
        return this.ENERGY_STORAGE;
    }

    public String getHasLink() {
        if (data.get(11) != 0 || data.get(12) != 0 || data.get(13) != 0) {
            return Component.translatable("gui.infinity_nexus_miner.link_on").getString()
                    + " X: " + this.data.get(11)
                    + ", Y: " + this.data.get(12)
                    + ", Z: " + this.data.get(13);
        } else {
            return Component.translatable("gui.infinity_nexus_miner.link_off").getString();
        }
    }

    public ItemStack getLikedBlock() {
        return new ItemStack(level.getBlockState(new BlockPos(this.data.get(11), this.data.get(12), this.data.get(13))).getBlock().asItem());
    }

    // ============ NBT ============

    @Override
    protected void saveAdditional(ValueOutput output) {
        NonNullList<ItemStack> itemsList = NonNullList.withSize(itemHandler.getContainerSize(), ItemStack.EMPTY);
        ItemStack[] stacks = itemHandler.getStacks();
        for (int i = 0; i < stacks.length; i++) {
            itemsList.set(i, stacks[i]);
        }
        ContainerHelper.saveAllItems(output, itemsList);

        output.store("miner.progress", Codec.INT, this.progress);
        output.store("miner.energy", Codec.INT, this.ENERGY_STORAGE.getAmountAsInt());
        output.store("miner.hasStructure", Codec.INT, this.data.get(4));
        output.store("miner.hasRedstoneSignal", Codec.INT, this.data.get(5));
        output.store("miner.stillCrafting", Codec.INT, this.data.get(6));
        output.store("miner.hasSlotFree", Codec.INT, this.data.get(7));
        output.store("miner.hasComponent", Codec.INT, this.data.get(8));
        output.store("miner.hasEnoughEnergy", Codec.INT, this.data.get(9));
        output.store("miner.hasRecipe", Codec.INT, this.data.get(10));
        output.store("miner.linkx", Codec.INT, this.data.get(11));
        output.store("miner.linky", Codec.INT, this.data.get(12));
        output.store("miner.linkz", Codec.INT, this.data.get(13));
        output.store("miner.linkFace", Codec.INT, this.data.get(14));
        if (this.owner != null && !this.owner.isEmpty()) {
            output.store("owner", Codec.STRING, this.owner);
        }
        super.saveAdditional(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        NonNullList<ItemStack> itemsList = NonNullList.withSize(itemHandler.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, itemsList);
        ItemStack[] stacks = itemHandler.getStacks();
        for (int i = 0; i < itemsList.size() && i < stacks.length; i++) {
            stacks[i] = itemsList.get(i);
        }

        input.read("miner.progress", Codec.INT).ifPresent((value) -> this.progress = value);
        input.read("miner.energy", Codec.INT).ifPresent(this.ENERGY_STORAGE::setEnergy);
        input.read("miner.hasStructure", Codec.INT).ifPresent((value) -> this.data.set(4, value));
        input.read("miner.hasRedstoneSignal", Codec.INT).ifPresent((value) -> this.data.set(5, value));
        input.read("miner.stillCrafting", Codec.INT).ifPresent((value) -> this.data.set(6, value));
        input.read("miner.hasSlotFree", Codec.INT).ifPresent((value) -> this.data.set(7, value));
        input.read("miner.hasComponent", Codec.INT).ifPresent((value) -> this.data.set(8, value));
        input.read("miner.hasEnoughEnergy", Codec.INT).ifPresent((value) -> this.data.set(9, value));
        input.read("miner.hasRecipe", Codec.INT).ifPresent((value) -> this.data.set(10, value));
        input.read("miner.linkx", Codec.INT).ifPresent((value) -> this.data.set(11, value));
        input.read("miner.linky", Codec.INT).ifPresent((value) -> this.data.set(12, value));
        input.read("miner.linkz", Codec.INT).ifPresent((value) -> this.data.set(13, value));
        input.read("miner.linkFace", Codec.INT).ifPresent((value) -> this.data.set(14, value));
        input.read("owner", Codec.STRING).ifPresent((value) -> this.owner = value);
    }

    // ============ TICK ============
    public <T extends BlockEntity> void tick(Level pLevel, BlockPos pPos, BlockState pState) {
        if (pLevel.isClientSide()) {
            return;
        }

        int machineLevel = getMachineLevel() - 1 <= 0 ? 0 : getMachineLevel() - 1;

        if (this.structure == 0) {
            if (pState.getValue(Miner.LIT) != machineLevel) {
                pLevel.setBlock(pPos, pState.setValue(Miner.LIT, machineLevel), 3);
            }
        }

        if (isRedstonePowered(pPos)) {
            this.data.set(5, 1);
            if (pState.getValue(Miner.LIT) != machineLevel) {
                pLevel.setBlock(pPos, pState.setValue(Miner.LIT, machineLevel), 3);
            }
            return;
        }
        this.data.set(5, 0);
        if (itemHandler.getItem(LINK_SLOT).is(ModItems.LINKING_TOOL.get())) {
            parseLinkPos();
        }

        if (!hasProgressFinished()) {
            this.data.set(6, 0);
            increaseCraftingProgress();
            return;
        }
        this.data.set(6, 1);

        if (!itemHandler.getItem(OUTPUT_SLOT[7]).isEmpty()) {
            insertItemOnInventory(ItemStack.EMPTY);
        }
        if (!hasEmptySlot()) {
            this.data.set(7, 0);
            if (pState.getValue(Miner.LIT) != machineLevel) {
                pLevel.setBlock(pPos, pState.setValue(Miner.LIT, machineLevel), 3);
            }
            if (hasProgressFinished()) {
                insertItemOnInventory(ItemStack.EMPTY);
            }
            notifyOwner(pPos);
            return;
        }
        this.data.set(7, 1);

        resetProgress();
        if (!hasComponent()) {
            this.data.set(8, 0);
            if (pState.getValue(Miner.LIT) != machineLevel) {
                pLevel.setBlock(pPos, pState.setValue(Miner.LIT, machineLevel), 3);
            }
            return;
        }
        this.data.set(8, 1);

        setMaxProgress(machineLevel);
        if (!hasEnoughEnergy(machineLevel)) {
            verifySolidFuel();
            this.data.set(9, 0);
            if (pState.getValue(Miner.LIT) != machineLevel) {
                pLevel.setBlock(pPos, pState.setValue(Miner.LIT, machineLevel), 3);
            }
            return;
        }
        this.data.set(9, 1);

        if (hasRecipe(pPos, machineLevel)) {
            renderParticles(pPos);
            this.data.set(10, 1);
            if (pState.getValue(Miner.LIT) != machineLevel + 9) {
                pLevel.setBlock(pPos, pState.setValue(Miner.LIT, machineLevel + 9), 3);
            }
            craftItem(pPos, machineLevel);
            extractEnergy(machineLevel);
            verifySolidFuel();
            ModUtils.ejectItemsWhePusher(pPos, UPGRADE_SLOTS, OUTPUT_SLOT, itemHandler, pLevel);
            setChanged(pLevel, pPos, pState);
        }
        this.data.set(10, 0);
    }

    // ============ MÉTODOS PRIVADOS ============

    private void renderParticles(BlockPos pPos) {
        double x = pPos.getX() + 0.5;
        double y = pPos.getY() + 1;
        double z = pPos.getZ() + 0.5;
        var level = (ServerLevel) this.getLevel();
        level.sendParticles(ParticleTypes.PORTAL, x, y, z, 12, 0, 0, 0, 0.1);
    }

    private void notifyOwner(BlockPos pPos) {
        if (this.delay <= 0) {
            Player player = this.level.getPlayerByUUID(UUID.fromString(this.owner));
            if (player != null) {
                int x = pPos.getX();
                int y = pPos.getY();
                int z = pPos.getZ();
                ResourceKey<Level> blockDimension = this.level.dimension();
                String dimensionName = blockDimension.identifier().toString();
                MutableComponent message = Component.translatable("chat.infinity_nexus_miner.miner_is_full").append(" [TP]").withStyle((style) -> {
                    String var10003 = player.getName().getString();
                    return style.withClickEvent(new ClickEvent.RunCommand("/InfinityNexusMiner minertp " + var10003 + " '" + dimensionName + "' " + ((double)x + (double)0.5F) + " " + (y + 1) + " " + ((double)z + (double)0.5F) + " dezanove"));
                });
                player.sendSystemMessage(message);
                this.delay = 12000;
            }
        } else {
            --this.delay;
        }

    }

    private boolean hasEmptySlot() {
        boolean hasFreeSpace = false;
        for (int slot : OUTPUT_SLOT) {
            if (itemHandler.getItem(slot).isEmpty()) {
                hasFreeSpace = true;
                break;
            }
        }
        return hasFreeSpace;
    }

    private boolean hasComponent() {
        return ModUtils.isComponent(itemHandler.getItem(COMPONENT_SLOT));
    }

    private void extractEnergy(int machineLevel) {
        int energy = ((machineLevel + 1) * Config.energy_per_operation_base);
        int speed = Math.max(ModUtils.getSpeed(itemHandler, UPGRADE_SLOTS), 2) + machineLevel;
        int strength = (ModUtils.getStrength(itemHandler, UPGRADE_SLOTS) * 10);

        int extractEnergy = (energy * speed) + strength;
        try (Transaction tx = Transaction.openRoot()) {
            ENERGY_STORAGE.extract(Math.max(extractEnergy, 1), tx);
            tx.commit();
        }
    }

    private boolean hasEnoughEnergy(int machineLevel) {
        int energy = ((machineLevel + 1) * Config.energy_per_operation_base);
        int speed = Math.max(ModUtils.getSpeed(itemHandler, UPGRADE_SLOTS), 2) + machineLevel;
        int strength = (ModUtils.getStrength(itemHandler, UPGRADE_SLOTS) * 10);

        int extractEnergy = (energy * speed) + strength;
        return ENERGY_STORAGE.getAmountAsInt() >= extractEnergy;
    }

    private void resetProgress() {
        progress = 0;
    }

    private boolean isOre(ItemStack stack) {
        List<TagKey<Item>> tags = stack.tags().toList();
        return tags.toString().contains("c:ores");
    }

    private ItemStack getPickaxe() {
        ItemStack pickaxeInSlot = itemHandler.getItem(FORTUNE_SLOT);
        ItemStack pickaxe = new ItemStack(
                pickaxeInSlot.has(DataComponents.TOOL) ?
                        pickaxeInSlot.getItem() :
                        Items.NETHERITE_PICKAXE
        );

        ItemEnchantments enchantments = pickaxeInSlot.get(DataComponents.STORED_ENCHANTMENTS);
        if (enchantments == null) {
            enchantments = pickaxeInSlot.get(DataComponents.ENCHANTMENTS);
        }

        if (enchantments != null) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                Holder<Enchantment> enchantment = entry.getKey();
                int level = entry.getIntValue();

                level = Math.max(1, Math.min(level, Config.max_fortune_level));

                if (enchantment.is(Enchantments.SILK_TOUCH) && !Config.miner_can_be_use_silk_touch) {
                    continue;
                }
                if (enchantment.is(Enchantments.FORTUNE)) {
                    level = Math.min(level, Config.max_fortune_level);
                }
                if (pickaxe.supportsEnchantment(enchantment)) {
                    pickaxe.enchant(enchantment, level);
                }
            }
        }

        return pickaxe;
    }

    private void craftItem(BlockPos pos, int machineLevel) {
        ItemStack component = this.itemHandler.getItem(COMPONENT_SLOT);
        ItemStack output = getOutputItem(pos, machineLevel);
        Random random = new Random();
        int random1 = random.nextInt(100 * Math.max(machineLevel, 1));

        if (Config.miner_mining_cost_component_durability) {
            ModUtils.useComponent(component, level, this.getBlockPos());
        }

        if (random1 <= machineLevel + 1) {
            for (int i = 1; i <= random1; i++) {
                insertItemOnInventory(new ItemStack(ModUtilsMiner.getCrystalType(Math.min(i, 8)).getItem()));
            }
        }

        insertItemOnInventory(output);
        if (ModUtils.getMuffler(itemHandler, UPGRADE_SLOTS) <= 0) {
            level.playSound(null, this.getBlockPos(), SoundEvents.BEE_HURT, SoundSource.BLOCKS, 0.1f, 1.0f);
        }
    }

    private boolean hasRecipe(BlockPos pos, int machineLevel) {
        if (this.verify >= maxVerify) {
            this.structure = MinerTierStructure.hasStructure(machineLevel + 1, pos, level, itemHandler, false) ? 1 : 0;
            this.data.set(4, structure);
            this.verify = 0;
        }
        this.verify++;
        return this.structure > 0;
    }

    private Optional<RecipeHolder<MinerRecipe>> getCurrentRecipe() {
        return ((ServerLevel) this.level).recipeAccess().getRecipeFor(ModRecipes.MINER_RECIPE_TYPE.get(), new MinerRecipeInput(itemHandler.getItem(RECIPE_SLOT)), level);
    }

    private ItemStack getOutputItem(BlockPos pos, int machineLevel) {
        Optional<RecipeHolder<MinerRecipe>> recipe = getCurrentRecipe();
        List<ItemStack> drops = new ArrayList<>();

        int levelMatch = (machineLevel == 8 ? 7 : machineLevel);
        int radio = ((int) Math.floor((double) levelMatch / 2) + 1);

        int startX = pos.getX() - radio;
        int startY = pos.getY() - ((int) Math.floor((double) levelMatch + 4) / 2) * 2;
        int startZ = pos.getZ() - radio;

        int endX = pos.getX() + radio;
        int endY = pos.getY() - 2;
        int endZ = pos.getZ() + radio;

        int randomX = startX + new Random().nextInt(endX - (startX - 1));
        int randomY = startY + new Random().nextInt(endY - (startY - 1));
        int randomZ = startZ + new Random().nextInt(endZ - (startZ - 1));

        BlockPos novoBlockPos = new BlockPos(randomX, randomY, randomZ);

        for (int x = startX; x <= endX; x++) {
            for (int y = startY; y <= endY; y++) {
                for (int z = startZ; z <= endZ; z++) {
                    BlockPos blockPos = new BlockPos(x, y, z);
                    if (blockPos.equals(novoBlockPos)) {
                        BlockState blockState = level.getBlockState(blockPos);
                        ItemStack blockStack = new ItemStack(blockState.getBlock().asItem());
                        ItemStackHandlerUtils.setStackInSlot(RECIPE_SLOT, blockStack, itemHandler);
                        recipe = getCurrentRecipe();
                        if (!recipe.isEmpty()) {
                            if (!recipe.get().value().tier().test(itemHandler.getItem(COMPONENT_SLOT))) {
                                return ItemStack.EMPTY;
                            }
                            if (blockState.isAir() || isOre(blockStack)) {
                                ItemStack drop = ModUtilsMiner.getDrop(blockStack, level, blockPos, getPickaxe());
                                drops.add(Objects.requireNonNullElse(drop, ItemStack.EMPTY));
                            }
                        }
                    }
                }
            }
        }

        try {
            if (drops.isEmpty()) {
                ItemStack recipeItem = recipe.get().value().getResultItem().copy();
                drops.add(recipeItem);
            }

            if (!recipe.get().value().getFortune()) {
                ItemStack recipeItem = recipe.get().value().getResultItem().copy();
                drops.clear();
                drops.add(recipeItem);
            }
            if (!drops.get(0).is(recipe.get().value().getResultItem().getItem())) {
                drops.set(0, recipe.get().value().getResultItem());
            }

        } catch (Exception e) {
            drops.add(ItemStack.EMPTY);
        }
        return drops.isEmpty() ? ItemStack.EMPTY : drops.get(new Random().nextInt(drops.size()));
    }

    @Nullable
    private BlockPos parseLinkPos() {
        this.data.set(11, 0);
        this.data.set(12, 0);
        this.data.set(13, 0);
        this.data.set(14, 0);
        ItemStack linkingTool = itemHandler.getItem(LINK_SLOT);
        if (!linkingTool.is(ModItems.LINKING_TOOL.get())) return null;

        // Fonte primária: coordenada gravada pelo Linking Tool do Core / comando Build
        BlockPos coords = linkingTool.getOrDefault(CoreDataComponents.LINKINGTOOL_COORDS, null);
        if (coords == null) {
            // Fallback para ferramentas sem o componente: lê o nome exibido
            String name = linkingTool.getDisplayName().getString();
            if (linkingTool.getHoverName().getString().equals(linkingTool.getItem().getDefaultInstance().getHoverName().getString())) return null;
            String clean = name.startsWith("w=") ? name.replaceFirst("^w=[^,]*[,]", "") : name;
            if ((clean.startsWith("[") || clean.startsWith("{")) && clean.length() > 1) {
                clean = clean.substring(1, clean.length() - 1);
            }
            int xl = 0, yl = 0, zl = 0;
            boolean hasX = false, hasY = false, hasZ = false;
            for (String part : clean.split(",")) {
                String[] keyValue = part.split("=");
                if (keyValue.length != 2) continue;
                int value;
                try {
                    value = Integer.parseInt(keyValue[1].trim());
                } catch (NumberFormatException ignored) {
                    continue;
                }
                switch (keyValue[0].trim()) {
                    case "x" -> { xl = value; hasX = true; }
                    case "y" -> { yl = value; hasY = true; }
                    case "z" -> { zl = value; hasZ = true; }
                    default -> {}
                }
            }
            if (!hasX || !hasY || !hasZ) return null;
            coords = new BlockPos(xl, yl, zl);
        }
        this.data.set(11, coords.getX());
        this.data.set(12, coords.getY());
        this.data.set(13, coords.getZ());
        return coords;
    }
    private void insertItemOnInventory(ItemStack itemStack) {
        try {
            // Primeiro garante que o item recém-craftado entre no output (inclusive o 9º slot)
            insertItemOnSelfInventory(itemStack);
            if (itemHandler.getItem(LINK_SLOT).is(ModItems.LINKING_TOOL.get())) {
                ItemStack linkingTool = itemHandler.getItem(LINK_SLOT).copy();
                BlockPos linkPos = parseLinkPos();
                    if (linkPos != null) {
                        BlockEntity blockEntity = this.level.getBlockEntity(linkPos);
                        if (blockEntity == null) return;
                        if (blockEntity.getBlockPos().equals(this.getBlockPos())) {
                            level.addFreshEntity(new ItemEntity(level, linkPos.getX(), linkPos.getY() + 1, linkPos.getZ(), itemHandler.getItem(LINK_SLOT).copy()));
                            ItemStackHandlerUtils.extractItem(LINK_SLOT, 1, false, itemHandler);
                            return;
                        }
                        // Quando entra item no 8º slot (index 7), envia todos os 9 slots de output
                        if (!itemHandler.getItem(OUTPUT_SLOT[7]).isEmpty() && canLink(blockEntity)) {
                            var object = level.getCapability(Capabilities.Item.BLOCK, blockEntity.getBlockPos(), null);
                            if (object != null) {
                                for (int outputSlot : OUTPUT_SLOT) {
                                    ItemStack remaining = itemHandler.getItem(outputSlot).copy();
                                    for (int slot = 0; slot < object.size() && !remaining.isEmpty(); slot++) {
                                        if (object.isValid(slot, ItemResource.of(remaining)) && ModUtils.canPlaceItemInContainer(remaining, slot, object)) {
                                            long inserted = 0;
                                            try (Transaction tx = Transaction.openRoot()) {
                                                inserted = object.insert(slot, ItemResource.of(remaining), remaining.getCount(), tx);
                                                tx.commit();
                                            }
                                            if (inserted > 0) {
                                                ItemStackHandlerUtils.extractItem(outputSlot, (int) inserted, false, itemHandler);
                                                remaining.shrink((int) inserted);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
        } catch (Exception e) {
            System.out.println("§f[INM§f]§c: Failed to insert item in: " + this.getBlockPos());
            e.printStackTrace();
        }
    }
    private boolean canLink(BlockEntity blockEntity) {
        return (int) Math.sqrt(this.getBlockPos().distSqr(blockEntity.getBlockPos())) < 100;
    }

    private void insertItemOnSelfInventory(ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        ItemStack remaining = itemStack.copy();
        // 1. Completa stacks existentes do mesmo item (top-up até o máximo),
        //    para o drop com fortune se unir ao stack final em vez de espalhar.
        for (int slot : OUTPUT_SLOT) {
            if (remaining.isEmpty()) break;
            if (slot == OUTPUT_SLOT[7]) continue;
            ItemStack current = itemHandler.getItem(slot);
            if (!current.isEmpty() && ItemStack.isSameItemSameComponents(current, remaining)) {
                int move = Math.min(current.getMaxStackSize() - current.getCount(), remaining.getCount());
                if (move > 0) {
                    current.grow(move);
                    remaining.shrink(move);
                }
            }
        }
        // 2. O restante vai só para slots de OUTPUT vazios (nunca vaza para
        //    upgrade/componente/combustível como o insert genérico faria).
        for (int slot : OUTPUT_SLOT) {
            if (remaining.isEmpty()) break;
            if (itemHandler.getItem(slot).isEmpty() && itemHandler.canPlaceItem(slot, remaining)) {
                int move = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                itemHandler.setItem(slot, remaining.copyWithCount(move));
                remaining.shrink(move);
            }
        }
        if (remaining.getCount() != itemStack.getCount()) {
            setChanged();
        }
    }

    private int getMachineLevel() {
        return ModUtils.getComponentLevel(this.itemHandler.getItem(COMPONENT_SLOT));
    }

    private boolean isRedstonePowered(BlockPos pPos) {
        return this.level.hasNeighborSignal(pPos);
    }

    private boolean hasProgressFinished() {
        return progress >= maxProgress;
    }

    private void increaseCraftingProgress() {
        progress++;
    }

    private void setMaxProgress(int machineLevel) {
        int duration = structure == 0 ? 240 : 120;
        int speed = ModUtils.getSpeed(itemHandler, UPGRADE_SLOTS);
        duration = duration / Math.max(((machineLevel + 1) + speed), 1);
        if (itemHandler.getItem(COMPONENT_SLOT).getItem() == ModItems.ANCESTRAL_COMPONENT.get() && speed == 16) {
            maxProgress = 1;
        } else {
            maxProgress = Math.max(duration, 1);
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public void onDataPacket(Connection net, ValueInput valueInput) {
        super.onDataPacket(net, valueInput);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithFullMetadata(registries);
    }

    public void makeStructure() {
        if (level.isClientSide()) {
            return;
        }
        MinerTierStructure.hasStructure(getMachineLevel(), this.getBlockPos(), this.getLevel(), this.itemHandler, true);
    }

    public void resetVerify() {
        this.data.set(2, this.data.get(3));
        verify = maxVerify;
        progress = maxProgress;
    }

    private int getFuelBurnTime(ItemStack stack) {
        CookingFuel fuel = stack.get(DataComponents.COOKING_FUEL);
        if (fuel == null) {
            return 0;
        }
        ResolvableInt burnTime = fuel.burnTime();
        if (burnTime instanceof ResolvableInt.Constant constant) {
            return constant.value();
        }
        if (level instanceof ServerLevel serverLevel) {
            LootContext context = new LootContext.Builder(
                    new LootParams.Builder(serverLevel)
                            .withParameter(LootContextParams.BLOCK_STATE, getBlockState())
                            .withParameter(LootContextParams.BLOCK_ENTITY, this)
                            .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()))
                            .withParameter(LootContextParams.CONTAINER, this)
                            .withOptionalParameter(NeoForgeLootContextParams.QUERIED_STACK, stack.isEmpty() ? null : stack)
                            .create(LootContextParamSets.CONTAINER_PROCESS)
            ).create(Optional.empty());
            return burnTime.get(context, 0);
        }
        return 0;
    }

    private void verifySolidFuel() {
        ItemStack slotItem = itemHandler.getItem(FUEL_SLOT);
        int burnTime = getFuelBurnTime(slotItem) * Config.miner_fuel_multiplier;

        if (burnTime > 1) {
            while (itemHandler.getItem(FUEL_SLOT).getCount() > 0 &&
                    ENERGY_STORAGE.getAmountAsInt() + burnTime < ENERGY_STORAGE.getCapacityAsInt()) {
                try (Transaction tx = Transaction.openRoot()) {
                    ENERGY_STORAGE.insert(burnTime, tx);
                    tx.commit();
                    try (Transaction tx2 = Transaction.openRoot()) {
                        ItemStackHandlerUtils.extractItem(FUEL_SLOT, 1, false, itemHandler);
                        tx2.commit();
                    }
                }
            }
        }
    }

    public void setMachineLevel(ItemStack itemStack, Player player) {
        SetMachineLevel.setMachineLevel(itemStack, player, this, COMPONENT_SLOT, this.itemHandler);
        makeStructure();
        resetVerify();
    }

    public void setUpgradeLevel(ItemStack itemStack, Player player) {
        SetUpgradeLevel.setUpgradeLevel(itemStack, player, this, UPGRADE_SLOTS, this.itemHandler);
        setChanged();
    }

    public void setOwner(Player player) {
        owner = player.getStringUUID();
        setChanged();
    }

    private IFFakePlayer getFakePlayer() {
        if (fakePlayer == null && level instanceof ServerLevel serverLevel) {
            fakePlayer = new IFFakePlayer(serverLevel);
        }
        return fakePlayer;
    }

    public ItemStack getRenderStack() {
        return itemHandler.getItem(RECIPE_SLOT);
    }

    public float getRotation() {
        return rotation = rotation < 360F ? (float) (rotation + 0.1) : 0.0F;
    }

    // ============ JADE ============
    public String getOwner() {
        if (owner == null) {
            return "§4❎";
        }
        Player player = level.getPlayerByUUID(UUID.fromString(owner));
        Component displayName = player == null ? Component.empty() : player.getDisplayName();
        return "§e" + displayName.getString();
    }

    public String getTier() {
        return "§3" + getMachineLevel();
    }

    public String getLinkedPos() {
        return getHasLink();
    }
}
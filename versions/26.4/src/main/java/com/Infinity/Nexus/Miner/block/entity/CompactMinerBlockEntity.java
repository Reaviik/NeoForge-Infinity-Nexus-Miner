package com.Infinity.Nexus.Miner.block.entity;

import com.Infinity.Nexus.Core.block.entity.common.SetMachineLevel;
import com.Infinity.Nexus.Core.block.entity.common.SetUpgradeLevel;
import com.Infinity.Nexus.Core.fakePlayer.IFFakePlayer;
import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import com.Infinity.Nexus.Core.items.ModItems;
import com.Infinity.Nexus.Core.utils.EnergyUtils;
import com.Infinity.Nexus.Core.utils.ModEnergyStorage;
import com.Infinity.Nexus.Core.utils.ModUtils;
import com.Infinity.Nexus.Miner.block.custom.CompactMiner;
import com.Infinity.Nexus.Miner.components.MinerDataComponents;
import com.Infinity.Nexus.Miner.components.OresCodec;
import com.Infinity.Nexus.Miner.config.Config;
import com.Infinity.Nexus.Miner.item.ModItemsMiner;
import com.Infinity.Nexus.Miner.screen.compact.CompactMinerMenu;
import com.Infinity.Nexus.Miner.utils.ModUtilsMiner;
import com.mojang.serialization.Codec;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class CompactMinerBlockEntity extends BlockEntity implements MenuProvider, WorldlyContainer {

    // ============ SLOTS ============
    private static final int[] OUTPUT_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final int[] UPGRADE_SLOTS = {9, 10, 11, 12};
    private static final int COMPONENT_SLOT = 13;
    private static final int DATA_CORE_SLOT = 14;
    private static final int FORTUNE_SLOT = 15;

    private static final int[] AUTO_INPUTS = new int[]{9, 10, 11, 12, 13, 14, 15};
    private static final int[] AUTO_OUTPUTS = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8};

    // ============ FAKE PLAYER ============
    private IFFakePlayer fakePlayer;

    float rotation = 0;

    // ============ ENERGIA ============
    private final ModEnergyStorage ENERGY_STORAGE = new ModEnergyStorage(
            Config.miner_energy_capacity,
            Config.miner_energy_transfer
    ) {
        @Override
        public void onEnergyChanged() {
            setChanged();
            if (getLevel() != null && !getLevel().isClientSide()) {
                getLevel().sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 4);
            }
        }
    };

    // ============ ITEM HANDLER ============
    private final RestrictedItemStackHandler itemHandler = new RestrictedItemStackHandler(16) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (getLevel() != null && !getLevel().isClientSide()) {
                getLevel().sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (stack.isEmpty()) return false;

            return switch (slot) {
                case 0, 1, 2, 3, 4, 5, 6, 7, 8 ->
                        !ModUtils.isComponent(stack) && !ModUtils.isUpgrade(stack) && stack.getItem() != ModItemsMiner.DATA_CORE.get();
                case 9, 10, 11, 12 -> ModUtils.isUpgrade(stack);
                case 13 -> ModUtils.isComponent(stack);
                case 14 -> stack.getItem() == ModItemsMiner.DATA_CORE.get();
                case 15 -> stack.getItem() == Items.ENCHANTED_BOOK || stack.isEnchanted();
                default -> false;
            };
        }

        @Override
        public int[] getSlotsForFace(Direction dir) {
            if (dir == null) {
                return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};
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

    // ============ CONTAINER DATA ============
    protected final ContainerData data = new ContainerData() {
        private int progress = 0;
        private int maxProgress = 5;
        private int hasRedstoneSignal = 0;
        private int isWorking = 0;
        private int hasOutputSpace = 0;
        private int hasComponent = 0;
        private int hasEnoughEnergy = 0;
        private int hasOres = 0;

        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> maxProgress;
                case 2 -> hasRedstoneSignal;
                case 3 -> isWorking;
                case 4 -> hasOutputSpace;
                case 5 -> hasComponent;
                case 6 -> hasEnoughEnergy;
                case 7 -> hasOres;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> maxProgress = value;
                case 2 -> hasRedstoneSignal = value;
                case 3 -> isWorking = value;
                case 4 -> hasOutputSpace = value;
                case 5 -> hasComponent = value;
                case 6 -> hasEnoughEnergy = value;
                case 7 -> hasOres = value;
            }
        }

        @Override
        public int getCount() {
            return 8;
        }
    };

    // ============ CONSTRUTOR ============
    public CompactMinerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPACT_MINER_BE.get(), pos, state);

        // Upgrades/componente/itens de serviço entram por qualquer face (sempre no slot
        // correto); outputs saem por baixo e pelos lados, nunca por cima.
        MachineFaceConfig.configure(itemHandler, AUTO_INPUTS, AUTO_OUTPUTS);
    }

    // ============ WORLDLY CONTAINER ============
    @Override
    public int @NotNull [] getSlotsForFace(Direction direction) {
        if (direction == null) {
            return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};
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

    // ============ CONTAINER ============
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

    // ============ MENU ============
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.infinity_nexus_miner.compact_miner")
                .append(" LV " + getMachineLevel());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CompactMinerMenu(id, inv, this, this.data, this.itemHandler);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
    }

    // ============ GETTERS ============
    public EnergyHandler getEnergyStorage() {
        return this.ENERGY_STORAGE;
    }

    public EnergyHandler getEnergyStorage(@Nullable Direction direction) {
        if (direction == null) {
            return ENERGY_STORAGE;
        }
        return MachineFaceConfig.insertOnly(ENERGY_STORAGE);
    }

    public RestrictedItemStackHandler getInternalItemHandler() {
        return itemHandler;
    }

    // ============ NBT ============
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);

        // Itens
        NonNullList<ItemStack> items = NonNullList.withSize(itemHandler.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < itemHandler.getContainerSize(); i++) {
            items.set(i, itemHandler.getItem(i));
        }
        ContainerHelper.saveAllItems(output, items);

        // Dados
        output.store("compact_miner.progress", Codec.INT, data.get(0));
        output.store("compact_miner.max_progress", Codec.INT, data.get(1));
        output.store("compact_miner.energy", Codec.INT, ENERGY_STORAGE.getAmountAsInt());
        output.store("compact_miner.has_redstone", Codec.INT, data.get(2));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        // Itens
        NonNullList<ItemStack> items = NonNullList.withSize(itemHandler.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        for (int i = 0; i < items.size(); i++) {
            itemHandler.setItem(i, items.get(i));
        }

        // Dados
        input.read("compact_miner.progress", Codec.INT).ifPresent(v -> data.set(0, v));
        input.read("compact_miner.max_progress", Codec.INT).ifPresent(v -> data.set(1, v));
        input.read("compact_miner.energy", Codec.INT).ifPresent(ENERGY_STORAGE::setEnergy);
        input.read("compact_miner.has_redstone", Codec.INT).ifPresent(v -> data.set(2, v));
    }

    // ============ UPDATE PACKETS ============
    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithFullMetadata(registries);
    }

    public void onDataPacket(Connection net, ValueInput input) {
        super.onDataPacket(net, input);
    }

    // ============ TICK ============
    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) return;

        int machineLevel = getMachineLevel() - 1 <= 0 ? 0 : getMachineLevel() - 1;

        //EnergyUtils.insertEnergy(ENERGY_STORAGE, 10000, false);

        // 1. Verifica Redstone
        if (isRedstonePowered(pos)) {
            data.set(2, 1);
            updateBlockState(state, machineLevel, false);
            return;
        }
        data.set(2, 0);

        // 2. Verifica se tem componente
        if (!hasComponent()) {
            data.set(5, 0);
            updateBlockState(state, machineLevel, false);
            return;
        }
        data.set(5, 1);

        // 3. Verifica espaço no output
        if (!hasOutputSpace()) {
            data.set(4, 0);
            updateBlockState(state, machineLevel, false);
            return;
        }
        data.set(4, 1);

        // 4. Verifica energia
        if (!hasEnoughEnergy(machineLevel)) {
            data.set(6, 0);
            updateBlockState(state, machineLevel, false);
            return;
        }
        data.set(6, 1);

        // 5. Verifica se tem minérios no DataCore
        if (!hasOresInDataCore()) {
            data.set(7, 0);
            updateBlockState(state, machineLevel, false);
            return;
        }
        data.set(7, 1);

        // 6. Processa a mineração
        if (data.get(0) >= data.get(1)) {
            // Minera
            craftItem(pos, machineLevel);

            // Reseta progresso
            data.set(0, 0);
            data.set(1, getMaxProgress(machineLevel));
            data.set(3, 1);

            // Extrai energia
            extractEnergy(machineLevel);

            // Atualiza bloco
            updateBlockState(state, machineLevel + 9, true);
        } else {
            // Incrementa progresso
            data.set(0, data.get(0) + 1);
            data.set(3, 1);
            updateBlockState(state, machineLevel + 9, true);
        }

        setChanged(level, pos, state);
    }

    // ============ MÉTODOS PRIVADOS ============

    private boolean hasComponent() {
        return ModUtils.isComponent(itemHandler.getItem(COMPONENT_SLOT));
    }

    private boolean hasOutputSpace() {
        for (int slot : OUTPUT_SLOTS) {
            if (itemHandler.getItem(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasEnoughEnergy(int machineLevel) {
        int energyCost = getEnergyCost(machineLevel);
        return ENERGY_STORAGE.getAmountAsInt() >= energyCost;
    }

    private int getEnergyCost(int machineLevel) {
        int baseCost = (machineLevel + 1) * Config.energy_per_operation_base;
        int speed = Math.max(ModUtils.getSpeed(itemHandler, UPGRADE_SLOTS), 2) + machineLevel;
        int strength = ModUtils.getStrength(itemHandler, UPGRADE_SLOTS) * 10;
        return (baseCost * speed) + strength;
    }

    private void extractEnergy(int machineLevel) {
        int energyCost = getEnergyCost(machineLevel);
        try (Transaction tx = Transaction.openRoot()) {
            ENERGY_STORAGE.extract(Math.max(energyCost, 1), tx);
            tx.commit();
        }
    }

    private int getMaxProgress(int machineLevel) {
        int duration = 120;
        int speed = ModUtils.getSpeed(itemHandler, UPGRADE_SLOTS);

        if (itemHandler.getItem(COMPONENT_SLOT).getItem() == ModItems.ANCESTRAL_COMPONENT.get() && speed == 16) {
            return 1;
        }

        duration = duration / Math.max(((machineLevel + 1) + speed), 1);
        return Math.max(duration, 1);
    }

    private boolean hasOresInDataCore() {
        ItemStack dataCore = itemHandler.getItem(DATA_CORE_SLOT);
        if (dataCore.getItem() != ModItemsMiner.DATA_CORE.get()) {
            return false;
        }
        OresCodec.OresContainer container = MinerDataComponents.getOres(dataCore);
        // Retorna true se tiver pelo menos um minério COMPLETO
        return !container.getCompleteOres().isEmpty();
    }

    private void craftItem(BlockPos pos, int machineLevel) {
        ItemStack output = getOutputItem(pos, machineLevel);

        // Consome durabilidade do componente
        if (Config.miner_mining_cost_component_durability) {
            ModUtils.useComponent(itemHandler.getItem(COMPONENT_SLOT), level, pos);
        }

        // Chance de cristais
        Random random = new Random();
        int crystalChance = random.nextInt(100 * Math.max(machineLevel, 1));
        if (crystalChance <= machineLevel + 1) {
            for (int i = 1; i <= Math.min(crystalChance, 8); i++) {
                insertItem(new ItemStack(ModUtilsMiner.getCrystalType(i - 1).getItem()));
            }
        }

        // Insere o output
        insertItem(output);

        // Som
        if (ModUtils.getMuffler(itemHandler, UPGRADE_SLOTS) <= 0) {
            level.playSound(null, pos, SoundEvents.BEE_HURT, SoundSource.BLOCKS, 0.1f, 1.0f);
        }
    }

    private ItemStack getOutputItem(BlockPos pos, int machineLevel) {
        ItemStack dataCore = itemHandler.getItem(DATA_CORE_SLOT);

        if (dataCore.getItem() != ModItemsMiner.DATA_CORE.get()) {
            return ItemStack.EMPTY;
        }

        OresCodec.OresContainer container = MinerDataComponents.getOres(dataCore);

        // Seleciona apenas minérios COMPLETOS
        Optional<Identifier> selected = container.selectRandomComplete();

        if (selected.isEmpty()) {
            return ItemStack.EMPTY;
        }

        Optional<Block> blockOptional = BuiltInRegistries.BLOCK.getOptional(selected.get());
        if (blockOptional.isEmpty()) {
            return ItemStack.EMPTY;
        }

        Block block = blockOptional.get();

        // Usa o FakePlayer para quebrar o minério
        ItemStack pickaxe = getPickaxe();
        ItemStack drop = ModUtilsMiner.getDrop(
                new ItemStack(block.asItem()),
                level,
                pos,
                pickaxe
        );

        if (drop == null || drop.isEmpty()) {
            return new ItemStack(block.asItem());
        }

        ItemStack result = drop.copy();

        // Bônus do nível da máquina
        int machineBonus = machineLevel / 3;
        if (machineBonus > 0 && new Random().nextFloat() < 0.3f) {
            result.grow(machineBonus);
        }

        if (result.getCount() > 64) {
            result.setCount(64);
        }

        return result;
    }

    private ItemStack getPickaxe() {
        ItemStack pickaxeInSlot = itemHandler.getItem(FORTUNE_SLOT);
        ItemStack pickaxe = new ItemStack(
                pickaxeInSlot.has(DataComponents.TOOL) ?
                        pickaxeInSlot.getItem() :
                        Items.NETHERITE_PICKAXE
        );

        // Copia encantamentos do item no slot
        var enchantments = pickaxeInSlot.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            for (var entry : enchantments.entrySet()) {
                if (pickaxe.supportsEnchantment(entry.getKey())) {
                    pickaxe.enchant(entry.getKey(), entry.getIntValue());
                }
            }
        }

        // Copia encantamentos de livro
        var storedEnchantments = pickaxeInSlot.get(DataComponents.STORED_ENCHANTMENTS);
        if (storedEnchantments != null) {
            for (var entry : storedEnchantments.entrySet()) {
                if (pickaxe.supportsEnchantment(entry.getKey())) {
                    pickaxe.enchant(entry.getKey(), entry.getIntValue());
                }
            }
        }

        return pickaxe;
    }

    private void insertItem(ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        ItemStack remaining = itemStack.copy();
        // 1. Completa stacks existentes do mesmo item (top-up até o máximo),
        //    para o drop com fortune se unir ao stack final em vez de espalhar.
        for (int slot : OUTPUT_SLOTS) {
            if (remaining.isEmpty()) break;
            ItemStack current = itemHandler.getItem(slot);
            if (!current.isEmpty() && ItemStack.isSameItemSameComponents(current, remaining)) {
                int move = Math.min(current.getMaxStackSize() - current.getCount(), remaining.getCount());
                if (move > 0) {
                    current.grow(move);
                    remaining.shrink(move);
                }
            }
        }
        // 2. O restante vai para slots de output vazios.
        for (int slot : OUTPUT_SLOTS) {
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
        return ModUtils.getComponentLevel(itemHandler.getItem(COMPONENT_SLOT));
    }

    private boolean isRedstonePowered(BlockPos pos) {
        return level.hasNeighborSignal(pos);
    }

    private void updateBlockState(BlockState state, int litValue, boolean isWorking) {
        if (level == null) return;
        if (state.getValue(CompactMiner.LIT) != litValue) {
            level.setBlock(getBlockPos(), state.setValue(CompactMiner.LIT, litValue), 3);
        }
    }

    // ============ MÉTODOS PÚBLICOS ============

    public ItemStack getDataCore() {
        return itemHandler.getItem(DATA_CORE_SLOT);
    }

    public float getRotation() {
        return rotation = rotation < 360F ? (float) (rotation + 0.1) : 0.0F;
    }

    public void setMachineLevel(ItemStack stack, Player player) {
        SetMachineLevel.setMachineLevel(stack, player, this, COMPONENT_SLOT, itemHandler);
        setChanged();
    }

    public void setUpgradeLevel(ItemStack stack, Player player) {
        SetUpgradeLevel.setUpgradeLevel(stack, player, this, UPGRADE_SLOTS, itemHandler);
        setChanged();
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getContainerSize());
        for (int i = 0; i < itemHandler.getContainerSize(); i++) {
            // .copy(): nunca guardar a referência viva do handler (extract esvazia
            // o stack interno e count 0 quebra o codec ao salvar o item dropado).
            inventory.setItem(i, itemHandler.getItem(i).copy());
        }
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }
}
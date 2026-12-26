package com.Infinity.Nexus.Miner.block.entity;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, InfinityNexusMiner.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MinerBlockEntity>> MINER_BE =
            BLOCK_ENTITY.register("miner_block_entity", () ->
                    new BlockEntityType<>(MinerBlockEntity::new, ModBlocksMiner.MINER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompactMinerBlockEntity>> COMPACT_MINER_BE =
            BLOCK_ENTITY.register("compact_miner_block_entity", () ->
                    new BlockEntityType<>(CompactMinerBlockEntity::new, ModBlocksMiner.COMPACT_MINER.get()));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY.register(eventBus);
    }
}

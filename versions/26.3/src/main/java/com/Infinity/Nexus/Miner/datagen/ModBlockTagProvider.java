package com.Infinity.Nexus.Miner.datagen;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.utils.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

import java.util.concurrent.CompletableFuture;

public class ModBlockTagProvider extends BlockTagsProvider {
    public ModBlockTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, InfinityNexusMiner.MOD_ID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {

        this.tag(ModTags.Blocks.MINER_STRUCTURE)
            .add(ModBlocksMiner.WOOD_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.STONE_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.COPPER_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.IRON_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.GOLD_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.QUARTZ_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.DIAMOND_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.EMERALD_STRUCTURE.get().builtInRegistryHolder().key())
            .add(ModBlocksMiner.NETHERITE_STRUCTURE.get().builtInRegistryHolder().key());

        this.tag(BlockTags.MINEABLE_WITH_AXE)
                .add(ModBlocksMiner.WOOD_STRUCTURE.get().builtInRegistryHolder().key());

        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ModBlocksMiner.MINER.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.COMPACT_MINER.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.STONE_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.COPPER_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.IRON_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.GOLD_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.QUARTZ_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.DIAMOND_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.EMERALD_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.NETHERITE_STRUCTURE.get().builtInRegistryHolder().key());

        this.tag(BlockTags.NEEDS_STONE_TOOL)
                .add(ModBlocksMiner.WOOD_STRUCTURE.get().builtInRegistryHolder().key());

        this.tag(BlockTags.NEEDS_IRON_TOOL)
                .add(ModBlocksMiner.MINER.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.STONE_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.COPPER_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.IRON_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.GOLD_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.QUARTZ_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.DIAMOND_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.EMERALD_STRUCTURE.get().builtInRegistryHolder().key())
                .add(ModBlocksMiner.NETHERITE_STRUCTURE.get().builtInRegistryHolder().key());
    }

}
package com.Infinity.Nexus.Miner.datagen;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.datagen.loot.ModBlockLootTableProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

@EventBusSubscriber(modid = InfinityNexusMiner.MOD_ID)
public class DataGenerators {
    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.lootTable(new LootTableProvider.SubProviderEntry(ModBlockLootTableProvider::new, LootContextParamSets.BLOCK));
        event.recipe((recipeContext, advancementContext) -> new ModRecipeProvider(recipeContext, advancementContext));
    }

    @SubscribeEvent
    public static void gatherClientData(GatherDataEvent.Client event) {
        event.createBlockAndItemTags(
                (output, lookupProvider) -> new ModBlockTagProvider(output, lookupProvider),
                (output, lookupProvider, blockTags) -> new ModItemTagProvider(output, lookupProvider, blockTags)
        );

        event.createProvider(ModModelProvider::new);
    }
}

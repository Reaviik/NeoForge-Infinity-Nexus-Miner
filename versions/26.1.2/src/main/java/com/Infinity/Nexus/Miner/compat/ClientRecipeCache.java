package com.Infinity.Nexus.Miner.compat;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

@EventBusSubscriber(modid = InfinityNexusMiner.MOD_ID, value = Dist.CLIENT)
public final class ClientRecipeCache {

    private static RecipeMap recipes = RecipeMap.EMPTY;

    private ClientRecipeCache() {
    }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        recipes = event.getRecipeMap();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        recipes = RecipeMap.EMPTY;
    }

    public static RecipeMap getRecipes() {
        return recipes;
    }
}

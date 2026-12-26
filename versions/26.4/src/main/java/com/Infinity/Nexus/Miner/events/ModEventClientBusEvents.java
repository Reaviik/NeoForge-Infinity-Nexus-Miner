package com.Infinity.Nexus.Miner.events;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.block.entity.ModBlockEntities;
import com.Infinity.Nexus.Miner.block.entity.renderer.CompactMinerBlockEntityRenderer;
import com.Infinity.Nexus.Miner.block.entity.renderer.MinerBlockEntityRenderer;
import com.Infinity.Nexus.Miner.screen.ModMenuTypes;
import com.Infinity.Nexus.Miner.screen.compact.CompactMinerScreen;
import com.Infinity.Nexus.Miner.screen.miner.MinerScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

public class ModEventClientBusEvents {
    public static final DependentDeferredRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS =
            DependentDeferredRegister.createBlockEntityRenderers(InfinityNexusMiner.MOD_ID);
    public static final DependentDeferredRegister.MenuScreen MENU_SCREENS =
            DependentDeferredRegister.createMenuScreens(InfinityNexusMiner.MOD_ID);

    static {
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.MINER_BE, MinerBlockEntityRenderer::new);
        BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.COMPACT_MINER_BE, CompactMinerBlockEntityRenderer::new);

        MENU_SCREENS.registerScreen(ModMenuTypes.MINER_MENU, MinerScreen::new);
        MENU_SCREENS.registerScreen(ModMenuTypes.COMPACT_MINER_MENU, CompactMinerScreen::new);
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITY_RENDERERS.register(modEventBus);
        MENU_SCREENS.register(modEventBus);
    }
}

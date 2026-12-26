package com.Infinity.Nexus.Miner;

import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.block.entity.ModBlockEntities;
import com.Infinity.Nexus.Miner.components.MinerDataComponents;
import com.Infinity.Nexus.Miner.config.Config;
import com.Infinity.Nexus.Miner.item.ModItemsMiner;
import com.Infinity.Nexus.Miner.networking.ModMessages;
import com.Infinity.Nexus.Miner.recipes.ModRecipes;
import com.Infinity.Nexus.Miner.screen.ModMenuTypes;
import com.Infinity.Nexus.Miner.screen.compact.CompactMinerScreen;
import com.Infinity.Nexus.Miner.screen.miner.MinerScreen;
import com.Infinity.Nexus.Miner.tab.ModTab;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.slf4j.Logger;

@Mod(InfinityNexusMiner.MOD_ID)
public class InfinityNexusMiner
{
    public static final String MOD_ID = "infinity_nexus_miner";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final String MESSAGE = "§f[§4I§5n§9fi§3ni§bty§f]: §e";


    public InfinityNexusMiner(IEventBus modEventBus, ModContainer modContainer) {

        ModBlocksMiner.register(modEventBus);
        ModItemsMiner.register(modEventBus);

        ModTab.register(modEventBus);

        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);


        MinerDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);
        modEventBus.register(ModMessages.class);

        modEventBus.addListener(this::setup);
        modEventBus.addListener(this::registerScreens);

        ModRecipes.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
    private void commonSetup(final FMLCommonSetupEvent event) {

    }
    private void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.MINER_MENU.get(), MinerScreen::new);
        event.register(ModMenuTypes.COMPACT_MINER_MENU.get(), CompactMinerScreen::new);
    }

    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {

        }
    }
    private void setup(final FMLCommonSetupEvent event)
    {
        LOGGER.info("   §4_____§5_   __§9__________§3_   ______§b_______  __");
        LOGGER.info("  §4/_  _§5/ | / §9/ ____/  _§3/ | / /  _§b/_  __| \\/ /");
        LOGGER.info("   §4/ /§5/  |/ §9/ /_   / /§3/  |/ // /  §b/ /   \\  / ");
        LOGGER.info(" §4_/ /§5/ /|  §9/ __/ _/ /§3/ /|  // /  §b/ /    / /  ");
        LOGGER.info("§4/___§5/_/ |_§9/_/   /___§3/_/ |_/___/ §b/_/    /_/   ");
        LOGGER.info("§b     Infinity Nexus Miner");

    }
}

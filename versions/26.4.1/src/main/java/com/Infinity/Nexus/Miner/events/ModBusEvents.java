package com.Infinity.Nexus.Miner.events;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.block.entity.ModBlockEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;


@EventBusSubscriber(modid = InfinityNexusMiner.MOD_ID)
public class ModBusEvents {

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {

        //Miner

        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                ModBlockEntities.MINER_BE.get(),
                (be, context) -> be.getEnergyStorage(context)
        );

        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.MINER_BE.get(),
                (be, context) -> {
                    if (context == null) {
                        return VanillaContainerWrapper.of(be.getInternalItemHandler());
                    } else {
                        return new WorldlyContainerWrapper(be.getInternalItemHandler(), context);
                    }
                }
        );

        //Compact Miner

        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                ModBlockEntities.COMPACT_MINER_BE.get(),
                (be, context) -> be.getEnergyStorage(context)
        );

        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.COMPACT_MINER_BE.get(),
                (be, context) -> {
                    if (context == null) {
                        return VanillaContainerWrapper.of(be.getInternalItemHandler());
                    } else {
                        return new WorldlyContainerWrapper(be.getInternalItemHandler(), context);
                    }
                }
        );
    }
}

package com.Infinity.Nexus.Miner.events;

import com.Infinity.Nexus.Core.items.ModItems;
import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.Infinity.Nexus.Miner.command.MinerTP;
import com.Infinity.Nexus.Miner.command.Reload;
import com.Infinity.Nexus.Miner.command.Build;
import com.Infinity.Nexus.Miner.components.MinerDataComponents;
import com.Infinity.Nexus.Miner.components.OresCodec;
import com.Infinity.Nexus.Miner.config.Config;
import com.Infinity.Nexus.Miner.item.ModItemsMiner;
import de.maxhenkel.pipez.events.BlockEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.server.command.ConfigCommand;

@EventBusSubscriber(modid = InfinityNexusMiner.MOD_ID)
public class ModEvents {
    @SubscribeEvent
    public static void onCommandRegister(RegisterCommandsEvent event) {
        new Reload(event.getDispatcher());
        new Build(event.getDispatcher());
        new MinerTP(event.getDispatcher());
        ConfigCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
            if (event.getLevel().isClientSide()) return;

            Player player = event.getPlayer();
            BlockState state = event.getState();

            if (!isOre(state)) return;

            ItemStack dataCore = findDataCoreInInventory(player);
            if (dataCore == null) return;

            // ============ INCREMENTA A CONTAGEM ============
            OresCodec.OresContainer container = MinerDataComponents.getOres(dataCore);
            OresCodec.OresContainer newContainer = container.addOre(state.getBlock());

            if (newContainer != container) {
                MinerDataComponents.setOres(dataCore, newContainer);

                // Feedback
                player.sendSystemMessage(
                        Component.translatable("message.data_core.ore_mined",
                                state.getBlock().getName().getString(),
                                newContainer.ores().get(BuiltInRegistries.BLOCK.getKey(state.getBlock())).minedCount(), Config.max_core_data_ores
                        )
                );
            }
        }

        private static ItemStack findDataCoreInInventory(Player player) {
            // 1. Verifica mÃ£o principal
            ItemStack mainHand = player.getMainHandItem();
            if (mainHand.getItem() == ModItemsMiner.DATA_CORE.get()) {
                return mainHand;
            }

            // 2. Verifica mÃ£o secundÃ¡ria
            ItemStack offHand = player.getOffhandItem();
            if (offHand.getItem() == ModItemsMiner.DATA_CORE.get()) {
                return offHand;
            }

            // 3. Verifica inventÃ¡rio completo
            for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                if (!stack.isEmpty() && stack.getItem() == ModItemsMiner.DATA_CORE.get()) {
                    return stack;
                }
            }

            return null;
        }

        private static boolean isOre(BlockState state) {
            return state.tags().anyMatch(tag ->
                    tag.location().toString().equals("c:ores") ||
                            tag.location().getPath().equals("ores")
            );
        }
    }
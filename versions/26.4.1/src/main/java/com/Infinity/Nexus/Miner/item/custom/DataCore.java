package com.Infinity.Nexus.Miner.item.custom;

import com.Infinity.Nexus.Miner.components.MinerDataComponents;
import com.Infinity.Nexus.Miner.components.OresCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.text.DecimalFormat;
import java.util.Optional;
import java.util.function.Consumer;

public class DataCore extends Item {

    private static final DecimalFormat PROGRESS_FORMAT = new DecimalFormat("#0%");

    public DataCore(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState blockState = level.getBlockState(pos);
        Block block = blockState.getBlock();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (isOre(blockState)) {
            OresCodec.OresContainer container = MinerDataComponents.getOres(stack);
            Identifier blockId = getBlockId(block);
            boolean alreadyExists = container.ores().containsKey(blockId);

            OresCodec.OresContainer newContainer = container.registerOre(block);
            MinerDataComponents.setOres(stack, newContainer);

            if (newContainer != container) {
                if (alreadyExists) {
                    player.sendSystemMessage(
                            Component.translatable("message.data_core.ore_already_registered",
                                    block.getName().getString()
                            )
                    );
                } else {
                    player.sendSystemMessage(
                            Component.translatable("message.data_core.ore_added",
                                    block.getName().getString(),
                                    newContainer.ores().size(),
                                    newContainer.maxSlots()
                            )
                    );
                }
            } else {
                player.sendSystemMessage(
                        Component.translatable("message.data_core.no_space")
                );
            }

            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipAdder,
                                TooltipFlag flag) {

        OresCodec.OresContainer container = MinerDataComponents.getOres(stack);

        if (Minecraft.getInstance().hasShiftDown()) {
            addExpandedTooltip(stack, container, tooltipAdder);
        } else {
            addCompactTooltip(container, tooltipAdder);
        }
    }

    private void addExpandedTooltip(ItemStack stack, OresCodec.OresContainer container,
                                    Consumer<Component> tooltipAdder) {
        // Descrição do item
        tooltipAdder.accept(Component.translatable("tooltip.data_core.description"));
        tooltipAdder.accept(Component.empty());

        // Lista de minérios
        if (!container.ores().isEmpty()) {
            tooltipAdder.accept(Component.translatable("tooltip.data_core.ores.header"));

            container.ores().values().stream()
                    .sorted((a, b) -> b.minedCount() - a.minedCount())
                    .forEach(data -> {
                        String blockName = getBlockName(data.blockId());
                        boolean isComplete = data.isComplete();
                        String progressBar = getProgressBar(data.getProgress());
                        String progressText = PROGRESS_FORMAT.format(data.getProgress());

                        tooltipAdder.accept(Component.translatable(
                                "tooltip.data_core.ores.entry",
                                isComplete ? "§a✅ " : "§c❎ ",
                                blockName,
                                progressBar,
                                progressText
                        ));
                    });
        }
    }

    private void addCompactTooltip(OresCodec.OresContainer container,
                                   Consumer<Component> tooltipAdder) {
        if (!container.ores().isEmpty()) {
            long completeCount = container.getCompleteOres().size();

            tooltipAdder.accept(Component.translatable("tooltip.data_core.compact.ores_count",
                    container.ores().size(), container.maxSlots()));
            tooltipAdder.accept(Component.translatable("tooltip.data_core.compact.complete_ores",
                    completeCount));
            tooltipAdder.accept(Component.translatable("tooltip.data_core.compact.total_mined",
                    container.totalMined()));
        } else {
            tooltipAdder.accept(Component.translatable("tooltip.data_core.compact.empty"));
        }

        tooltipAdder.accept(Component.translatable("tooltip.infinity_nexus.pressShift"));
    }

    private String getProgressBar(float progress) {
        int bars = (int) (progress * 10);
        StringBuilder sb = new StringBuilder("[");

        for (int i = 0; i < 10; i++) {
            if (i < bars) {
                sb.append("§a█");
            } else {
                sb.append("§f░");
            }
        }

        sb.append("]");
        return sb.toString();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !MinerDataComponents.getOres(stack).ores().isEmpty();
    }

    // ============ MÉTODOS UTILITÁRIOS ============

    private boolean isOre(BlockState state) {
        return state.tags().anyMatch(tag ->
                tag.location().toString().equals("c:ores") ||
                        tag.location().getPath().equals("ores")
        );
    }

    private Identifier getBlockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    private String getBlockName(Identifier id) {
        Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(id);
        return block.map(b -> b.getName().getString()).orElse(id.getPath());
    }
}
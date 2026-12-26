package com.Infinity.Nexus.Miner.command;

import com.Infinity.Nexus.Core.component.CoreDataComponents;
import com.Infinity.Nexus.Core.items.ModItems;
import com.Infinity.Nexus.Miner.block.ModBlocksMiner;
import com.Infinity.Nexus.Miner.block.custom.Miner;
import com.Infinity.Nexus.Miner.block.entity.MinerBlockEntity;
import com.Infinity.Nexus.Miner.config.ConfigUtils;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class Build {

    public Build(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("InfinityNexusMiner")
                .then(Commands.literal("build")
                        .executes(context -> execute(context, -1))
                        .then(Commands.literal("tier")
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 9))
                                        .executes(context -> execute(context, IntegerArgumentType.getInteger(context, "tier")))))
                        .then(Commands.argument("tier", IntegerArgumentType.integer(1, 9))
                                .executes(context -> execute(context, IntegerArgumentType.getInteger(context, "tier"))))));
    }

    private int execute(CommandContext<CommandSourceStack> context, int tier) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (Exception e) {
            source.sendFailure(Component.literal("\u00A7cThis command can only be used by a player."));
            return 0;
        }

        if (!player.isCreative()) {
            source.sendFailure(Component.literal("\u00A7cThis command is only available in Creative mode."));
            return 0;
        }

        ServerLevel level = source.getLevel();
        BlockPos target = getTargetPos(player);
        Direction lineDirection = player.getDirection().getClockWise();

        if (tier == -1) {
            for (int i = 1; i <= 9; i++) {
                BlockPos base = target.relative(lineDirection, (i - 1) * 14);
                placeMinerSetup(level, player, base, i, lineDirection);
            }
            source.sendSuccess(() -> Component.literal("\u00A7aBuilt all Infinity Nexus Miner tiers in a line."), false);
        } else {
            placeMinerSetup(level, player, target, tier, lineDirection);
            source.sendSuccess(() -> Component.literal("\u00A7aBuilt Infinity Nexus Miner tier " + tier + "."), false);
        }
        return 1;
    }

    private static BlockPos getTargetPos(ServerPlayer player) {
        double reach = 32.0D;
        var start = player.getEyePosition(1.0F);
        var look = player.getViewVector(1.0F);
        var end = start.add(look.x * reach, look.y * reach, look.z * reach);
        BlockHitResult hit = player.level().clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK) {
            // Uses the position on the looked-at face (look direction), not the target block itself
            return hit.getBlockPos().relative(hit.getDirection());
        }
        // No target block: place a few blocks in front of the player
        return BlockPos.containing(start.add(look.x * 6, look.y * 6, look.z * 6));
    }

    private static void placeMinerSetup(ServerLevel level, ServerPlayer player, BlockPos target, int tier, Direction lineDirection) {
        int structureHeight = getStructureHeight(tier);
        BlockPos minerPos = target.above(structureHeight);

        Direction side = lineDirection.getCounterClockWise();
        if (!level.getBlockState(minerPos.relative(side)).canBeReplaced()) {
            side = side.getOpposite();
        }
        if (!level.getBlockState(minerPos.relative(side)).canBeReplaced()) {
            side = player.getDirection().getOpposite();
        }

        BlockPos chestSidePos = minerPos.relative(side);
        BlockPos chestTopPos = minerPos.above();

        // Place miner and chests
        level.setBlock(chestTopPos, Blocks.CHEST.defaultBlockState(), 3);
        level.setBlock(chestSidePos, Blocks.CHEST.defaultBlockState(), 3);
        level.setBlock(minerPos, ModBlocksMiner.MINER.get().defaultBlockState()
                .setValue(Miner.FACING, player.getDirection().getOpposite()), 3);

        BlockEntity be = level.getBlockEntity(minerPos);
        if (!(be instanceof MinerBlockEntity miner)) {
            return;
        }

        // Component (slot 13)
        ItemStack component = ConfigUtils.getComponentByLevel(tier);
        miner.getItemHandler(null).insertItem(13, component, false);

        // Structure blocks (slot 17) - enough for auto-build
        miner.getItemHandler(null).insertItem(17, new ItemStack(ConfigUtils.getStructureByLevel(tier).getItem(), 64), false);

        // Fuel (slot 16) - pack of coal blocks
        miner.getItemHandler(null).insertItem(16, new ItemStack(Items.COAL_BLOCK, 64), false);

        // Upgrades (slots 9-12): 1 pusher + 3 speed (stack 4 each)
        miner.getItemHandler(null).insertItem(9, new ItemStack(ModItems.PUSHER_UPGRADE.get(), 1), false);
        miner.getItemHandler(null).insertItem(10, new ItemStack(ModItems.SPEED_UPGRADE.get(), 4), false);
        miner.getItemHandler(null).insertItem(11, new ItemStack(ModItems.SPEED_UPGRADE.get(), 4), false);
        miner.getItemHandler(null).insertItem(12, new ItemStack(ModItems.SPEED_UPGRADE.get(), 4), false);

        // Fortune tool (slot 14) - Netherite pickaxe with Fortune 3
        ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        var enchantments = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var fortune = enchantments.getHolderOrThrow(Enchantments.FORTUNE);
        pickaxe.enchant(fortune, 3);
        miner.getItemHandler(null).insertItem(14, pickaxe, false);

        // Linking tool (slot 15) configured to side chest
        ItemStack linker = new ItemStack(ModItems.LINKING_TOOL.get());
        String linkCoords = "[x=" + chestSidePos.getX() + ",y=" + chestSidePos.getY() + ",z=" + chestSidePos.getZ() + ",face=up]";
        linker.set(DataComponents.CUSTOM_NAME, Component.literal(linkCoords));
        linker.set(DataComponents.ITEM_NAME, Component.literal("w=0,x=" + chestSidePos.getX() + ",y=" + chestSidePos.getY() + ",z=" + chestSidePos.getZ()));
        linker.set(CoreDataComponents.LINKINGTOOL_COORDS, chestSidePos);
        miner.getItemHandler(null).insertItem(15, linker, false);

        // Assemble/atualiza a estrutura
        miner.makeStructure();
        miner.resetVerify();

        // Fill the mining area with ore mineable by this tier
        fillMiningArea(level, minerPos, tier);

        miner.setChanged();
        level.sendBlockUpdated(minerPos, level.getBlockState(minerPos), level.getBlockState(minerPos), 3);
    }

    private static void fillMiningArea(ServerLevel level, BlockPos minerPos, int tier) {
        int machineLevel = Math.max(tier - 1, 0); // mesmo base usado pelo miner (0-based)
        int levelMatch = (machineLevel == 8 ? 7 : machineLevel);
        int radio = ((int) Math.floor((double) levelMatch / 2) + 1);

        int startX = minerPos.getX() - radio;
        int startY = minerPos.getY() - ((int) Math.floor((double) levelMatch + 4) / 2) * 2;
        int startZ = minerPos.getZ() - radio;

        int endX = minerPos.getX() + radio;
        int endY = minerPos.getY() - 2;
        int endZ = minerPos.getZ() + radio;

        Block ore = getOreForTier(tier);
        for (int x = startX; x <= endX; x++) {
            for (int y = startY; y <= endY; y++) {
                for (int z = startZ; z <= endZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    var state = level.getBlockState(pos);
                    // Do not overwrite the setup structure/blocks
                    if (state.isAir() || state.canBeReplaced() || state.getBlock() == ModBlocksMiner.STRUCTURAL_BLOCK.get()) {
                        level.setBlock(pos, ore.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static Block getOreForTier(int tier) {
        // One example ore per tier (mineable by the matching tier)
        return switch (tier) {
            case 1 -> Blocks.COAL_ORE;
            case 2 -> Blocks.REDSTONE_ORE;
            case 3 -> Blocks.COPPER_ORE;
            case 4 -> Blocks.IRON_ORE;
            case 5 -> Blocks.GOLD_ORE;
            case 6 -> Blocks.LAPIS_ORE;
            case 7 -> Blocks.DIAMOND_ORE;
            case 8 -> Blocks.EMERALD_ORE;
            case 9 -> Blocks.ANCIENT_DEBRIS;
            default -> Blocks.COAL_ORE;
        };
    }

    private static int getStructureHeight(int tier) {
        return switch (tier) {
            case 1, 2 -> 4;
            case 3, 4 -> 6;
            case 5, 6 -> 8;
            case 7, 8, 9 -> 10;
            default -> 4;
        };
    }
}

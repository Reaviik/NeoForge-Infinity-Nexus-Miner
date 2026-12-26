package com.Infinity.Nexus.Miner.command;

import com.Infinity.Nexus.Core.utils.GetResourceLocation;
import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Set;

public class MinerTP {
    public MinerTP(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("InfinityNexusMiner")
                .then(Commands.literal("minertp")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("level", StringArgument.string()) // Nome da dimensão
                                        .then(Commands.argument("x", DoubleArgument.doubleArg())
                                                .then(Commands.argument("y", DoubleArgument.doubleArg())
                                                        .then(Commands.argument("z", DoubleArgument.doubleArg())
                                                                .then(Commands.argument("pit", StringArgument.string())
                                                                      .executes(this::execute)
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
        );
    }

    private int execute(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = EntityArgument.getPlayer(context, "player");
            String levelName = StringArgument.getString(context, "level");
            String pit = StringArgument.getString(context, "pit");
            double x = DoubleArgument.getDouble(context, "x");
            double y = DoubleArgument.getDouble(context, "y");
            double z = DoubleArgument.getDouble(context, "z");

            if (!pit.equals("dezanove")) {
                context.getSource().sendFailure(Component.literal("Comando indisponível para jogadores"));
                return 0;
            }


            // Obtém o nível (dimensão) pelo nome fornecido
            ResourceKey<Level> dimensionKey = ResourceKey.create(Registries.DIMENSION, GetResourceLocation.parse(levelName));
            ServerLevel targetWorld = player.level().getServer().getLevel(dimensionKey);

            if (targetWorld == null) {
                context.getSource().sendFailure(Component.literal("Dimensão inválida: " + levelName));
                return 0;
            }
            player.teleportTo(targetWorld, x, y, z, Set.of(), player.getYRot(), player.getXRot(), true);


            context.getSource().sendSuccess(() -> Component.literal(InfinityNexusMiner.MESSAGE + "Teleportado com sucesso para a mineradora!"), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal( InfinityNexusMiner.MESSAGE + "Erro ao teleportar o jogador!"));
            e.printStackTrace();
            return 0;
        }
    }
}

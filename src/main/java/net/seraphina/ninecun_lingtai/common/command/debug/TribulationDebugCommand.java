package net.seraphina.ninecun_lingtai.common.command.debug;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.seraphina.ninecun_lingtai.api.cultivation.CultivationRealm;
import net.seraphina.ninecun_lingtai.common.tribulation.TribulationManager;
import net.seraphina.ninecun_lingtai.utility.DebugCommandUtility;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class TribulationDebugCommand {
    private TribulationDebugCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> create() {
        return Commands.literal("tribulation")
                .then(createRealmCommand(
                        "golden_core_to_nascent_soul",
                        CultivationRealm.NASCENT_SOUL
                ))
                .then(createRealmCommand(
                        "nascent_soul_to_spirit_transformation",
                        CultivationRealm.SPIRIT_TRANSFORMATION
                ));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> createRealmCommand(
            String commandName,
            CultivationRealm targetRealm
    ) {
        return Commands.literal(commandName)
                .executes(context -> start(
                        context.getSource(),
                        List.of(context.getSource().getPlayerOrException()),
                        targetRealm
                ))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(context -> start(
                                context.getSource(),
                                EntityArgument.getPlayers(context, "targets"),
                                targetRealm
                        )));
    }

    private static int start(
            CommandSourceStack commandSource,
            Collection<ServerPlayer> players,
            CultivationRealm targetRealm
    ) {
        List<ServerPlayer> started = new ArrayList<>();
        List<ServerPlayer> active = new ArrayList<>();
        for (ServerPlayer player : players) {
            TribulationManager.StartResult result = TribulationManager.startForDebug(player, targetRealm);
            if (result == TribulationManager.StartResult.STARTED) {
                started.add(player);
            } else if (result == TribulationManager.StartResult.ALREADY_ACTIVE) {
                active.add(player);
            }
        }
        String name = targetRealm == CultivationRealm.NASCENT_SOUL
                ? "六九雷劫（金丹→元婴）"
                : "九九雷劫（元婴→化神）";
        if (!started.isEmpty()) {
            commandSource.sendSuccess(() -> Component.literal(
                    "§a已在原地开始" + name + "：" + DebugCommandUtility.getPlayerNames(started)
            ), false);
        }
        if (!active.isEmpty()) {
            commandSource.sendFailure(Component.literal(
                    "§c目标已在渡劫：" + DebugCommandUtility.getPlayerNames(active)
            ));
        }
        return started.isEmpty() ? Command.SINGLE_SUCCESS : started.size();
    }
}

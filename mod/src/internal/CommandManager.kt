package cat.freya.khs.mod.internal

import cat.freya.khs.mod.KhsMod
import cat.freya.khs.mod.ModPlayer
import com.mojang.brigadier.Command
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import java.util.concurrent.CompletableFuture
import java.util.function.Predicate
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.arguments.StringArgument
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion
import net.minecraft.commands.suggestions.SuggestionContext
import net.minecraft.commands.suggestions.SuggestionProviders
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer

class CommandManager(
    private val mod: KhsMod,
    dispatcher: CommandDispatcher<CommandSourceStack>,
) : Command<CommandSourceStack>, Predicate<CommandSourceStack>, ServerOnlyCustomSuggestion {
    private val command = mod.khs.commandGroup

    init {
        dispatcher.register(
            Commands.literal(command.label)
                .executes(this)
                .then(
                    Commands.argument("args", StringArgument.greedyString())
                        .suggests(SuggestionProviders.serverOnly(this))
                        .executes(this),
                ),
        )
    }

    override fun test(source: CommandSourceStack): Boolean {
        return source.player != null
    }

    override fun run(ctx: CommandContext<CommandSourceStack>): Int {
        val player = ctx.source.player ?: return 0
        val khsPlayer = ModPlayer(mod, player)
        val args = ctx.input.split(" ").drop(1)

        command.handleCommand(khsPlayer, args)

        return 1
    }

    override fun generate(
        server: MinecraftServer,
        ctx: CommandContext<out SuggestionContext>,
        builder: SuggestionsBuilder,
    ): CompletableFuture<Suggestions> {
        val player = ctx.source.entity() as? ServerPlayer ?: return builder.buildFuture()

        val khsPlayer = ModPlayer(mod, player)
        val args = ctx.input.split(" ").drop(1)

        val lastSpace = ctx.input.lastIndexOf(' ')
        val offset = if (lastSpace == -1) 0 else lastSpace + 1
        val withArgsBuilder = builder.createOffset(offset)

        command.handleTabComplete(khsPlayer, args).forEach {
            withArgsBuilder.suggest(it)
        }

        return withArgsBuilder.buildFuture()
    }
}

package com.yazzooyazoo.cwflash.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.yazzooyazoo.cwflash.power.ModPowers;
import com.yazzooyazoo.cwflash.power.PlayerPower;
import com.yazzooyazoo.cwflash.power.Power;
import com.yazzooyazoo.cwflash.power.PowerType;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterPower;
import com.yazzooyazoo.cwflash.power.speedster.SpeedsterStats;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Operator commands for testing:
 * <pre>
 * /cwflash power give &lt;players&gt; &lt;power&gt;
 * /cwflash power remove &lt;players&gt;
 * /cwflash power info &lt;player&gt;
 * /cwflash speedster level &lt;players&gt; &lt;level&gt;
 * /cwflash speedster refill &lt;players&gt;
 * </pre>
 */
public final class CWFlashCommand {
    private static final int OPERATOR = 2;

    private static final DynamicCommandExceptionType UNKNOWN_POWER = new DynamicCommandExceptionType(
            id -> Component.translatable("commands.cwflash.unknown_power", id));
    private static final SimpleCommandExceptionType NO_SPEEDSTERS = new SimpleCommandExceptionType(
            Component.translatable("commands.cwflash.speedster.none"));

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cwflash")
                .requires(source -> source.hasPermission(OPERATOR))
                .then(powerCommands())
                .then(speedsterCommands()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> powerCommands() {
        return Commands.literal("power")
                .then(Commands.literal("give")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("power", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                                ModPowers.registry().getKeys(), builder))
                                        .executes(CWFlashCommand::givePower))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(CWFlashCommand::removePower)))
                .then(Commands.literal("info")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(CWFlashCommand::showPower)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> speedsterCommands() {
        return Commands.literal("speedster")
                .then(Commands.literal("level")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, SpeedsterStats.MAX_LEVEL))
                                        .executes(CWFlashCommand::setLevel))))
                .then(Commands.literal("refill")
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(CWFlashCommand::refillEnergy)));
    }

    private static int givePower(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "power");
        PowerType type = ModPowers.registry().getValue(id);
        if (type == null) {
            throw UNKNOWN_POWER.create(id);
        }
        int count = setPower(context, type);
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.cwflash.give", type.getDisplayName(), count), true);
        return count;
    }

    private static int removePower(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = setPower(context, null);
        context.getSource().sendSuccess(() -> Component.translatable("commands.cwflash.remove", count), true);
        return count;
    }

    private static int setPower(CommandContext<CommandSourceStack> context, @Nullable PowerType type)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            PlayerPower.get(player).ifPresent(slot -> slot.setPower(player, type));
        }
        return players.size();
    }

    private static int showPower(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        Optional<Power> power = PlayerPower.find(player, Power.class);
        Component message = power.isPresent()
                ? Component.translatable("commands.cwflash.info", player.getDisplayName(), power.get().getType().getDisplayName())
                : Component.translatable("commands.cwflash.info.none", player.getDisplayName());
        context.getSource().sendSuccess(() -> message, false);
        return power.isPresent() ? 1 : 0;
    }

    private static int setLevel(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int level = IntegerArgumentType.getInteger(context, "level");
        int count = changeSpeedsters(context, stats -> stats.setLevel(level));
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.cwflash.speedster.level", level, count), true);
        return count;
    }

    private static int refillEnergy(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = changeSpeedsters(context, SpeedsterStats::refillEnergy);
        context.getSource().sendSuccess(
                () -> Component.translatable("commands.cwflash.speedster.refill", count), true);
        return count;
    }

    /** Applies a change to every targeted player who is a speedster. */
    private static int changeSpeedsters(CommandContext<CommandSourceStack> context, Consumer<SpeedsterStats> change)
            throws CommandSyntaxException {
        int count = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            Optional<SpeedsterPower> speedster = PlayerPower.find(player, SpeedsterPower.class);
            if (speedster.isPresent()) {
                change.accept(speedster.get().getStats());
                speedster.get().markDirty();
                count++;
            }
        }
        if (count == 0) {
            throw NO_SPEEDSTERS.create();
        }
        return count;
    }

    private CWFlashCommand() {}
}

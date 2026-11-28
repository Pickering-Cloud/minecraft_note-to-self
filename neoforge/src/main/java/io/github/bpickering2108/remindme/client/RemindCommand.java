package io.github.bpickering2108.remindme.client;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.bpickering2108.remindme.core.model.Condition;
import io.github.bpickering2108.remindme.core.notebook.NotebookSession;
import io.github.bpickering2108.remindme.core.reminder.Reminders;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * The client-side {@code /remind} command for quick single-condition reminders. Each subcommand
 * adds an enabled one-shot reminder; the reminder screens handle repeating reminders and several
 * conditions.
 *
 * <pre>
 * /remind item &lt;item&gt; &lt;count&gt; &lt;message&gt;
 * /remind tag &lt;tag&gt; &lt;count&gt; &lt;message&gt;
 * /remind dimension &lt;dimension&gt; &lt;message&gt;
 * /remind biome &lt;biome&gt; &lt;message&gt;
 * /remind level &lt;level&gt; &lt;message&gt;
 * /remind here &lt;radius&gt; &lt;message&gt;
 * /remind login &lt;message&gt;
 * </pre>
 */
final class RemindCommand {

    private static final String ID = "id";
    private static final String NUMBER = "number";
    private static final String MESSAGE = "message";

    private RemindCommand() {
    }

    static void register(RegisterClientCommandsEvent event) {
        Guard.run("registering /remind", () -> event.getDispatcher().register(Commands.literal("remind")
                .then(idWithCount("item", suggest(GameIds::itemIds), GameIds::isItem, "notetoself.command.remind.unknown_item",
                        (id, count) -> new Condition.Inventory(id, count)))
                .then(idWithCount("tag", suggest(() -> GameIds.itemTags().map(TagKey::location)), GameIds::isItemTag,
                        "notetoself.command.remind.unknown_tag", (id, count) -> new Condition.Inventory("#" + id, count)))
                .then(id("dimension", suggest(GameIds::dimensionIds), GameIds::isDimension,
                        "notetoself.command.remind.unknown_dimension", Condition.Dimension::new))
                .then(id("biome", suggest(GameIds::biomeIds), GameIds::isBiome,
                        "notetoself.command.remind.unknown_biome", Condition.Biome::new))
                .then(Commands.literal("level")
                        .then(Commands.argument(NUMBER, IntegerArgumentType.integer(0, Reminders.MAX_NUMBER))
                                .then(message(context -> new Condition.XpLevel(
                                        IntegerArgumentType.getInteger(context, NUMBER))))))
                .then(Commands.literal("here")
                        .then(Commands.argument(NUMBER, IntegerArgumentType.integer(1, Reminders.MAX_NUMBER))
                                .then(message(RemindCommand::here))))
                .then(Commands.literal("login").then(message(context -> new Condition.OnLogin())))));
    }

    /** Builds a condition from the parsed arguments, or returns null after reporting a problem. */
    private interface ConditionFactory extends Function<CommandContext<CommandSourceStack>, Condition> {
    }

    private interface CountedFactory {
        Condition create(String id, int count);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> idWithCount(String name,
            SuggestionProvider<CommandSourceStack> suggestions, Predicate<String> exists, String unknownKey,
            CountedFactory factory) {
        return Commands.literal(name)
                .then(Commands.argument(ID, ResourceLocationArgument.id()).suggests(suggestions)
                        .then(Commands.argument(NUMBER, IntegerArgumentType.integer(1, Reminders.MAX_NUMBER))
                                .then(message(context -> {
                                    String id = knownId(context, exists, unknownKey);
                                    return id == null ? null
                                            : factory.create(id, IntegerArgumentType.getInteger(context, NUMBER));
                                }))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> id(String name,
            SuggestionProvider<CommandSourceStack> suggestions, Predicate<String> exists, String unknownKey,
            Function<String, Condition> factory) {
        return Commands.literal(name)
                .then(Commands.argument(ID, ResourceLocationArgument.id()).suggests(suggestions)
                        .then(message(context -> {
                            String id = knownId(context, exists, unknownKey);
                            return id == null ? null : factory.apply(id);
                        })));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> message(ConditionFactory condition) {
        return Commands.argument(MESSAGE, StringArgumentType.greedyString())
                .executes(context -> add(context, condition));
    }

    private static SuggestionProvider<CommandSourceStack> suggest(Supplier<Stream<ResourceLocation>> ids) {
        return (context, builder) -> {
            try {
                return SharedSuggestionProvider.suggestResource(ids.get(), builder);
            } catch (RuntimeException | LinkageError e) {
                Guard.report("suggesting IDs for /remind", e);
                return builder.buildFuture();
            }
        };
    }

    /** The ID argument if the game knows it, otherwise null (after telling the player). */
    private static String knownId(CommandContext<CommandSourceStack> context, Predicate<String> exists,
            String unknownKey) {
        String id = ResourceLocationArgument.getId(context, ID).toString();
        if (!exists.test(id)) {
            context.getSource().sendFailure(Component.translatable(unknownKey, id));
            return null;
        }
        return id;
    }

    private static Condition here(CommandContext<CommandSourceStack> context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            context.getSource().sendFailure(Component.translatable("notetoself.notebook.no_world"));
            return null;
        }
        BlockPos position = minecraft.player.blockPosition();
        return new Condition.Proximity(minecraft.level.dimension().location().toString(), position.getX(),
                position.getY(), position.getZ(), IntegerArgumentType.getInteger(context, NUMBER));
    }

    private static int add(CommandContext<CommandSourceStack> context, ConditionFactory factory) {
        CommandSourceStack source = context.getSource();
        NotebookSession session = ClientState.session();
        if (session == null || !session.canEdit()) {
            source.sendFailure(Messages.unavailable(session));
            return 0;
        }
        String message = StringArgumentType.getString(context, MESSAGE);
        if (Reminders.cleanMessage(message).isEmpty()) {
            source.sendFailure(Component.translatable("notetoself.command.remind.empty"));
            return 0;
        }
        Condition condition;
        try {
            condition = factory.apply(context);
        } catch (RuntimeException | LinkageError e) {
            Guard.report("reading /remind", e);
            source.sendFailure(Component.translatable("notetoself.error.generic"));
            return 0;
        }
        if (condition == null) {
            return 0;
        }
        List<Condition> conditions = List.of(condition);
        boolean saved = Guard.run("adding a reminder from /remind",
                () -> session.update(data -> Reminders.add(data, message, conditions)));
        if (!saved) {
            source.sendFailure(Component.translatable("notetoself.error.generic"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("notetoself.command.remind.added",
                Reminders.cleanMessage(message)), false);
        return 1;
    }
}

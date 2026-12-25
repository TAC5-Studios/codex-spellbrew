package com.tac5studios.codexspellbrew.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.config.BookSettings;
import com.tac5studios.codexspellbrew.config.EnchantSettings;
import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.config.PaperSettings;
import com.tac5studios.codexspellbrew.config.PotionSettings;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import com.tac5studios.codexspellbrew.config.TowerSettings;
import com.tac5studios.codexspellbrew.config.WishNames;
import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.network.PotionNumbers;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.tower.TowerStructure;
import com.tac5studios.codexspellbrew.tower.VillageStyle;
import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.StarStaff;
import com.tac5studios.codexspellbrew.wish.Wish;
import com.tac5studios.codexspellbrew.wish.WishTalk;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public final class SpellbrewCommand {
    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void onRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spellbrew")
                .then(Commands.literal("reload")
                        .requires(src -> allowed(src, Permissions.RELOAD, 3))
                        .executes(SpellbrewCommand::reload))
                .then(Commands.literal("wish")
                        .requires(src -> allowed(src, Permissions.STARS, 3))
                        .executes(ctx -> talk(ctx, null))
                        .then(Commands.literal("clear").executes(ctx -> {
                            Blessings.clear(ctx.getSource().getPlayerOrException());
                            return say(ctx, "All blessings are gone.");
                        }))
                        .then(Commands.argument("wish", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Wish.values()).map(Wish::id), b))
                                .executes(ctx -> talk(ctx, StringArgumentType.getString(ctx, "wish")))))
                .then(Commands.literal("stars")
                        .requires(src -> allowed(src, Permissions.STARS, 3))
                        .executes(ctx -> say(ctx, StarStaff.list(ctx.getSource().getServer())))
                        .then(Commands.literal("scatter").executes(ctx -> say(ctx, StarStaff.scatter(ctx.getSource().getServer()))))
                        .then(Commands.literal("gather").executes(ctx -> say(ctx, StarStaff.gather(ctx.getSource().getPlayerOrException())))))
                .then(Commands.literal("tower")
                        .requires(src -> allowed(src, Permissions.TOWER, 3))
                        .then(Commands.argument("style", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.stream(VillageStyle.values()).map(VillageStyle::getSerializedName), b))
                                .executes(ctx -> raiseTower(ctx, ctx.getSource().getLevel().random.nextLong()))
                                .then(Commands.argument("seed", LongArgumentType.longArg())
                                        .executes(ctx -> raiseTower(ctx, LongArgumentType.getLong(ctx, "seed"))))))
                .then(Commands.literal("book")
                        .requires(src -> allowed(src, Permissions.GIVE, 2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("enchant", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                SpellEnchant.all().stream().map(e -> e.id().getPath()), b))
                                        .executes(ctx -> giveBook(ctx, null, 0))
                                        .then(Commands.argument("tier", StringArgumentType.word())
                                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                        ModItems.BOOK_TIERS.stream().map(Tier::word), b))
                                                .executes(ctx -> giveBook(ctx, StringArgumentType.getString(ctx, "tier"), 0))
                                                .then(Commands.argument("level", IntegerArgumentType.integer(1))
                                                        .executes(ctx -> giveBook(ctx, StringArgumentType.getString(ctx, "tier"),
                                                                IntegerArgumentType.getInteger(ctx, "level")))))))));
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        List<String> broken = new ArrayList<>();
        if (!ShardSettings.load()) {
            broken.add("shards.toml");
        }
        if (!BookSettings.load()) {
            broken.add("books.toml");
        }
        if (!EnchantSettings.load()) {
            broken.add("enchants.toml");
        }
        if (!PotionSettings.load()) {
            broken.add("potions.toml");
        }
        if (!MagusSettings.load()) {
            broken.add("magus.toml");
        }
        if (!TowerSettings.load()) {
            broken.add("tower.toml");
        }
        if (!PaperSettings.load()) {
            broken.add("papers.toml");
        }
        if (!WishSettings.load()) {
            broken.add("wishes.toml");
        }
        if (!WishNames.load()) {
            broken.add("wish_names.toml");
        }
        if (!broken.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("Mistake in " + String.join(" and ", broken)
                    + ", so those settings weren't changed. The console shows where."));
            return 0;
        }
        PotionNumbers.sendToAll();
        Wings.tellAll(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.literal("Codex: Spellbrew configs reloaded."), true);
        return 1;
    }

    /** No tier means the enchant's lowest; level 0 means the lowest level of that tier. */
    private static int giveBook(CommandContext<CommandSourceStack> ctx, String tierId, int level) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, "enchant");
        ResourceLocation id = ResourceLocation.tryBuild(CodexSpellbrew.MOD_ID, name);
        SpellEnchant enchant = id == null ? null : SpellEnchant.byId(id);
        if (enchant == null) {
            return fail(ctx, "There is no enchant called " + name + ".");
        }
        Tier tier = enchant.start();
        if (tierId != null) {
            Tier asked = tierById(tierId);
            if (asked == null || !enchant.hasTier(asked)) {
                return fail(ctx, name + " goes from " + tier.word() + " to " + enchant.cap().word() + ".");
            }
            tier = asked;
        }
        int low = enchant.lowestLevel(tier);
        int high = enchant.highestLevel(tier);
        int wanted = level == 0 ? low : level;
        if (wanted < low || wanted > high) {
            return fail(ctx, name + " at " + tier.word() + " is level " + (low == high ? low : low + " or " + high) + ".");
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "players");
        for (ServerPlayer player : players) {
            ItemStack book = new ItemStack(ModItems.BOOKS.get(tier).get());
            book.set(ModComponents.BOOK.get(), BookData.roll(enchant, wanted, player.getRandom()));
            Component shown = book.getDisplayName();
            ItemHandlerHelper.giveItemToPlayer(player, book);
            ctx.getSource().sendSuccess(() -> Component.literal("Gave ").append(shown).append(" to ").append(player.getDisplayName()), true);
        }
        return players.size();
    }

    /** Talks to Aurelios without calling him, about one wish or five at random. */
    private static int talk(CommandContext<CommandSourceStack> ctx, String id) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Wish wish = id == null ? null : Wish.byId(id);
        if (id != null && wish == null) {
            return fail(ctx, "There is no wish called " + id + ".");
        }
        WishTalk.open(player, wish == null ? WishTalk.pick(player) : List.of(wish));
        return 1;
    }

    private static int say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    /** A Magus tower whose middle is right where the command is run. */
    private static int raiseTower(CommandContext<CommandSourceStack> ctx, long seed) {
        String name = StringArgumentType.getString(ctx, "style");
        for (VillageStyle style : VillageStyle.values()) {
            if (style.getSerializedName().equals(name)) {
                String built = TowerStructure.raise(ctx.getSource().getLevel(), BlockPos.containing(ctx.getSource().getPosition()).below(), style, seed);
                ctx.getSource().sendSuccess(() -> Component.literal("Raised a Magus tower (seed " + seed + "): " + built), true);
                return 1;
            }
        }
        return fail(ctx, "There is no village style called " + name + ".");
    }

    private static Tier tierById(String id) {
        for (Tier tier : ModItems.BOOK_TIERS) {
            if (tier.word().equals(id)) {
                return tier;
            }
        }
        return null;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, String message) {
        ctx.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private static boolean allowed(CommandSourceStack src, PermissionNode<Boolean> node, int level) {
        ServerPlayer player = src.getPlayer();
        return player == null ? src.hasPermission(level) : Permissions.has(player, node);
    }
}

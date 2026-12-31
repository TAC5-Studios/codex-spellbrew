package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.cauldron.BrewingRecipe;
import com.tac5studios.codexspellbrew.grimoire.GrimoireRecipe;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** The recipes the Grimoire shows. The game itself keeps recipes to the server. */
public record RecipePages(List<BrewingRecipe> brews, List<GrimoireRecipe> crafts) implements CustomPacketPayload {
    public static final Type<RecipePages> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "recipe_pages"));
    private static final StreamCodec<RegistryFriendlyByteBuf, RecipePages> CODEC = StreamCodec.composite(
            BrewingRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()), RecipePages::brews,
            GrimoireRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()), RecipePages::crafts,
            RecipePages::new);

    /** What the server sent; only the client looks at it. */
    private static RecipePages known = new RecipePages(List.of(), List.of());

    public static RecipePages known() {
        return known;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (pages, context) -> known = pages);
    }

    /** On joining and on /reload. */
    public static void onSync(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();
        List<GrimoireRecipe> crafts = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (holder.value() instanceof GrimoireRecipe recipe) {
                crafts.add(recipe);
            }
        }
        RecipePages pages = new RecipePages(brews(server), crafts);
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, pages));
    }

    public static List<BrewingRecipe> brews(MinecraftServer server) {
        return server.getRecipeManager().recipeMap().byType(ModRecipes.BREWING.get()).stream().map(RecipeHolder::value).toList();
    }

    @Override
    public @NotNull Type<RecipePages> type() {
        return TYPE;
    }
}

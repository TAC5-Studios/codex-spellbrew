package com.tac5studios.codexspellbrew.grimoire;

import com.tac5studios.codexspellbrew.compat.Made;
import com.tac5studios.codexspellbrew.compat.SpellRecipe;
import java.util.Optional;
import java.util.List;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A crafting recipe only a player who has read a Grimoire can use, at a crafting table.
 * The recipe book, recipe viewers and machines see nothing in it; only the Grimoire shows what it takes.
 */
public final class GrimoireRecipe extends SpellRecipe {
    public static final MapCodec<GrimoireRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
            Made.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(inst, GrimoireRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, GrimoireRecipe> STREAM_CODEC = StreamCodec.composite(
            ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.pattern,
            Made.STREAM_CODEC, recipe -> recipe.result,
            GrimoireRecipe::new);

    /** Whoever the crafting table is working out a result for right now. */
    private static final ThreadLocal<Player> CRAFTER = new ThreadLocal<>();

    private final ShapedRecipePattern pattern;
    private final Made result;

    public GrimoireRecipe(ShapedRecipePattern pattern, Made result) {
        this.pattern = pattern;
        this.result = result;
    }

    public static void craftingFor(@Nullable Player player) {
        if (player == null) {
            CRAFTER.remove();
        } else {
            CRAFTER.set(player);
        }
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (!pattern.matches(input)) {
            return false;
        }
        // Taking the result asks again, and by then the game itself knows who is crafting.
        Player crafter = CRAFTER.get() != null ? CRAFTER.get() : CommonHooks.getCraftingPlayer();
        return !MagusSettings.lockCrafting || crafter != null && Discoveries.hasRead(crafter);
    }

    @Override
    protected ItemStack make(CraftingInput input) {
        return result.get();
    }

    /** For the Grimoire: three rows of three. */
    public List<Optional<Ingredient>> shown() {
        return pattern.ingredients();
    }

    public ItemStack makes() {
        return result.get();
    }

    @Override
    public @NotNull RecipeSerializer<GrimoireRecipe> getSerializer() {
        return ModRecipes.GRIMOIRE_SERIALIZER.get();
    }
}

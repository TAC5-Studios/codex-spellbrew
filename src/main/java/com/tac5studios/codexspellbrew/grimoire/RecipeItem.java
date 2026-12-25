package com.tac5studios.codexspellbrew.grimoire;

import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** How to brew one potion of the Arcane Cauldron. */
public class RecipeItem extends PaperItem {
    public RecipeItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ArcanePotion potion) {
        ItemStack out = new ItemStack(ModItems.POTION_RECIPE.get());
        out.set(ModComponents.BREWS.get(), ModItems.POTIONS.get(potion).get());
        return out;
    }

    /** Null on a blank one. */
    public static ArcanePotionItem potion(ItemStack paper) {
        return paper.get(ModComponents.BREWS.get()) instanceof ArcanePotionItem potion ? potion : null;
    }

    /** The liquid in the drawing. */
    public static int tint(ItemStack paper, int layer) {
        ArcanePotionItem potion = potion(paper);
        return layer != 1 ? -1 : 0xFF000000 | (potion == null ? 0xB9A8D0 : potion.potion().color());
    }

    @Override
    boolean put(ServerPlayer reader, ItemStack paper) {
        ArcanePotionItem potion = potion(paper);
        if (potion == null) {
            return false;
        }
        if (Discoveries.brewed(reader, new ItemStack(potion))) {
            return true;
        }
        tell(reader, Component.translatable("message.codex_spellbrew.recipe_known"));
        return false;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        ArcanePotionItem potion = potion(stack);
        if (potion != null) {
            lines.add(potion.getDescription().copy().withStyle(s -> s.withColor(potion.potion().tier().color())));
        }
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.BLUE));
    }
}

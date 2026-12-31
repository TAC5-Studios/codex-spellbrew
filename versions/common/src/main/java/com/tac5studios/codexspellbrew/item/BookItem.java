package com.tac5studios.codexspellbrew.item;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** An enchant book. One item per tier; the enchant, level and chances are stored on the stack. */
public class BookItem extends TieredItem {
    private static final String TOOLTIP = "tooltip.codex_spellbrew.";

    public BookItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        BookData data = stack.get(ModComponents.BOOK.get());
        SpellEnchant enchant = data == null ? null : SpellEnchant.byId(data.enchant());
        if (enchant == null) {
            return super.getName(stack);
        }
        MutableComponent name = enchant.name();
        if (enchant.maxLevel() > 1) {
            name.append(" " + data.level());
        }
        return name.withStyle(s -> s.withColor(tier().color()));
    }

    /** A blank book (from a command or loot table without data) becomes a random one of its tier. */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity holder, int slot, boolean selected) {
        if (!level.isClientSide() && !stack.has(ModComponents.BOOK.get())) {
            BookData data = BookData.rollAny(tier(), level.getRandom());
            if (data != null) {
                stack.set(ModComponents.BOOK.get(), data);
            }
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        BookData data = stack.get(ModComponents.BOOK.get());
        SpellEnchant enchant = data == null ? null : SpellEnchant.byId(data.enchant());
        if (enchant == null) {
            return;
        }
        lines.add(enchant.lore().withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());
        lines.add(tier() == enchant.cap()
                ? line("tier", tier().displayName())
                : line("tier_up_to", tier().displayName(), enchant.cap().displayName()));
        if (enchant.maxLevel() > 1) {
            lines.add(line("level", value(data.level()), value(enchant.maxLevel())));
        }
        lines.add(line("fits", enchant.fits().withStyle(ChatFormatting.WHITE)));
        lines.add(Component.empty());
        if (tier() == Tier.GOD) {
            lines.add(Component.translatable(TOOLTIP + "always_succeeds").withStyle(ChatFormatting.GREEN));
            return;
        }
        lines.add(line("application_chance", percent(data.application())));
        if (tier() != enchant.cap() || data.level() < enchant.maxLevel()) {
            lines.add(line("ascension_chance", percent(data.ascension())));
        }
        lines.add(line("attempts", Component.literal(String.valueOf(data.attempts()))
                .withStyle(data.attempts() > 1 ? ChatFormatting.WHITE : ChatFormatting.RED)));
    }

    private static Component line(String key, Object... args) {
        return Component.translatable(TOOLTIP + key, args).withStyle(ChatFormatting.GRAY);
    }

    private static Component value(int number) {
        return Component.literal(String.valueOf(number)).withStyle(ChatFormatting.WHITE);
    }

    private static Component percent(int chance) {
        ChatFormatting color = chance >= 70 ? ChatFormatting.GREEN : chance >= 35 ? ChatFormatting.YELLOW : ChatFormatting.RED;
        return Component.literal(chance + "%").withStyle(color);
    }
}

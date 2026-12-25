package com.tac5studios.codexspellbrew.item;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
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

/** A shard with lore. Essence and Ascension Shards also carry the success chance they add to a book. */
public class ShardItem extends TieredItem {
    public enum Kind { ESSENCE, ASCENSION, DIVINE }

    private static final String TOOLTIP = "tooltip.codex_spellbrew.";

    private final Kind kind;

    public ShardItem(Kind kind, Tier tier, Properties properties) {
        super(tier, properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** Shards that didn't come from a drop (commands, creative tab, older shards) get their value here. */
    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity holder, int slot, boolean selected) {
        if (kind != Kind.DIVINE && !level.isClientSide() && !stack.has(ModComponents.SUCCESS.get())) {
            ShardRoller.rollSuccess(stack, kind, level.getRandom());
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.empty());
        if (kind == Kind.DIVINE) {
            lines.add(Component.translatable(TOOLTIP + "divine_use").withStyle(ChatFormatting.GRAY));
            return;
        }
        String chance = kind == Kind.ESSENCE ? "application_chance" : "ascension_chance";
        Integer success = stack.get(ModComponents.SUCCESS.get());
        MutableComponent value = success == null
                ? Component.translatable(TOOLTIP + "not_rolled").withStyle(ChatFormatting.DARK_GRAY)
                : Component.literal("+" + success + "%").withStyle(ChatFormatting.GREEN);
        lines.add(Component.translatable(TOOLTIP + chance, value).withStyle(ChatFormatting.GRAY));
        // An Ascension Shard lifts a book from the tier below, or levels up a book of its own tier.
        lines.add((kind == Kind.ESSENCE
                ? Component.translatable(TOOLTIP + "for_tier", tier().displayName())
                : Component.translatable(TOOLTIP + "for_tiers", Tier.values()[tier().ordinal() - 1].displayName(), tier().displayName()))
                .withStyle(ChatFormatting.GRAY));
    }
}

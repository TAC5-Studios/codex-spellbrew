package com.tac5studios.codexspellbrew.item;

import com.tac5studios.codexspellbrew.Tier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/** Item whose name is drawn in its tier colour. */
public class TieredItem extends Item {
    private final Tier tier;

    public TieredItem(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public Tier tier() {
        return tier;
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).withStyle(s -> s.withColor(tier.color()));
    }
}

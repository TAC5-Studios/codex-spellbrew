package com.tac5studios.codexspellbrew.grimoire;

import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** One of the pages torn out of the Grimoire. Nobody can read them until all of them are back. */
@SuppressWarnings("resource") // levels are the game's to close
public class MissingPageItem extends PaperItem {
    public static final int PAGES = 7;

    public MissingPageItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(int page) {
        ItemStack out = new ItemStack(ModItems.MISSING_PAGE.get());
        out.set(ModComponents.PAGE.get(), page);
        return out;
    }

    /** 0 on one without a number. */
    public static int page(ItemStack paper) {
        return paper.getOrDefault(ModComponents.PAGE.get(), 0);
    }

    @Override
    boolean put(ServerPlayer reader, ItemStack paper) {
        int page = page(paper);
        if (page == 0) {
            return false;
        }
        if (!Discoveries.returned(reader, page)) {
            tell(reader, Component.translatable("message.codex_spellbrew.page_known"));
            return false;
        }
        int back = Discoveries.pages(reader).size();
        boolean whole = back >= PAGES;
        tell(reader, whole ? Component.translatable("message.codex_spellbrew.pages_whole") : Component.translatable("message.codex_spellbrew.page_returned", page, back, PAGES));
        reader.level().playSound(null, reader.blockPosition(), whole ? ModSounds.GRIMOIRE_REVEAL.get() : ModSounds.GRIMOIRE_WRITE.get(), SoundSource.PLAYERS, 0.8F, 1);
        return true;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        if (page(stack) > 0) {
            lines.add(Component.translatable(getDescriptionId() + ".number", page(stack), PAGES).withStyle(ChatFormatting.AQUA));
        }
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.BLUE));
    }
}

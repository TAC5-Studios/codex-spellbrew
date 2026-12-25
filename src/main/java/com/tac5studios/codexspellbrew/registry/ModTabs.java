package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.config.BookSettings;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternBlock;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.warp.WarpPadBlock;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.Dragonling;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CodexSpellbrew.MOD_ID);

    /** The warp pads shown in the tab; any other block with a slab or a plate of its own works too. */
    private static final List<Block> PADS = List.of(Blocks.STONE, Blocks.POLISHED_BLACKSTONE, Blocks.COPPER_BLOCK, Blocks.GOLD_BLOCK, Blocks.IRON_BLOCK, Blocks.AMETHYST_BLOCK);

    private static final List<Block> LECTERNS = List.of(Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_BLACKSTONE, Blocks.CUT_COPPER, Blocks.QUARTZ_BLOCK, Blocks.PURPUR_BLOCK);

    @SuppressWarnings("unused") // only registered
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.codex_spellbrew"))
            .icon(() -> new ItemStack(ModItems.DIVINE_SHARD.get()))
            .displayItems((params, out) -> {
                for (Tier tier : ModItems.ESSENCE_TIERS) {
                    out.accept(ModItems.ESSENCE_SHARDS.get(tier).get());
                }
                for (Tier tier : ModItems.ASCENSION_TIERS) {
                    out.accept(ModItems.ASCENSION_SHARDS.get(tier).get());
                }
                out.accept(ModItems.DIVINE_SHARD.get());
                out.accept(ModItems.ESSENCE_OF_MAGIC.get());
                out.accept(ModItems.GUIDE_BOOK.get());
                out.accept(ModItems.GRIMOIRE.get());
                for (int page = 1; page <= MissingPageItem.PAGES; page++) {
                    out.accept(MissingPageItem.of(page));
                }
                for (ArcanePotion potion : ArcanePotion.values()) {
                    out.accept(RecipeItem.of(potion));
                }
                out.accept(ModItems.STAR_SEEKER.get());
                for (Dragon dragon : Dragon.values()) {
                    out.accept(ModItems.DRAGON_WINGS.get(dragon).get());
                }
                for (Dragon dragon : Dragon.values()) {
                    out.accept(Dragonling.egg(dragon));
                }
                out.accept(ModItems.DRAGON_SCALE_TRIM.get());
                out.accept(ModItems.ARCANE_ANVIL.get());
                out.accept(ModItems.ARCANE_TABLE.get());
                out.accept(ModItems.ARCANE_CAULDRON.get());
                for (Block material : PADS) {
                    out.accept(WarpPadBlock.of(material, 1));
                }
                for (Block material : LECTERNS) {
                    out.accept(MaterialLecternBlock.of(material, 1));
                }
                out.accept(ModItems.RUNED_OBSIDIAN.get());
                out.accept(ModItems.RUNE_HEART.get());
                ModItems.HERBS.values().forEach(herb -> out.accept(herb.get()));
                ModItems.SEEDS.values().forEach(seeds -> out.accept(seeds.get()));
                ModItems.POTIONS.values().forEach(potion -> out.accept(potion.get()));
                for (SpellEnchant enchant : SpellEnchant.all()) {
                    for (Tier tier : ModItems.BOOK_TIERS) {
                        if (enchant.hasTier(tier)) {
                            ItemStack book = new ItemStack(ModItems.BOOKS.get(tier).get());
                            book.set(ModComponents.BOOK.get(), new BookData(enchant.id(), enchant.highestLevel(tier), 100, 100, BookSettings.attempts));
                            out.accept(book);
                        }
                    }
                }
            })
            .build());

    private ModTabs() {
    }
}

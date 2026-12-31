package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.Codec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.effect.Loan;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import com.tac5studios.codexspellbrew.magus.Purse;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.StarName;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CodexSpellbrew.MOD_ID);

    /** Percent a shard adds to a book's application or ascension chance. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SUCCESS =
            COMPONENTS.registerComponentType("success", b -> b
                    .persistent(Codec.intRange(0, 100))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The enchant, level and chances of an enchant book. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BookData>> BOOK =
            COMPONENTS.registerComponentType("book", b -> b
                    .persistent(BookData.CODEC)
                    .networkSynchronized(BookData.STREAM_CODEC));

    /** Which tier each Spellbrew enchant on a piece of gear has. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<ResourceLocation, Tier>>> TIERS =
            COMPONENTS.registerComponentType("tiers", b -> b
                    .persistent(Codec.unboundedMap(ResourceLocation.CODEC, Tier.CODEC))
                    .networkSynchronized(ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, Tier.STREAM_CODEC)));

    /** An enchant Spellthief borrowed for this item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Loan>> LOAN =
            COMPONENTS.registerComponentType("loan", b -> b
                    .persistent(Loan.CODEC)
                    .networkSynchronized(Loan.STREAM_CODEC));

    /** Glyphs stored on a Counterglyph shield. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GLYPHS =
            COMPONENTS.registerComponentType("glyphs", b -> b
                    .persistent(Codec.intRange(0, 1000))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** How often Ouroboros brought an item back. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> REBIRTHS =
            COMPONENTS.registerComponentType("rebirths", b -> b
                    .persistent(Codec.intRange(0, Integer.MAX_VALUE))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The block a warp pad or a lectern is made of. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Block>> MATERIAL =
            COMPONENTS.registerComponentType("material", b -> b
                    .persistent(BuiltInRegistries.BLOCK.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.BLOCK)));

    /** Which hiding a Celestial Star came from; only the newest is real. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STAR_STAMP =
            COMPONENTS.registerComponentType("star_stamp", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A potion that never runs out. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ENDLESS =
            COMPONENTS.registerComponentType("endless", b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** A name in flowing colours. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<StarName>> STAR_NAME =
            COMPONENTS.registerComponentType("star_name", b -> b.persistent(StarName.CODEC).networkSynchronized(StarName.STREAM_CODEC));

    /** The potion a satchel is packed for, or a recipe is about. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> BREWS =
            COMPONENTS.registerComponentType("brews", b -> b.persistent(BuiltInRegistries.ITEM.byNameCodec()).networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    /** Which dragon sleeps in an egg. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Dragon>> DRAGON =
            COMPONENTS.registerComponentType("dragon", b -> b.persistent(Dragon.CODEC).networkSynchronized(Dragon.STREAM_CODEC));

    /** A price in the server's own currency. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Purse>> PURSE =
            COMPONENTS.registerComponentType("purse", b -> b.persistent(Purse.CODEC).networkSynchronized(Purse.STREAM_CODEC));

    /** Which of the Grimoire's Missing Pages this is. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PAGE =
            COMPONENTS.registerComponentType("page", b -> b.persistent(Codec.intRange(1, MissingPageItem.PAGES)).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModComponents() {
    }
}

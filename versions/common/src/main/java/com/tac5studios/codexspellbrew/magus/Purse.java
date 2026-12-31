package com.tac5studios.codexspellbrew.magus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.compat.ServerMoney;
import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.network.PriceTags;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Marks a price that is paid in the server's own currency, straight from the buyer's balance. How it reads is up to the server's economy.
 *
 * @param points how much of the price in magus.toml one of the count stands for
 * @param beside whether the trade asks for something else as well
 */
public record Purse(int points, boolean beside) {
    public static final Codec<Purse> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("points").forGetter(Purse::points), Codec.BOOL.fieldOf("beside").forGetter(Purse::beside)).apply(inst, Purse::new));
    public static final StreamCodec<ByteBuf, Purse> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Purse::points, ByteBufCodecs.BOOL, Purse::beside, Purse::new);
    /** The highest count a cost can have. */
    private static final int MOST = 99;

    /** What the economy calls every price in the open trade screen. Only used on the client. */
    private static Map<Integer, Component> tags = Map.of();

    /** Whether the Magus takes the server's currency right now. */
    static boolean inUse() {
        return Features.serverCurrency && ServerMoney.open();
    }

    static ItemCost cost(int price, boolean beside) {
        int points = Math.max(1, (price + MOST - 1) / MOST);
        // The cost of a trade has to be an item. It is the one the economy itself uses for its currency, and it is never drawn.
        return new ItemCost(ServerMoney.icon().getItemHolder(), Math.max(1, Math.round(price / (float) points)), DataComponentPredicate.EMPTY)
                .withComponents(b -> b.expect(ModComponents.PURSE.get(), new Purse(points, beside)).expect(DataComponents.MAX_STACK_SIZE, MOST).expect(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE));
    }

    /** The price as magus.toml counts it, or 0 for anything that isn't a price in the server's currency. */
    private static int points(ItemStack cost) {
        Purse purse = cost.get(ModComponents.PURSE.get());
        return purse == null ? 0 : purse.points * cost.getCount();
    }

    public static boolean asks(@Nullable MerchantOffer offer) {
        return offer != null && offer.getBaseCostA().has(ModComponents.PURSE.get());
    }

    private static long total(MerchantOffer offer) {
        return (long) points(offer.getCostA()) * MagusSettings.worth;
    }

    // Changing over

    /** Turns the prices of a Magus into the currency that is switched on. Everything else about his trades stays. */
    public static void refresh(MerchantOffers offers) {
        boolean money = inUse();
        for (int i = 0; i < offers.size(); i++) {
            MerchantOffer offer = offers.get(i);
            if (asks(offer) != money && MagusTrades.takesCurrency(offer)) {
                Optional<ItemCost> other = offer.getItemCostB().filter(cost -> !cost.item().equals(offer.getItemCostA().item()));
                int price = asks(offer) ? points(offer.getBaseCostA()) : offer.getItemCostA().count() + (other.isPresent() ? 0 : offer.getItemCostB().map(ItemCost::count).orElse(0));
                MagusTrades.Price now = MagusTrades.price(price, other.orElse(null));
                offers.set(i, new MerchantOffer(now.first(), now.second(), offer.getResult().copy(), offer.getUses(), offer.getMaxUses(), offer.getXp(), offer.getPriceMultiplier(), offer.getDemand()));
            }
        }
    }

    // How it reads

    /** Tells the buyer's client what the economy calls these prices. */
    public static void sendTags(ServerPlayer player, MerchantOffers offers) {
        Map<Integer, Component> out = new HashMap<>();
        for (MerchantOffer offer : offers) {
            if (asks(offer)) {
                for (ItemStack cost : new ItemStack[] {offer.getBaseCostA(), offer.getCostA()}) {
                    out.computeIfAbsent(points(cost), points -> ServerMoney.shown((long) points * MagusSettings.worth));
                }
            }
        }
        if (!out.isEmpty()) {
            PacketDistributor.sendToPlayer(player, new PriceTags(out));
        }
    }

    public static void learn(Map<Integer, Component> news) {
        tags = Map.copyOf(news);
    }

    /** The price in the economy's own words, or null for anything else. */
    @Nullable
    public static Component shown(ItemStack cost) {
        int points = points(cost);
        return points == 0 ? null : tags.getOrDefault(points, Component.empty());
    }

    // Paying

    /** Which of the two payment slots holds what else is asked for: 0 or 1, -1 when it isn't there, 2 when nothing is. */
    private static int rest(MerchantOffer offer, ItemStack first, ItemStack second) {
        ItemStack other = offer.getCostB();
        return other.isEmpty() ? 2 : matches(other, second) ? 1 : matches(other, first) ? 0 : -1;
    }

    private static boolean matches(ItemStack asked, ItemStack given) {
        return ItemStack.isSameItem(asked, given) && given.getCount() >= asked.getCount();
    }

    /** Whether this player could take the goods now. */
    public static boolean affords(ServerPlayer player, MerchantOffer offer, ItemStack first, ItemStack second) {
        return !offer.isOutOfStock() && rest(offer, first, second) >= 0 && ServerMoney.has(player, total(offer));
    }

    /** Takes the money out of the balance, and whatever else the trade asks for out of the payment slots. */
    public static boolean charge(ServerPlayer player, MerchantOffer offer, ItemStack first, ItemStack second) {
        if (!affords(player, offer, first, second) || !ServerMoney.take(player, total(offer))) {
            return false;
        }
        int rest = rest(offer, first, second);
        if (rest < 2) {
            (rest == 0 ? first : second).shrink(offer.getCostB().getCount());
        }
        return true;
    }

    /** Says so when somebody picks a trade they can't pay for. */
    public static void complain(ServerPlayer player, MerchantOffer offer) {
        if (!offer.isOutOfStock() && !ServerMoney.has(player, total(offer))) {
            player.displayClientMessage(Component.translatable("message.codex_spellbrew.too_poor", ServerMoney.shown(total(offer))), false);
        }
    }
}

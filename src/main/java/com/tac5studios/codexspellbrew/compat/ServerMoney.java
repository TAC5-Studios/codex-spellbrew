package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.math.BigInteger;
import java.util.Optional;
import java.util.UUID;

/** The server's own money through Elements: Vault, when it is there. All amounts are in whole units of the main currency. */
public final class ServerMoney {
    private static final String VAULT = "elements_vault";
    private static final String API = "com.tac5studios.elementsvault.";

    private record Bank(Object service, Class<?> api, Object currency, Class<?> currencyType, Class<?> moneyType) {
        static Bank open(Object service) throws ReflectiveOperationException {
            Class<?> api = Class.forName(API + "EconomyService");
            return new Bank(service, api, api.getMethod("primaryCurrency").invoke(service), Class.forName(API + "Currency"), Class.forName(API + "Money"));
        }

        BigInteger smallest(long amount) throws ReflectiveOperationException {
            return BigInteger.valueOf(amount).multiply(BigInteger.TEN.pow(Math.max(0, (int) currencyType.getMethod("decimals").invoke(currency))));
        }

        /** deposit or withdraw. */
        boolean move(String way, ServerPlayer player, long amount) throws ReflectiveOperationException {
            Class<?> causeType = Class.forName(API + "Cause");
            Object money = moneyType.getConstructor(currencyType, BigInteger.class).newInstance(currency, smallest(amount));
            Method method = api.getMethod(way, UUID.class, moneyType, causeType);
            Object result = method.invoke(service, player.getUUID(), money, causeType.getMethod("plugin", String.class).invoke(null, CodexSpellbrew.MOD_ID));
            return (boolean) result.getClass().getMethod("success").invoke(result);
        }

        BigInteger balance(ServerPlayer player) throws ReflectiveOperationException {
            return (BigInteger) moneyType.getMethod("amount").invoke(api.getMethod("balance", UUID.class, currencyType).invoke(service, player.getUUID(), currency));
        }
    }

    /** Whether an economy is running. */
    public static boolean open() {
        return service() != null;
    }

    @Nullable
    private static Object service() {
        if (!ModList.get().isLoaded(VAULT)) {
            return null;
        }
        try {
            return ((Optional<?>) Class.forName(API + "EconomyAPI").getMethod("get").invoke(null)).orElse(null);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Nullable
    private static Bank bank() throws ReflectiveOperationException {
        Object service = service();
        return service == null ? null : Bank.open(service);
    }

    /** An amount the way the economy writes it. */
    public static Component shown(long amount) {
        try {
            Bank bank = bank();
            return bank == null ? Component.empty() : (Component) bank.currencyType.getMethod("format", BigInteger.class).invoke(bank.currency, bank.smallest(amount));
        } catch (ReflectiveOperationException | ClassCastException e) {
            return failed(e, Component.empty());
        }
    }

    /** The item the economy uses for its currency. */
    public static ItemStack icon() {
        try {
            Bank bank = bank();
            ItemStack icon = bank == null ? ItemStack.EMPTY : (ItemStack) bank.currencyType.getMethod("icon").invoke(bank.currency);
            return icon == null || icon.isEmpty() ? new ItemStack(Items.EMERALD) : icon;
        } catch (ReflectiveOperationException | ClassCastException e) {
            return failed(e, new ItemStack(Items.EMERALD));
        }
    }

    public static boolean has(ServerPlayer player, long amount) {
        try {
            Bank bank = bank();
            return bank != null && bank.balance(player).compareTo(bank.smallest(amount)) >= 0;
        } catch (ReflectiveOperationException | ClassCastException e) {
            return failed(e, false);
        }
    }

    public static boolean pay(ServerPlayer player, long amount) {
        return move("deposit", player, amount);
    }

    public static boolean take(ServerPlayer player, long amount) {
        return move("withdraw", player, amount);
    }

    private static boolean move(String way, ServerPlayer player, long amount) {
        try {
            Bank bank = bank();
            return bank != null && bank.move(way, player, amount);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return failed(e, false);
        }
    }

    private static <T> T failed(Exception e, T instead) {
        CodexSpellbrew.LOGGER.warn("Couldn't use Elements: Vault", e);
        return instead;
    }

    private ServerMoney() {
    }
}

package com.tac5studios.codexspellbrew.anvil;

import com.tac5studios.codexspellbrew.effect.Milestones;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.GearType;
import com.tac5studios.codexspellbrew.config.BookSettings;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModMenus;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

/** Gear, book and Essence of Magic. Applying changes the gear where it lies; a failed try only costs the Essence and one attempt. The result falls when the ritual ends. */
@SuppressWarnings("resource") // levels are the game's to close
public class ArcaneAnvilMenu extends AbstractContainerMenu {
    public static final int BOOK = 0;
    public static final int GEAR = 1;
    public static final int ESSENCE = 2;
    private static final int INPUTS = 3;
    private static final int APPLY = 0;

    public static final int SUCCESS = 1;
    public static final int FAILED = 2;
    public static final int DESTROYED = 3;

    private static final int TRIES = 0;
    private static final int OUTCOME = 1;
    private static final int CASTING = 2;
    private static final int APPLIED_TIER = 3;
    private static final int LIMITS = 4;

    private final ContainerLevelAccess access;
    private final Player player;
    private final Container inputs = new SimpleContainer(INPUTS);
    // Tries so far, what the last one did, the running ritual's length, the last book's tier, then the per-tier limits so the screen shows the server's rules.
    private final ContainerData data = new SimpleContainerData(LIMITS + Tier.values().length);

    private long castEnd;

    /** Client side. */
    public ArcaneAnvilMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ArcaneAnvilMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.ARCANE_ANVIL.get(), id);
        this.access = access;
        this.player = inventory.player;
        for (int i = 0; i < BookSettings.limits.length; i++) {
            data.set(LIMITS + i, BookSettings.limits[i]);
        }
        addSlot(input(BOOK, 26, 1, stack -> stack.getItem() instanceof BookItem));
        addSlot(input(GEAR, 90, 1, stack -> !(stack.getItem() instanceof BookItem) && GearType.isGear(stack)));
        addSlot(input(ESSENCE, 154, 64, stack -> stack.is(ModItems.ESSENCE_OF_MAGIC.get())));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 18 + col * 18, 135 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 18 + col * 18, 193));
        }
        addDataSlots(data);
    }

    private Slot input(int index, int x, int max, Predicate<ItemStack> allowed) {
        return new Slot(inputs, index, x, 54) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return !casting() && allowed.test(stack);
            }

            @Override
            public boolean mayPickup(@NotNull Player player) {
                return !casting();
            }

            @Override
            public int getMaxStackSize() {
                return max;
            }
        };
    }

    public int tries() {
        return data.get(TRIES);
    }

    public int outcome() {
        return data.get(OUTCOME);
    }

    public ItemStack input(int slot) {
        return inputs.getItem(slot);
    }

    /** The book in its slot, or null while the slot is empty or the book is still blank. */
    public BookData book() {
        return inputs.getItem(BOOK).get(ModComponents.BOOK.get());
    }

    /** Creative players don't pay. */
    public boolean freeEssence() {
        return player.hasInfiniteMaterials();
    }

    public boolean hasEssence() {
        return freeEssence() || !inputs.getItem(ESSENCE).isEmpty();
    }

    /** Null until both the gear and the book are in. */
    public GearEnchants.Check check() {
        ItemStack gear = inputs.getItem(GEAR);
        ItemStack book = inputs.getItem(BOOK);
        if (gear.isEmpty() || !(book.getItem() instanceof BookItem item)) {
            return null;
        }
        int[] limits = new int[Tier.values().length];
        for (int i = 0; i < limits.length; i++) {
            limits[i] = data.get(LIMITS + i);
        }
        return GearEnchants.check(player.registryAccess(), gear, book, item.tier(), limits);
    }

    /** True from pressing Apply until the result falls. */
    public boolean casting() {
        return data.get(CASTING) > 0;
    }

    /** How long the running ritual takes, in ticks. */
    public int castTicks() {
        return data.get(CASTING);
    }

    /** The tier of the book that was applied last. */
    public Tier appliedTier() {
        return Tier.values()[data.get(APPLIED_TIER)];
    }

    private boolean canApply() {
        GearEnchants.Check check = check();
        return check != null && check.ok() && book() != null && hasEssence();
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int button) {
        if (button != APPLY || player.level().isClientSide() || casting() || !canApply()) {
            return false;
        }
        if (BookSettings.ritualTicks == 0) {
            finish();
        } else {
            castEnd = player.level().getGameTime() + BookSettings.ritualTicks;
            data.set(CASTING, BookSettings.ritualTicks);
            // The riser is 50 ticks long; a longer or shorter ritual plays it slower or faster.
            sound(ModSounds.ANVIL_CHARGE.get(), Mth.clamp(50F / BookSettings.ritualTicks, 0.5F, 2F));
        }
        broadcastChanges();
        return true;
    }

    @Override
    public void broadcastChanges() {
        if (casting() && player.level().getGameTime() >= castEnd) {
            data.set(CASTING, 0);
            if (canApply()) {
                finish();
            }
        }
        super.broadcastChanges();
    }

    private void finish() {
        ItemStack bookStack = inputs.getItem(BOOK);
        BookData book = book();
        Tier tier = ((BookItem) bookStack.getItem()).tier();
        ItemStack result = check().result();
        if (!freeEssence()) {
            inputs.removeItem(ESSENCE, 1);
        }
        int outcome;
        if (tier == Tier.GOD || player.getRandom().nextInt(100) < book.application()) {
            outcome = SUCCESS;
            inputs.setItem(GEAR, result);
            inputs.setItem(BOOK, ItemStack.EMPTY);
            sound(ModSounds.ANVIL_SUCCESS.get(tier).get(), 1F);
            Milestones.reach(player, Milestones.APPLIED);
            if (tier == Tier.GOD) {
                Milestones.reach(player, Milestones.DIVINE);
            }
        } else if (book.attempts() > 1) {
            outcome = FAILED;
            ItemStack used = bookStack.copy();
            used.set(ModComponents.BOOK.get(), book.withAttempts(book.attempts() - 1));
            inputs.setItem(BOOK, used);
            sound(ModSounds.ANVIL_FAIL.get(), 1F);
        } else {
            outcome = DESTROYED;
            inputs.setItem(BOOK, ItemStack.EMPTY);
            sound(ModSounds.ANVIL_DESTROYED.get(), 1F);
        }
        data.set(APPLIED_TIER, tier.ordinal());
        data.set(OUTCOME, outcome);
        data.set(TRIES, (data.get(TRIES) + 1) & 0x7FFF);
    }

    private void sound(SoundEvent sound, float pitch) {
        if (BookSettings.volume > 0) {
            access.execute((level, pos) -> level.playSound(null, pos, sound, SoundSource.BLOCKS, BookSettings.volume / 100F, pitch));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int hotbar = slots.size() - 9;
        // Nothing moves in or out of the circle while a ritual runs.
        if (casting() && index < INPUTS) {
            return ItemStack.EMPTY;
        }
        if (index < INPUTS) {
            if (!moveItemStackTo(stack, INPUTS, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (casting() || !moveItemStackTo(stack, 0, INPUTS, false)) {
            boolean moved = index < hotbar
                    ? moveItemStackTo(stack, hotbar, slots.size(), false)
                    : moveItemStackTo(stack, INPUTS, hotbar, false);
            if (!moved) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, inputs));
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(access, player, ModBlocks.ARCANE_ANVIL.get());
    }
}

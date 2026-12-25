package com.tac5studios.codexspellbrew.table;

import com.tac5studios.codexspellbrew.effect.Milestones;
import com.tac5studios.codexspellbrew.config.BookSettings;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.item.ShardItem;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModMenus;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.Holder;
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

/** One book and the shards that go into it. The book is changed where it lies when the light settles. */
@SuppressWarnings("resource") // levels are the game's to close
public class ArcaneTableMenu extends AbstractContainerMenu {
    public static final int BOOK = 0;
    public static final int SHARD = 1;
    private static final int INPUTS = 2;
    private static final int USE_SHARD = 0;

    public static final int INFUSED = 1;
    public static final int TIER_UP = 2;
    public static final int LEVEL_UP = 3;
    public static final int FAILED = 4;

    /** A level step runs this much faster than a tier step, look and sound. */
    public static final float LEVEL_PITCH = 1.15F;

    private static final int TRIES = 0;
    private static final int OUTCOME = 1;
    private static final int CASTING = 2;

    private final ContainerLevelAccess access;
    private final Player player;
    private final Container inputs = new SimpleContainer(INPUTS);
    // Tries so far, what the last one did, the running ritual's length.
    private final ContainerData data = new SimpleContainerData(3);
    private long castEnd;

    /** Client side. */
    public ArcaneTableMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ArcaneTableMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.ARCANE_TABLE.get(), id);
        this.access = access;
        this.player = inventory.player;
        addSlot(input(BOOK, 44, 1, stack -> stack.getItem() instanceof BookItem));
        addSlot(input(SHARD, 92, 64, stack -> stack.getItem() instanceof ShardItem shard && shard.kind() != ShardItem.Kind.DIVINE));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 44 + col * 18, 129 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 44 + col * 18, 187));
        }
        addDataSlots(data);
    }

    private Slot input(int index, int y, int max, Predicate<ItemStack> allowed) {
        return new Slot(inputs, index, 58, y) {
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

    public ItemStack input(int slot) {
        return inputs.getItem(slot);
    }

    public int tries() {
        return data.get(TRIES);
    }

    public int outcome() {
        return data.get(OUTCOME);
    }

    public boolean casting() {
        return data.get(CASTING) > 0;
    }

    /** How long the running ritual takes, in ticks. */
    public int castTicks() {
        return data.get(CASTING);
    }

    /** Null until both the book and the shard are in. */
    public BookUpgrade upgrade() {
        return BookUpgrade.of(inputs.getItem(BOOK), inputs.getItem(SHARD));
    }

    private boolean ready() {
        BookUpgrade upgrade = upgrade();
        return upgrade != null && upgrade.ok();
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int button) {
        if (button != USE_SHARD || player.level().isClientSide() || casting()) {
            return false;
        }
        rollShard();
        if (!ready()) {
            return false;
        }
        if (BookSettings.tableTicks == 0) {
            finish();
        } else {
            castEnd = player.level().getGameTime() + BookSettings.tableTicks;
            data.set(CASTING, BookSettings.tableTicks);
            // The sound is 36 ticks long.
            sound(ModSounds.TABLE_CHANNEL.get(), Mth.clamp(36F / BookSettings.tableTicks, 0.5F, 2F));
        }
        broadcastChanges();
        return true;
    }

    // Shards from commands or loot tables without a value get theirs before they are used.
    private void rollShard() {
        ItemStack shard = inputs.getItem(SHARD);
        if (shard.getItem() instanceof ShardItem item && !shard.has(ModComponents.SUCCESS.get())) {
            ShardRoller.rollSuccess(shard, item.kind(), player.getRandom());
        }
    }

    @Override
    public void broadcastChanges() {
        if (casting() && player.level().getGameTime() >= castEnd) {
            data.set(CASTING, 0);
            if (ready()) {
                finish();
            }
        }
        super.broadcastChanges();
    }

    private void finish() {
        BookUpgrade upgrade = upgrade();
        inputs.removeItem(SHARD, 1);
        int outcome;
        if (player.getRandom().nextInt(100) < upgrade.chance()) {
            inputs.setItem(BOOK, upgrade.result());
            outcome = switch (upgrade.kind()) {
                case TIER -> TIER_UP;
                case LEVEL -> LEVEL_UP;
                default -> INFUSED;
            };
            celebrate(outcome);
            if (outcome == TIER_UP) {
                Milestones.reach(player, Milestones.ASCENDED);
            }
        } else {
            outcome = FAILED;
            sound(ModSounds.TABLE_FAIL.get(), 1F);
        }
        data.set(OUTCOME, outcome);
        data.set(TRIES, (data.get(TRIES) + 1) & 0x7FFF);
    }

    /** A new tier gets its full sound, a new level a quicker and quieter one. */
    private void celebrate(int outcome) {
        Holder<SoundEvent> ascend = inputs.getItem(BOOK).getItem() instanceof BookItem book ? ModSounds.TABLE_ASCEND.get(book.tier()) : null;
        if (outcome == INFUSED || ascend == null) {
            sound(ModSounds.TABLE_INFUSE.get(), 1F);
        } else if (outcome == TIER_UP) {
            sound(ascend.value(), 1F);
        } else {
            sound(ascend.value(), LEVEL_PITCH, 0.7F);
        }
    }

    private void sound(SoundEvent sound, float pitch) {
        sound(sound, pitch, 1F);
    }

    private void sound(SoundEvent sound, float pitch, float volume) {
        if (BookSettings.tableVolume > 0) {
            access.execute((level, pos) -> level.playSound(null, pos, sound, SoundSource.BLOCKS, volume * BookSettings.tableVolume / 100F, pitch));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || casting() && index < INPUTS) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int hotbar = slots.size() - 9;
        boolean moved;
        if (index < INPUTS) {
            moved = moveItemStackTo(stack, INPUTS, slots.size(), true);
        } else {
            moved = !casting() && moveItemStackTo(stack, 0, INPUTS, false)
                    || (index < hotbar ? moveItemStackTo(stack, hotbar, slots.size(), false) : moveItemStackTo(stack, INPUTS, hotbar, false));
        }
        if (!moved) {
            return ItemStack.EMPTY;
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
        return stillValid(access, player, ModBlocks.ARCANE_TABLE.get());
    }
}

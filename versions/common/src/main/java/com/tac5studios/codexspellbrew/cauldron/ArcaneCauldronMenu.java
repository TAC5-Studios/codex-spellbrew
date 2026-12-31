package com.tac5studios.codexspellbrew.cauldron;

import java.util.List;
import com.tac5studios.codexspellbrew.network.RecipePages;
import com.tac5studios.codexspellbrew.effect.Milestones;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.PotionSettings;
import com.tac5studios.codexspellbrew.effect.ToolSpells;
import com.tac5studios.codexspellbrew.item.TieredItem;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import com.tac5studios.codexspellbrew.registry.ModMenus;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.item.crafting.CraftingInput;
import org.jetbrains.annotations.NotNull;

/** Nine sockets around the brew, one item each, and the finished potion in the middle. */
@SuppressWarnings("resource") // levels are the game's to close
public class ArcaneCauldronMenu extends AbstractContainerMenu {
    public static final int INPUTS = BrewingRecipe.SIZE;
    public static final int RESULT = INPUTS;
    private static final int OWN_SLOTS = INPUTS + 1;
    private static final int BREW = 0;

    // The ring of sockets on the panel.
    public static final int CENTER_X = 108;
    public static final int CENTER_Y = 64;
    private static final double RING_X = 84;
    private static final double RING_Y = 46;

    private static final int BREWS = 0;
    private static final int CASTING = 1;

    private final ContainerLevelAccess access;
    private final Player player;
    private final Container inputs = new SimpleContainer(INPUTS);
    private final Container result = new SimpleContainer(1);
    // Brews so far, the running brew's length.
    private final ContainerData data = new SimpleContainerData(2);
    private long castEnd;

    /** Client side. */
    public ArcaneCauldronMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public ArcaneCauldronMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.ARCANE_CAULDRON.get(), id);
        this.access = access;
        this.player = inventory.player;
        for (int i = 0; i < INPUTS; i++) {
            addSlot(new Slot(inputs, i, socketX(i) - 8, socketY(i) - 8) {
                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return !casting();
                }

                @Override
                public boolean mayPickup(@NotNull Player player) {
                    return !casting();
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addSlot(new Slot(result, 0, CENTER_X - 8, CENTER_Y - 6) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 27 + col * 18, 145 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 27 + col * 18, 203));
        }
        addDataSlots(data);
    }

    /** Middle of a socket on the panel; the first one is at the top, the rest follow clockwise. */
    public static int socketX(int i) {
        return (int) Math.round(CENTER_X + RING_X * Math.cos(Math.toRadians(40 * i - 90)));
    }

    public static int socketY(int i) {
        return (int) Math.round(CENTER_Y + RING_Y * Math.sin(Math.toRadians(40 * i - 90)));
    }

    public ItemStack input(int slot) {
        return inputs.getItem(slot);
    }

    public ItemStack result() {
        return result.getItem(0);
    }

    public int filled() {
        int n = 0;
        for (int i = 0; i < INPUTS; i++) {
            if (!inputs.getItem(i).isEmpty()) {
                n++;
            }
        }
        return n;
    }

    public int brews() {
        return data.get(BREWS);
    }

    public boolean casting() {
        return data.get(CASTING) > 0;
    }

    /** How long the running brew takes, in ticks. */
    public int castTicks() {
        return data.get(CASTING);
    }

    /** What the nine ingredients make, or null. */
    public BrewingRecipe recipe() {
        if (filled() < INPUTS) {
            return null;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(INPUTS, ItemStack.EMPTY);
        for (int i = 0; i < INPUTS; i++) {
            items.set(i, inputs.getItem(i));
        }
        List<BrewingRecipe> known = player.level() instanceof ServerLevel server ? RecipePages.brews(server.getServer()) : RecipePages.known().brews();
        CraftingInput input = CraftingInput.of(3, 3, items);
        return known.stream().filter(recipe -> recipe.matches(input, player.level())).findFirst().orElse(null);
    }

    public static Tier tierOf(ItemStack potion) {
        return potion.getItem() instanceof TieredItem item ? item.tier() : Tier.EPIC;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int button) {
        if (button != BREW || player.level().isClientSide() || casting() || !result().isEmpty() || recipe() == null) {
            return false;
        }
        if (PotionSettings.brewTicks == 0) {
            finish();
        } else {
            castEnd = player.level().getGameTime() + PotionSettings.brewTicks;
            data.set(CASTING, PotionSettings.brewTicks);
            // The sound is 60 ticks long.
            sound(ModSounds.CAULDRON_BREW.get(), Mth.clamp(60F / PotionSettings.brewTicks, 0.5F, 2F));
        }
        broadcastChanges();
        return true;
    }

    @Override
    public void broadcastChanges() {
        if (casting() && player.level().getGameTime() >= castEnd) {
            data.set(CASTING, 0);
            finish();
        }
        super.broadcastChanges();
    }

    private void finish() {
        // Looked up again: a datapack reload can change recipes while the brew runs.
        BrewingRecipe recipe = recipe();
        if (recipe == null) {
            return;
        }
        ItemStack potion = recipe.result().copy();
        Milestones.reach(player, Milestones.BREWED);
        for (int i = 0; i < INPUTS; i++) {
            // Honey and dragon's breath leave their bottle behind.
            inputs.setItem(i, inputs.getItem(i).getCraftingRemainder());
        }
        result.setItem(0, potion);
        sound(ModSounds.CAULDRON_DONE.getOrDefault(tierOf(potion), ModSounds.CAULDRON_DONE.get(Tier.EPIC)).get(), 1F);
        data.set(BREWS, (data.get(BREWS) + 1) & 0x7FFF);
        access.execute((level, pos) -> {
            if (level instanceof ServerLevel server) {
                ToolSpells.brewed(server, pos, player, potion);
            }
        });
    }

    private void sound(SoundEvent sound, float pitch) {
        if (PotionSettings.volume > 0) {
            access.execute((level, pos) -> level.playSound(null, pos, sound, SoundSource.BLOCKS, PotionSettings.volume / 100F, pitch));
        }
    }

    /** From the inventory, every shift-click drops one item into the next empty socket. */
    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (index >= OWN_SLOTS) {
            for (int i = 0; i < INPUTS; i++) {
                if (!slots.get(i).hasItem() && slots.get(i).mayPlace(stack)) {
                    slots.get(i).setByPlayer(stack.split(1));
                    slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
                    return ItemStack.EMPTY;
                }
            }
            return ItemStack.EMPTY;
        }
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, OWN_SLOTS, slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        slot.onTake(player, before);
        return before;
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        access.execute((level, pos) -> {
            clearContainer(player, inputs);
            clearContainer(player, result);
        });
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(access, player, ModBlocks.ARCANE_CAULDRON.get());
    }
}

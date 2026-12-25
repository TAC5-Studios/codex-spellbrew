package com.tac5studios.codexspellbrew.grimoire;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.item.GrimoireItem;
import com.tac5studios.codexspellbrew.item.GuideBookItem;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** The Grimoire and the guide book on lecterns, and what every book looks like lying open. */
public final class GrimoireLectern {
    public static boolean isOne(ItemStack stack) {
        return stack.is(ModItems.GRIMOIRE.get()) || stack.is(ModItems.GUIDE_BOOK.get());
    }

    /** The rarity of an enchant book; null for any other book. */
    public static @Nullable Tier tier(ItemStack stack) {
        return stack.getItem() instanceof BookItem book ? book.tier() : null;
    }

    /** The cover it shows on a lectern; null for the game's own. */
    public static @Nullable ResourceLocation cover(ItemStack stack) {
        Tier tier = tier(stack);
        String name = tier != null ? "enchant_book_" + tier.id() : stack.is(ModItems.GRIMOIRE.get()) ? "grimoire_book" : stack.is(ModItems.GUIDE_BOOK.get()) ? "guide_book" : null;
        return name == null ? null : ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/" + name + ".png");
    }

    /** Everyone reads their own discoveries in a Grimoire on a lectern. Runs on both sides: the guide needs no server. */
    public static void readOnLectern(Player player, ItemStack book) {
        if (book.is(ModItems.GUIDE_BOOK.get())) {
            GuideBookItem.read(player);
        } else if (player instanceof ServerPlayer reader) {
            if (MagusSettings.lecternTeaches || Discoveries.hasRead(reader)) {
                GrimoireItem.read(reader);
            } else {
                reader.displayClientMessage(Component.translatable("message.codex_spellbrew.grimoire_closed").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    /** The game's own lectern. */
    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LecternBlock) || !state.getValue(LecternBlock.HAS_BOOK) || !(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern) || !isOne(lectern.getBook())) {
            return;
        }
        Player player = event.getEntity();
        boolean take = player.isSecondaryUseActive();
        // Sneaking with something in hand is for placing blocks against it.
        if (take && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) || player.isSpectator()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!take) {
            readOnLectern(player, lectern.getBook());
        } else if (player instanceof ServerPlayer reader && reader.mayBuild() && level.mayInteract(reader, pos)) {
            ItemStack book = lectern.getBook().copy();
            lectern.setBook(ItemStack.EMPTY);
            LecternBlock.resetBookState(reader, level, pos, state, false);
            ItemHandlerHelper.giveItemToPlayer(reader, book);
        }
    }
}

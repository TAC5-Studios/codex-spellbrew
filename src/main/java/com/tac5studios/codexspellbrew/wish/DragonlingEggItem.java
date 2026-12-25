package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** The egg a dragonling hatches from, and goes back into when its owner wants it to. */
public class DragonlingEggItem extends Item {
    public DragonlingEggItem(Properties properties) {
        super(properties);
    }

    /** The shell in the dragon's colour, the spots in its second one. */
    public static int tint(ItemStack stack, int layer) {
        Dragon dragon = stack.getOrDefault(ModComponents.DRAGON.get(), Dragon.OUROBOROS);
        return 0xFF000000 | (layer == 0 ? dragon.color() : layer == 1 ? dragon.accent() : 0xFFFFFF);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            Vec3 at = Vec3.atBottomCenterOf(context.getClickedPos().relative(context.getClickedFace()));
            ItemStack egg = context.getItemInHand();
            Dragonling.hatch(player, egg, at);
            egg.consume(1, player);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        Dragon dragon = stack.get(ModComponents.DRAGON.get());
        if (dragon != null) {
            lines.add(dragon.title().withStyle(s -> s.withColor(dragon.color())));
        }
        lines.add(Component.translatable("item.codex_spellbrew.dragonling_egg.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("item.codex_spellbrew.dragonling_egg.hatch").withStyle(ChatFormatting.GRAY));
    }
}

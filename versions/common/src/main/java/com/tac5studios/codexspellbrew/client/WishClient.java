package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.Draw;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.ToServer;
import com.tac5studios.codexspellbrew.network.WishSpoken;
import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Shoulders;
import com.tac5studios.codexspellbrew.wish.Wings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** The small things around the wishes: getting back to the talk, and the way into the Deep Pockets. */
public final class WishClient {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/aurelios.png");
    private static final int BUTTON_U = 366;
    /** Two next to the recipe book, one over the crafting result. */
    private static final int[][] SPOTS = {{128, 61}, {149, 61}, {150, 6}};

    /** Using nothing, or the empty air, speaks to him again. */
    @SubscribeEvent
    public void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        HitResult hit = Minecraft.getInstance().hitResult;
        if (event.isUseItem() && WishScreen.waits() && (hit == null || hit.getType() == HitResult.Type.MISS)) {
            WishScreen.open();
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public void onGui(RenderGuiEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (WishScreen.waits() && !game.options.hideGui) {
            GuiGraphics g = event.getGuiGraphics();
            Draw.centered(g, game.font, Component.translatable("talk.codex_spellbrew.hint", game.options.keyUse.getTranslatedKeyMessage()), g.guiWidth() / 2, g.guiHeight() - 72, 0x9FE8FF);
        }
    }

    @SubscribeEvent
    public void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        WishScreen.forget();
    }

    @SubscribeEvent
    public void onScreen(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen screen && screen.getMinecraft().player != null) {
            Player player = screen.getMinecraft().player;
            List<SmallButton> buttons = new ArrayList<>();
            if (Blessings.has(player, Wish.DEEP_POCKETS)) {
                buttons.add(new SmallButton(screen, SPOTS[buttons.size()], 0, "container.codex_spellbrew.deep_pockets", WishSpoken.POCKETS, () -> true));
            }
            if (Wings.on(player) != null) {
                buttons.add(new SmallButton(screen, SPOTS[buttons.size()], 1, "container.codex_spellbrew.wings_off", WishSpoken.WINGS_OFF, () -> Wings.on(player) != null));
            }
            if (Shoulders.any(player)) {
                buttons.add(new SmallButton(screen, SPOTS[buttons.size()], 2, "container.codex_spellbrew.pet_down", WishSpoken.PET_DOWN, () -> Shoulders.any(player)));
            }
            buttons.forEach(event::addListener);
        }
    }

    /** Sits next to the recipe book in the inventory. */
    private static final class SmallButton extends Button {
        private final InventoryScreen screen;
        private final int right;
        private final int picture;
        private final BooleanSupplier needed;

        SmallButton(InventoryScreen screen, int[] spot, int picture, String name, String says, BooleanSupplier needed) {
            super(screen.getGuiLeft() + spot[0], screen.getGuiTop() + spot[1], 20, 18, Component.translatable(name), button -> ToServer.send(WishSpoken.only(says)), DEFAULT_NARRATION);
            this.screen = screen;
            right = spot[0];
            this.picture = BUTTON_U + picture * 20;
            this.needed = needed;
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            // The recipe book pushes the inventory aside.
            setX(screen.getGuiLeft() + right);
            active = needed.getAsBoolean();
            if (active) {
                Draw.blit(g, TEXTURE, getX(), getY(), picture, isHoveredOrFocused() ? 20 : 0, 20, 18, 512, 256);
            } else {
                visible = false;
                setTooltip(null);
            }
        }
    }
}

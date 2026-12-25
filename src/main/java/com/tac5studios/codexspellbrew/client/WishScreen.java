package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.network.WishAnswer;
import com.tac5studios.codexspellbrew.network.WishOffer;
import com.tac5studios.codexspellbrew.network.WishSpoken;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import com.tac5studios.codexspellbrew.wish.StarName;
import com.tac5studios.codexspellbrew.wish.Wish;
import com.tac5studios.codexspellbrew.wish.WishFits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The talk with Aurelios: what was said on top, what there is to say below. He stays in view above it. */
public final class WishScreen extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/aurelios.png");
    private static final int SHEET_WIDTH = 512;
    private static final int SHEET_HEIGHT = 256;
    private static final int WIDTH = 340;
    private static final int HEIGHT = 212;
    private static final int LOG_X = 16;
    private static final int LOG_Y = 25;
    private static final int LOG_WIDTH = WIDTH - 40;
    private static final int LOG_LINES = 8;
    private static final int LINE = 10;
    private static final int PART_Y = 113;
    private static final int ROW_X = 14;
    private static final int ROW_WIDTH = 312;
    private static final int ROW = 18;
    private static final int ROW_V = 214;
    private static final int SLOT = 18;
    private static final int SLOT_U = 344;
    private static final int GRID_X = 70;
    private static final int LETTERS_PER_TICK = 2;
    /** Ticks his last words stay up once they are written; long ones stay longer. */
    private static final int CLOSES_AFTER = 50;
    private static final int TELLS_EVERY = 3000;
    private static final double TICKS_PER_LETTER = 1.5;
    private static final int LIGHT = 0xE4ECFF;
    private static final int SOFT = 0x8E9BD0;
    private static final int AQUA = 0x7FEFFF;
    private static final int GOLD = 0xFFD27A;
    private static final int[] COLORS = {0xFF3B4E, 0xFF8A2B, 0xFFC64A, 0xFFE96A, 0xB6F04A, 0x46E07A, 0x4AF0C0, 0x7FF0FF, 0x3FA2FF, 0x5B58F0, 0x9A5CFF, 0xD06CFF, 0xFF7AD0, 0xFFB3C6, 0xFFFFFF, 0x9AA4C0};
    private static final int SWATCH = 14;
    private static final Component FAREWELL = Component.translatable("talk.codex_spellbrew.leave");
    private static final int[] SLOT_ORDER = {9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 0, 1, 2, 3, 4, 5, 6, 7, 8, 39, 38, 37, 36, 40};
    private static final int GRID = 36;
    private static final List<String> QUESTIONS = List.of("who", "why", "price", "stars");

    private enum Stage { TALK, WISHES, SURE, ITEM, NAME, COLOR, WAITING, LEAVING, GRANTED, DONE }

    private record Said(boolean his, String text) {
    }

    /** The talk that is still open, also while the screen is closed. */
    @Nullable
    private static WishScreen talk;

    private final int number;
    private final List<Wish> wishes;
    private final List<Said> log = new ArrayList<>();
    private final List<String> asked = new ArrayList<>();
    private Stage stage = Stage.TALK;
    /** Where the talk was when the player reached for the farewell. */
    private Stage before = Stage.TALK;
    private Wish picked;
    private int slot = -1;
    private int color = 2;
    private int other = 7;
    private EditBox name;
    private int left;
    private int top;
    /** How much of the newest line is written. */
    private int written;
    private int scrolled;
    private int done;
    /** When the server last heard that somebody is here. */
    private long told;

    private WishScreen(int number, List<Wish> wishes) {
        super(Component.translatable("title.codex_spellbrew.aurelios"));
        this.number = number;
        this.wishes = wishes;
        if (wishes.isEmpty()) {
            stage = Stage.GRANTED;
            he("still_here");
        } else {
            he("greeting." + Math.floorMod(number, 3));
        }
    }

    // From the server

    public static void offered(WishOffer offer) {
        Minecraft game = Minecraft.getInstance();
        if (offer.wishes().isEmpty()) {
            if (talk != null && game.screen == talk && talk.stage != Stage.DONE) {
                talk.onClose();
            }
            talk = null;
            return;
        }
        if (talk != null && talk.number == offer.number()) {
            return;
        }
        talk = new WishScreen(offer.number(), offer.wishes().stream().map(Wish::byId).filter(Objects::nonNull).toList());
        if (game.screen == null) {
            game.setScreen(talk);
        }
    }

    public static void answered(WishAnswer answer) {
        if (talk == null) {
            return;
        }
        talk.say(true, answer.says().getString());
        if (answer.granted()) {
            talk.stage = Stage.GRANTED;
        } else {
            talk.stage = Stage.WISHES;
        }
    }

    /** Whether he is waiting for an answer and nobody is looking at the talk. */
    static boolean waits() {
        return talk != null && talk.stage != Stage.DONE && Minecraft.getInstance().screen == null;
    }

    static void open() {
        if (talk != null) {
            Minecraft.getInstance().setScreen(talk);
        }
    }

    static void forget() {
        talk = null;
    }

    // The talk

    private void he(String line) {
        say(true, I18n.get("talk.codex_spellbrew." + line, me()));
    }

    private void say(boolean his, String text) {
        log.add(new Said(his, text));
        written = his ? 0 : text.length();
        scrolled = 0;
        if (his) {
            play(ModSounds.AURELIOS_SPEAK.get(), 0.92F + 0.12F * (float) Math.random(), 0.9F);
        }
    }

    private static String me() {
        Minecraft game = Minecraft.getInstance();
        return game.player == null ? "" : game.player.getGameProfile().getName();
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static String wishKey(Wish wish) {
        return "wish.codex_spellbrew." + wish.id();
    }

    /** What the player can say right now, by its key. */
    private List<String> choices() {
        List<String> out = new ArrayList<>();
        switch (stage) {
            case TALK -> {
                for (String question : QUESTIONS) {
                    if (!asked.contains(question)) {
                        out.add(question);
                    }
                }
                out.add("wish");
            }
            case SURE -> {
                out.add("sure");
                out.add("rethink");
            }
            case NAME, COLOR -> {
                if (stage == Stage.COLOR || name != null && !name.getValue().isBlank()) {
                    out.add("so_be_it");
                }
                out.add("rethink");
            }
            case ITEM -> out.add("rethink");
            case LEAVING -> {
                out.add("farewell");
                out.add("stay");
            }
            case GRANTED -> out.add("go_well");
            default -> {
            }
        }
        return out;
    }

    private void choose(String choice) {
        say(false, I18n.get("talk.codex_spellbrew.say." + choice));
        switch (choice) {
            case "wish" -> {
                stage = Stage.WISHES;
                he("choose");
            }
            case "farewell", "go_well" -> {
                PacketDistributor.sendToServer(WishSpoken.only(WishSpoken.FAREWELL));
                stage = Stage.DONE;
                he(choice);
            }
            case "stay" -> {
                stage = before;
                he("rethink");
            }
            case "rethink" -> {
                stage = Stage.WISHES;
                picked = null;
                slot = -1;
                he("rethink");
            }
            case "sure" -> {
                switch (picked.asks()) {
                    case ITEM, NAME -> {
                        stage = Stage.ITEM;
                        he("which_item");
                    }
                    case COLOR -> {
                        stage = Stage.COLOR;
                        he("which_color");
                    }
                    case NOTHING -> speak();
                }
            }
            case "so_be_it" -> speak();
            default -> {
                asked.add(choice);
                he("answer." + choice);
            }
        }
        rebuildWidgets();
    }

    /** Sending him away without a wish costs all seven stars, so he asks first. */
    private void leave() {
        before = stage;
        stage = Stage.LEAVING;
        say(false, I18n.get("talk.codex_spellbrew.say.go_well"));
        he("no_wish");
        rebuildWidgets();
    }

    private void pick(Wish wish) {
        picked = wish;
        say(false, I18n.get("talk.codex_spellbrew.say.i_wish", I18n.get(wishKey(wish))));
        say(true, I18n.get(wishKey(wish) + ".text") + " " + I18n.get("talk.codex_spellbrew.sure"));
        stage = Stage.SURE;
    }

    private void speak() {
        stage = Stage.WAITING;
        PacketDistributor.sendToServer(new WishSpoken(picked.id(), slot, name == null ? "" : name.getValue(), COLORS[color], COLORS[other]));
    }

    // Layout

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = Math.max(0, height - HEIGHT - 6);
        String typed = name == null ? "" : name.getValue();
        name = null;
        if (stage == Stage.NAME) {
            name = new EditBox(font, left + 78, top + PART_Y + 3, 184, 14, Component.translatable("talk.codex_spellbrew.name"));
            name.setMaxLength(StarName.LONGEST);
            name.setBordered(false);
            name.setTextColor(LIGHT);
            name.setValue(typed);
            // The two colors run through the name while it is being written.
            name.setFormatter((part, from) -> StarName.flowing(part, COLORS[color], COLORS[other], flow() - from * StarName.PER_LETTER).getVisualOrderText());
            addRenderableWidget(name);
            setInitialFocus(name);
        }
    }

    private ItemStack stack(int slot) {
        return minecraft == null || minecraft.player == null || slot < 0 ? ItemStack.EMPTY : minecraft.player.getInventory().getItem(slot);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (!log.isEmpty() && written < log.getLast().text.length()) {
            written += LETTERS_PER_TICK;
        } else if (stage == Stage.DONE && ++done > Math.max(CLOSES_AFTER, log.getLast().text.length() * TICKS_PER_LETTER)) {
            talk = null;
            onClose();
        }
        if (minecraft != null && (minecraft.player == null || !minecraft.player.isAlive())) {
            onClose();
        }
    }

    // Drawing

    /** Nothing dims or blurs the world: he is what there is to look at. */
    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT, SHEET_WIDTH, SHEET_HEIGHT);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, StarName.flowing(title.getString(), 0xC9D6FF, AQUA, net.minecraft.Util.getMillis() * 0.0006), left + WIDTH / 2, top + 9, LIGHT);
        drawLog(g);
        switch (stage) {
            case WISHES -> {
                for (int i = 0; i < wishes.size(); i++) {
                    drawWish(g, wishes.get(i), i, mouseX, mouseY);
                }
            }
            case ITEM -> drawItems(g, mouseX, mouseY);
            case NAME -> drawName(g, mouseX, mouseY);
            case COLOR -> {
                g.drawCenteredString(font, Component.translatable("talk.codex_spellbrew.eyes").withStyle(s -> s.withColor(COLORS[color])), left + WIDTH / 2, top + PART_Y + 6, LIGHT);
                drawSwatches(g, color, top + PART_Y + 24, mouseX, mouseY);
            }
            default -> {
            }
        }
        drawFarewell(g, mouseX, mouseY);
        List<String> choices = choices();
        for (int i = 0; i < choices.size(); i++) {
            int y = choiceY(i, choices.size());
            boolean over = inRow(mouseX, mouseY, y);
            row(g, y, over);
            g.drawString(font, Component.translatable("talk.codex_spellbrew.say." + choices.get(i)), left + ROW_X + 12, y + 5, over ? 0xFFFFFF : LIGHT, false);
        }
    }

    private int choiceY(int i, int of) {
        // Under the pickers they sit at the bottom.
        return stage == Stage.TALK || stage == Stage.SURE || stage == Stage.LEAVING || stage == Stage.GRANTED ? top + PART_Y + i * ROW : top + PART_Y + (5 - of + i) * ROW;
    }

    /** The button above the panel, there for as long as no wish is made. */
    private boolean canLeave() {
        return switch (stage) {
            case TALK, WISHES, SURE, ITEM, NAME, COLOR -> true;
            default -> false;
        };
    }

    private int farewellWidth() {
        return font.width(FAREWELL) + 20;
    }

    private boolean onFarewell(double x, double y) {
        int right = left + WIDTH - 6;
        int from = Math.max(0, top - 19);
        return canLeave() && x >= right - farewellWidth() && x < right && y >= from && y < from + 17;
    }

    private void drawFarewell(GuiGraphics g, int mouseX, int mouseY) {
        if (!canLeave()) {
            return;
        }
        boolean over = onFarewell(mouseX, mouseY);
        int wide = farewellWidth();
        int x = left + WIDTH - 6 - wide;
        int y = Math.max(0, top - 19);
        int v = ROW_V + (over ? 18 : 0);
        RenderSystem.enableBlend();
        int half = wide / 2;
        int rest = wide - half;
        g.blit(TEXTURE, x, y, 0, v, half, 17, SHEET_WIDTH, SHEET_HEIGHT);
        g.blit(TEXTURE, x + half, y, ROW_WIDTH - rest, v, rest, 17, SHEET_WIDTH, SHEET_HEIGHT);
        g.drawString(font, FAREWELL, x + 10, y + 5, over ? 0xFFFFFF : LIGHT, false);
    }

    private boolean inRow(double x, double y, int row) {
        return x >= left + ROW_X && x < left + ROW_X + ROW_WIDTH && y >= row && y < row + ROW - 1;
    }

    private void row(GuiGraphics g, int y, boolean over) {
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left + ROW_X, y, 0, ROW_V + (over ? 18 : 0), ROW_WIDTH, 17, SHEET_WIDTH, SHEET_HEIGHT);
    }

    private List<FormattedCharSequence> lines() {
        List<FormattedCharSequence> out = new ArrayList<>();
        for (int i = 0; i < log.size(); i++) {
            Said said = log.get(i);
            String text = i == log.size() - 1 ? said.text.substring(0, Math.min(written, said.text.length())) : said.text;
            FormattedText line = FormattedText.composite(
                    FormattedText.of((said.his ? title.getString() : me()) + "  ", Style.EMPTY.withColor(said.his ? AQUA : GOLD)),
                    FormattedText.of(text, Style.EMPTY.withColor(said.his ? LIGHT : 0xC8CDE6)));
            out.addAll(font.split(line, LOG_WIDTH));
        }
        return out;
    }

    private void drawLog(GuiGraphics g) {
        List<FormattedCharSequence> lines = lines();
        int hidden = Math.max(0, lines.size() - LOG_LINES);
        scrolled = Mth.clamp(scrolled, 0, hidden);
        int first = hidden - scrolled;
        for (int i = 0; i < Math.min(LOG_LINES, lines.size()); i++) {
            g.drawString(font, lines.get(first + i), left + LOG_X, top + LOG_Y + i * LINE, LIGHT, false);
        }
        if (hidden > 0) {
            int track = LOG_LINES * LINE;
            int size = Math.max(10, track * LOG_LINES / lines.size());
            int y = top + LOG_Y + (track - size) * first / hidden;
            g.fill(left + WIDTH - 17, y, left + WIDTH - 15, y + size, 0xFF6FB8F2);
        }
    }

    private void drawWish(GuiGraphics g, Wish wish, int i, int mouseX, int mouseY) {
        int y = top + PART_Y + i * ROW;
        boolean over = inRow(mouseX, mouseY, y);
        row(g, y, over);
        g.pose().pushPose();
        g.pose().translate(left + ROW_X + 6, y + 2.5F, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.renderItem(WishFits.icon(wish), 0, 0);
        g.pose().popPose();
        String title = I18n.get(wishKey(wish));
        g.drawString(font, title, left + ROW_X + 24, y + 5, over ? 0xFFFFFF : GOLD, false);
        int at = ROW_X + 32 + font.width(title);
        String text = I18n.get(wishKey(wish) + ".text");
        int room = ROW_X + ROW_WIDTH - 10 - at;
        boolean whole = font.width(text) <= room;
        g.drawString(font, whole ? text : font.plainSubstrByWidth(text, room - 8) + "...", left + at, y + 5, over ? 0xC9D6FF : SOFT, false);
        if (over && !whole) {
            g.renderTooltip(font, font.split(Component.translatable(wishKey(wish) + ".text"), 220), mouseX, mouseY);
        }
    }

    private int slotX(int i) {
        return left + (i < GRID ? GRID_X + i % 9 * SLOT : GRID_X + 9 * SLOT + 8 + (i - GRID) / 4 * SLOT);
    }

    private int slotY(int i) {
        return top + PART_Y - 2 + (i < GRID ? i / 9 * SLOT : (i - GRID) % 4 * SLOT);
    }

    private int slotAt(double x, double y) {
        for (int i = 0; i < SLOT_ORDER.length; i++) {
            if (x >= slotX(i) && x < slotX(i) + SLOT && y >= slotY(i) && y < slotY(i) + SLOT) {
                return SLOT_ORDER[i];
            }
        }
        return -1;
    }

    private void drawItems(GuiGraphics g, int mouseX, int mouseY) {
        int over = slotAt(mouseX, mouseY);
        for (int i = 0; i < SLOT_ORDER.length; i++) {
            ItemStack stack = stack(SLOT_ORDER[i]);
            boolean fits = WishFits.fits(picked, stack);
            RenderSystem.enableBlend();
            g.blit(TEXTURE, slotX(i), slotY(i), SLOT_U, fits ? over == SLOT_ORDER[i] ? 40 : 20 : 0, SLOT, SLOT, SHEET_WIDTH, SHEET_HEIGHT);
            g.renderItem(stack, slotX(i) + 1, slotY(i) + 1);
            g.renderItemDecorations(font, stack, slotX(i) + 1, slotY(i) + 1);
            if (!fits && !stack.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(slotX(i) + 1, slotY(i) + 1, slotX(i) + 17, slotY(i) + 17, 0xB0100C2E);
                g.pose().popPose();
            }
        }
        if (over >= 0 && !stack(over).isEmpty()) {
            g.renderTooltip(font, stack(over), mouseX, mouseY);
        }
    }

    private void drawName(GuiGraphics g, int mouseX, int mouseY) {
        g.renderItem(stack(slot), left + 54, top + PART_Y - 2);
        g.fill(left + 76, top + PART_Y + 14, left + 264, top + PART_Y + 15, 0xFF6F86D8);
        drawSwatches(g, color, top + PART_Y + 18, mouseX, mouseY);
        drawSwatches(g, other, top + PART_Y + 34, mouseX, mouseY);
        if (name != null && name.getValue().isEmpty()) {
            g.drawString(font, Component.translatable("talk.codex_spellbrew.write"), left + 84, top + PART_Y + 3, SOFT, false);
        }
    }

    private static double flow() {
        return net.minecraft.Util.getMillis() * 0.0011;
    }

    private int swatchX(int i) {
        return left + (WIDTH - COLORS.length * SWATCH) / 2 + i * SWATCH;
    }

    private void drawSwatches(GuiGraphics g, int chosen, int y, int mouseX, int mouseY) {
        for (int i = 0; i < COLORS.length; i++) {
            int x = swatchX(i);
            boolean over = swatchAt(mouseX, mouseY, y) == i;
            g.fill(x, y, x + SWATCH - 1, y + SWATCH - 1, i == chosen ? 0xFFFFFFFF : over ? 0xFFA9B4FF : 0xFF2A2460);
            g.fill(x + 2, y + 2, x + SWATCH - 3, y + SWATCH - 3, 0xFF000000 | COLORS[i]);
        }
    }

    private int swatchAt(double x, double y, int rowY) {
        int i = Mth.floor((x - swatchX(0)) / SWATCH);
        return y >= rowY && y < rowY + SWATCH && i >= 0 && i < COLORS.length ? i : -1;
    }

    // Input

    /** Tells the server now and then that somebody is reading. */
    private void here() {
        long time = net.minecraft.Util.getMillis();
        if (stage != Stage.DONE && time - told > TELLS_EVERY) {
            told = time;
            PacketDistributor.sendToServer(WishSpoken.only(WishSpoken.HERE));
        }
    }

    @Override
    public void mouseMoved(double x, double y) {
        here();
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        here();
        // The first click only finishes his sentence.
        if (log.getLast().his && written < log.getLast().text.length()) {
            written = log.getLast().text.length();
            return true;
        }
        if (onFarewell(x, y)) {
            click();
            leave();
            return true;
        }
        List<String> choices = choices();
        for (int i = 0; i < choices.size(); i++) {
            if (inRow(x, y, choiceY(i, choices.size()))) {
                click();
                choose(choices.get(i));
                return true;
            }
        }
        switch (stage) {
            case WISHES -> {
                for (int i = 0; i < wishes.size(); i++) {
                    if (inRow(x, y, top + PART_Y + i * ROW)) {
                        click();
                        pick(wishes.get(i));
                        return true;
                    }
                }
            }
            case ITEM -> {
                int at = slotAt(x, y);
                if (at >= 0 && WishFits.fits(picked, stack(at))) {
                    click();
                    slot = at;
                    say(false, I18n.get("talk.codex_spellbrew.say.this_one", stack(at).getHoverName().getString()));
                    if (picked.asks() == Wish.Asks.NAME) {
                        stage = Stage.NAME;
                        he("which_name");
                        rebuildWidgets();
                    } else {
                        speak();
                    }
                    return true;
                }
            }
            case NAME, COLOR -> {
                int first = swatchAt(x, y, top + PART_Y + (stage == Stage.NAME ? 18 : 24));
                int second = stage == Stage.NAME ? swatchAt(x, y, top + PART_Y + 34) : -1;
                if (first >= 0) {
                    color = first;
                    click();
                    return true;
                }
                if (second >= 0) {
                    other = second;
                    click();
                    return true;
                }
            }
            default -> {
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private static void click() {
        play(ModSounds.WARP_PICK.get(), 1.1F, 0.6F);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        here();
        scrolled = Math.max(0, scrolled + (int) Math.signum(scrollY));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        here();
        if (name != null && name.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                if (!name.getValue().isBlank()) {
                    choose("so_be_it");
                }
                return true;
            }
            return name.keyPressed(key, scan, modifiers) || name.canConsumeInput();
        }
        return super.keyPressed(key, scan, modifiers);
    }
}

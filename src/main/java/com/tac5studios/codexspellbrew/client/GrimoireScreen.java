package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.cauldron.BrewingRecipe;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.grimoire.EnchantPages;
import com.tac5studios.codexspellbrew.grimoire.GrimoireRecipe;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import com.tac5studios.codexspellbrew.network.GrimoirePages;
import com.tac5studios.codexspellbrew.network.PageSeen;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The open Grimoire: what there is on the left, how it works on the right. A new page writes itself the first time it is looked at. */
public final class GrimoireScreen extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/grimoire.png");
    private static final int SHEET_WIDTH = 512;
    private static final int SHEET_HEIGHT = 256;
    private static final int WIDTH = 336;
    private static final int HEIGHT = 214;
    /** Where the small parts start on the sheet. */
    private static final int PARTS = 336;
    private static final int LEFT = 91;
    private static final int RIGHT = 245;
    private static final int COLUMN = 124;
    private static final int LINE = 9;
    private static final int ROWS = 10;
    private static final int ROW = 12;
    private static final int LIST_TOP = 54;
    private static final int TAB_TOP = 22;
    private static final int TAB_STEP = 25;

    private static final int INK = 0x3E2A60;
    private static final int SOFT = 0x76609C;
    private static final int TITLE = 0x4A2C82;
    private static final int UNKNOWN = 0xAA96CE;
    private static final int GLOW = 0x18B8D8;
    /** Tier colours dark enough to read on a page. */
    private static final int[] TIERS = {0x5C5C6C, 0x265CBE, 0x8830BE, 0xB06808, 0xBC222C, 0x008CA0};
    private static final int[] BLOCK_COLORS = {0x178CA4, 0x7A48D0, 0xAA680E};
    private static final String KEY = "grimoire.codex_spellbrew.";

    /** How long a new page takes to write itself, in milliseconds. */
    private static final double WRITES = 2300;
    private static final double OPENS = 260;
    /** Letters it takes a rune word to turn into writing. */
    private static final double DECODES = 26;
    private static final int RUNES = 10;
    private static final int PAGE_COLOR = 0x2F47A8;

    private enum Section { BLOCKS, ENCHANTS, POTIONS, PAGES }

    private record Entry(String page, Component name, int color, boolean known, Runnable fill) {
    }

    private record Text(String text, int x, int y, int color, boolean bold) {
    }

    private record Slot(List<ItemStack> shown, int x, int y, boolean result) {
        ItemStack now() {
            return shown.isEmpty() ? ItemStack.EMPTY : shown.get((int) (Util.getMillis() / 1200 % shown.size()));
        }
    }

    private static Section section = Section.BLOCKS;
    private static final int[] CHOSEN = new int[Section.values().length];

    private final GrimoirePages pages;
    private final Set<String> fresh;
    private final List<List<Entry>> entries = new ArrayList<>();
    private final List<Text> texts = new ArrayList<>();
    private final List<Slot> slots = new ArrayList<>();
    private final long opened = Util.getMillis();
    private final List<Section> shown = sections();
    private int letters;
    private long writing;
    /** Lines from here on are the text of a Missing Page; before runesTo they are still sealed. */
    private int runesFrom = Integer.MAX_VALUE;
    private int runesTo;
    private boolean decoding;
    private int left;
    private int top;
    private int first;

    private GrimoireScreen(GrimoirePages pages) {
        super(Component.translatable("item.codex_spellbrew.grimoire"));
        this.pages = pages;
        fresh = new HashSet<>(pages.fresh());
    }

    public static void open(GrimoirePages pages) {
        Minecraft.getInstance().setScreen(new GrimoireScreen(pages));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2 - 10;
        top = (height - HEIGHT) / 2;
        if (!entries.isEmpty()) {
            return;
        }
        entries.add(blocks());
        entries.add(enchants());
        entries.add(potions());
        entries.add(missingPages());
        if (!shown.contains(section)) {
            section = Section.BLOCKS;
        }
        // Straight to what is new, if anything is.
        for (Section kind : shown) {
            List<Entry> list = entries.get(kind.ordinal());
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).known && fresh.contains(list.get(i).page)) {
                    section = kind;
                    CHOSEN[kind.ordinal()] = i;
                    choose(i);
                    return;
                }
            }
        }
        choose(Math.min(CHOSEN[section.ordinal()], list().size() - 1));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // What there is

    /** Without custom potions there are no brewing recipes, and nothing to keep a bookmark for. */
    private static List<Section> sections() {
        boolean potions = Minecraft.getInstance().level != null && !Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModRecipes.BREWING.get()).isEmpty();
        return Arrays.stream(Section.values()).filter(kind -> potions || kind != Section.POTIONS).toList();
    }

    private int tabY(Section kind) {
        return TAB_TOP + shown.indexOf(kind) * TAB_STEP;
    }

    private List<Entry> list() {
        return entries.get(section.ordinal());
    }

    private List<Entry> blocks() {
        List<Entry> out = new ArrayList<>();
        List<Item> three = List.of(ModItems.ARCANE_TABLE.get(), ModItems.ARCANE_ANVIL.get(), ModItems.ARCANE_CAULDRON.get());
        for (int i = 0; i < three.size(); i++) {
            Item block = three.get(i);
            String id = BuiltInRegistries.ITEM.getKey(block).getPath();
            int color = BLOCK_COLORS[i];
            out.add(new Entry("block:" + id, block.getDescription(), color, true, () -> blockPage(block, id, color)));
        }
        return out;
    }

    private List<Entry> enchants() {
        return SpellEnchant.all().stream().sorted(Comparator.comparing(SpellEnchant::start).thenComparing(e -> e.name().getString())).map(enchant -> {
            String id = enchant.id().getPath();
            int color = TIERS[enchant.start().ordinal()];
            return new Entry("enchant:" + id, enchant.name(), color, pages.enchants().contains(id), () -> enchantPage(enchant, id, color));
        }).toList();
    }

    private List<Entry> potions() {
        List<Entry> out = new ArrayList<>();
        for (ArcanePotion potion : ArcanePotion.values()) {
            ArcanePotionItem item = ModItems.POTIONS.get(potion).get();
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            int color = TIERS[potion.tier().ordinal()];
            out.add(new Entry("potion:" + id, item.getDescription(), color, pages.potions().contains(id), () -> potionPage(potion, item, color)));
        }
        return out;
    }

    /** The torn pages: runes until the last of them is back, then his story. */
    private List<Entry> missingPages() {
        List<Entry> out = new ArrayList<>();
        boolean whole = whole();
        for (int page = 1; page <= MissingPageItem.PAGES; page++) {
            int number = page;
            Component name = Component.translatable(whole ? "lore.codex_spellbrew.page." + page : KEY + "page_name", page);
            out.add(new Entry("page:" + page, name, PAGE_COLOR, pages.pages().contains(page), () -> lorePage(number, name)));
        }
        return out;
    }

    private boolean whole() {
        return pages.pages().size() >= MissingPageItem.PAGES;
    }

    private void lorePage(int number, Component name) {
        title(name, PAGE_COLOR);
        runesFrom = texts.size();
        paragraph(Component.translatable("lore.codex_spellbrew.page." + number + ".text"), 58, INK, false);
        if (!whole()) {
            runesTo = texts.size();
            paragraph(Component.translatable(KEY + "sealed"), 168, SOFT, true);
        }
    }

    // Choosing

    private void choose(int index) {
        CHOSEN[section.ordinal()] = Math.max(0, index);
        first = CHOSEN[section.ordinal()] / ROWS * ROWS;
        texts.clear();
        slots.clear();
        runesFrom = Integer.MAX_VALUE;
        runesTo = 0;
        Entry entry = list().get(CHOSEN[section.ordinal()]);
        if (entry.known) {
            entry.fill.run();
        } else {
            title(Component.translatable(KEY + "not_found"), UNKNOWN);
            paragraph(Component.translatable(KEY + (section == Section.POTIONS ? "brew_it" : section == Section.PAGES ? "find_page" : "find_book")), 62, SOFT, true);
        }
        letters = texts.stream().mapToInt(text -> text.text.length()).sum();
        writing = 0;
        decoding = false;
        if (entry.known && fresh.remove(entry.page)) {
            writing = Util.getMillis();
            decoding = section == Section.PAGES && whole();
            play(ModSounds.GRIMOIRE_REVEAL.get(), 1);
            PacketDistributor.sendToServer(new PageSeen(entry.page));
        }
    }

    private void turnTo(Section to) {
        if (to != section) {
            section = to;
            play(ModSounds.GRIMOIRE_PAGE.get(), 0.9F);
            choose(CHOSEN[to.ordinal()]);
        }
    }

    private void turnList(int pagesOn) {
        int to = first + pagesOn * ROWS;
        if (to >= 0 && to < list().size()) {
            first = to;
            play(ModSounds.GRIMOIRE_PAGE.get(), 1);
        }
    }

    private static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8F));
    }

    // Pages

    private void title(Component name, int color) {
        String text = name.getString();
        boolean bold = font.width(bold(text)) <= COLUMN;
        centered(text, 30, color, bold);
    }

    private static Component bold(String text) {
        return Component.literal(text).withStyle(Style.EMPTY.withBold(true));
    }

    private void centered(String text, int y, int color, boolean bold) {
        texts.add(new Text(text, RIGHT - (bold ? font.width(bold(text)) : font.width(text)) / 2, y, color, bold));
    }

    /** Returns where the next line goes. */
    private int paragraph(Component text, int y, int color, boolean centered) {
        for (FormattedText line : font.getSplitter().splitLines(text, COLUMN, Style.EMPTY)) {
            if (centered) {
                centered(line.getString(), y, color, false);
            } else {
                texts.add(new Text(line.getString(), RIGHT - COLUMN / 2, y, color, false));
            }
            y += LINE;
        }
        return y;
    }

    private void blockPage(Item block, String id, int color) {
        title(block.getDescription(), color);
        int y = paragraph(Component.translatable(KEY + "block." + id), 54, INK, false);
        if (minecraft != null && minecraft.level != null) {
            for (var holder : minecraft.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                if (holder.value() instanceof GrimoireRecipe recipe && recipe.makes().is(block)) {
                    grid(recipe.shown(), recipe.makes(), Math.max(y + 6, 100));
                    break;
                }
            }
        }
        centered(Component.translatable(KEY + "crafted").getString(), 172, SOFT, false);
    }

    private void enchantPage(SpellEnchant enchant, String id, int color) {
        title(enchant.name(), color);
        Component from = enchant.start().displayName();
        centered(enchant.start() == enchant.cap() ? from.getString() : Component.translatable(KEY + "from_to", from, enchant.cap().displayName()).getString(), 53, SOFT, false);
        int y = paragraph(Component.translatable("enchantment.codex_spellbrew." + id + ".page"), 67, INK, false) + 5;
        List<EnchantPages.Row> rows = EnchantPages.of(id, enchant.start() == Tier.GOD);
        boolean levels = enchant.maxLevel() > 1 && rows.stream().anyMatch(row -> numbers(row).size() > 1);
        if (levels) {
            texts.add(new Text(Component.translatable(KEY + "level").getString(), RIGHT - COLUMN / 2, y, SOFT, false));
            for (int level = 1; level <= enchant.maxLevel(); level++) {
                column(String.valueOf(level), level, enchant.maxLevel(), y, SOFT);
            }
            y += LINE + 2;
        }
        for (EnchantPages.Row row : rows) {
            List<Double> values = numbers(row);
            String label = Component.translatable(KEY + "label." + row.label()).getString();
            texts.add(new Text(label, RIGHT - COLUMN / 2, y, INK, false));
            if (values.size() > 1 && levels) {
                String unit = Component.translatable(KEY + "short." + row.unit()).getString();
                if (!unit.isEmpty()) {
                    texts.add(new Text(unit, RIGHT - COLUMN / 2 + font.width(label) + 4, y, SOFT, false));
                }
                for (int level = 1; level <= enchant.maxLevel(); level++) {
                    column(number(values.get(Math.min(level, values.size()) - 1)), level, enchant.maxLevel(), y, INK);
                }
            } else {
                String value = Component.translatable(KEY + "unit." + row.unit(), number(values.isEmpty() ? 0 : values.getFirst())).getString();
                texts.add(new Text(value, RIGHT + COLUMN / 2 - font.width(value), y, INK, false));
            }
            y += LINE + 2;
        }
        paragraph(Component.translatable(KEY + "fits").append(": ").append(enchant.fits()), y + 3, SOFT, false);
    }

    private List<Double> numbers(EnchantPages.Row row) {
        return pages.numbers().getOrDefault(row.path(), List.of());
    }

    private void column(String text, int level, int levels, int y, int color) {
        int step = levels > 3 ? 13 : 18;
        texts.add(new Text(text, RIGHT + COLUMN / 2 - (levels - level) * step - step / 2 - font.width(text) / 2, y, color, false));
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private void potionPage(ArcanePotion potion, ArcanePotionItem item, int color) {
        title(item.getDescription(), color);
        Stat seconds = potion.seconds();
        String tier = potion.tier().displayName().getString();
        centered(seconds == null ? tier : tier + ", " + seconds.shown() / 60 + ":" + String.format("%02d", seconds.shown() % 60), 53, SOFT, false);
        int y = 66;
        for (Component line : item.effectLines()) {
            y = paragraph(line, y, INK, false);
        }
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        for (var holder : minecraft.level.getRecipeManager().getAllRecipesFor(ModRecipes.BREWING.get())) {
            BrewingRecipe recipe = holder.value();
            if (recipe.result().is(item)) {
                int gridTop = Math.max(y + 4, 92);
                grid(recipe.parts(), recipe.result(), gridTop);
                for (Herb herb : Herb.values()) {
                    ItemStack plant = new ItemStack(ModItems.HERBS.get(herb).get());
                    if (recipe.parts().stream().anyMatch(part -> part.test(plant))) {
                        paragraph(Component.translatable(KEY + "grows", plant.getHoverName(), Component.translatable(plant.getDescriptionId() + ".where")), gridTop + 62, SOFT, true);
                        break;
                    }
                }
                return;
            }
        }
    }

    private void grid(List<Ingredient> parts, ItemStack result, int y) {
        for (int i = 0; i < Math.min(9, parts.size()); i++) {
            slots.add(new Slot(List.of(parts.get(i).getItems()), RIGHT - 55 + i % 3 * 19, y + i / 3 * 19, false));
        }
        slots.add(new Slot(List.of(result), RIGHT + 26, y + 15, true));
    }

    // Drawing

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        double open = 1 - Math.pow(1 - Mth.clamp((Util.getMillis() - opened) / OPENS, 0, 1), 3);
        float scale = (float) (0.86 + 0.14 * open);
        g.pose().pushPose();
        g.pose().translate(width / 2F, height / 2F, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-width / 2F, -height / 2F, 0);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, (float) open);
        tabs(g, mouseX, mouseY);
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT, SHEET_WIDTH, SHEET_HEIGHT);
        g.setColor(1, 1, 1, 1);
        if (open > 0.5) {
            leftPage(g, mouseX, mouseY);
            rightPage(g);
        }
        g.pose().popPose();
        if (open >= 1) {
            tooltips(g, mouseX, mouseY);
        }
    }

    private void part(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left + x, top + y, PARTS + u, v, w, h, SHEET_WIDTH, SHEET_HEIGHT);
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= left + x && mouseX < left + x + w && mouseY >= top + y && mouseY < top + y + h;
    }

    private void tabs(GuiGraphics g, int mouseX, int mouseY) {
        for (Section kind : shown) {
            int i = kind.ordinal();
            int y = tabY(kind);
            int state = kind == section ? 2 : over(mouseX, mouseY, WIDTH - 2, y, 24, 20) ? 1 : 0;
            part(g, WIDTH - 6, y, i % 3 * 30, state * 22 + (i < 3 ? 0 : 110), 28, 20);
            g.renderFakeItem(tabIcon(kind), left + WIDTH + 2 + state, top + y + 2);
            if (entries.get(i).stream().anyMatch(entry -> entry.known && fresh.contains(entry.page))) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                gem(g, WIDTH + 18 + state, y + 3, glow(), true);
                g.pose().popPose();
            }
        }
    }

    private static ItemStack tabIcon(Section kind) {
        return new ItemStack(switch (kind) {
            case BLOCKS -> ModItems.ARCANE_TABLE.get();
            case ENCHANTS -> ModItems.BOOKS.get(Tier.EPIC).get();
            case POTIONS -> ModItems.POTIONS.get(ArcanePotion.MAGNETISM).get();
            case PAGES -> ModItems.MISSING_PAGE.get();
        });
    }

    /** Breathes, for what hasn't been read yet. */
    private static int glow() {
        double beat = 0.5 + 0.5 * Math.sin(Util.getMillis() / 260.0);
        return DragonArt.mix(0x1890B0, 0x6FF2FF, beat);
    }

    private void gem(GuiGraphics g, int x, int y, int rgb, boolean filled) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int far = Math.abs(dx) + Math.abs(dy);
                if (far == 2 || filled && far < 2) {
                    int color = far == 0 ? DragonArt.mix(rgb, 0xFFFFFF, 0.55) : rgb;
                    g.fill(left + x + dx, top + y + dy, left + x + dx + 1, top + y + dy + 1, 0xFF000000 | color);
                }
            }
        }
    }

    private void leftPage(GuiGraphics g, int mouseX, int mouseY) {
        Component name = bold(Component.translatable(KEY + "section." + section.name().toLowerCase(java.util.Locale.ROOT)).getString());
        g.drawString(font, name, left + LEFT - font.width(name) / 2, top + 30, TITLE, false);
        part(g, LEFT - 60, 40, 0, 66, 120, 9);
        List<Entry> list = list();
        for (int i = first; i < Math.min(first + ROWS, list.size()); i++) {
            Entry entry = list.get(i);
            int y = LIST_TOP + (i - first) * ROW;
            boolean chosen = i == CHOSEN[section.ordinal()];
            boolean hovered = over(mouseX, mouseY, 28, y - 2, 127, ROW);
            if (chosen || hovered) {
                int strong = chosen ? 0x3C7850DC : 0x207850DC;
                g.fillGradient(left + 28, top + y - 2, left + 155, top + y + 10, strong, strong);
            }
            if (entry.known) {
                boolean isNew = fresh.contains(entry.page);
                gem(g, 33, y + 3, isNew ? glow() : entry.color, true);
                g.drawString(font, font.plainSubstrByWidth(entry.name.getString(), 114), left + 40, top + y, isNew ? DragonArt.mix(glow(), 0x0A4A60, 0.45) : chosen ? 0x2E185C : INK, false);
            } else {
                gem(g, 33, y + 3, UNKNOWN, false);
                int end = 40 + Math.min(110, font.width(entry.name));
                for (int x = 40; x < end; x += 6) {
                    g.fill(left + x, top + y + 4, left + Math.min(x + 4, end), top + y + 5, 0xFF000000 | UNKNOWN);
                }
            }
        }
        if (section != Section.BLOCKS) {
            Component found = Component.translatable(KEY + (section == Section.PAGES ? "returned" : "found"), list.stream().filter(Entry::known).count(), list.size());
            g.drawString(font, found, left + LEFT - font.width(found) / 2, top + 181, SOFT, false);
        }
        if (first > 0) {
            part(g, 30, 179, 0, over(mouseX, mouseY, 28, 177, 18, 16) ? 94 : 80, 15, 12);
        }
        if (first + ROWS < list.size()) {
            part(g, 138, 179, 20, over(mouseX, mouseY, 136, 177, 18, 16) ? 94 : 80, 15, 12);
        }
    }

    private void rightPage(GuiGraphics g) {
        part(g, RIGHT - 60, 40, 0, 66, 120, 9);
        if (!list().get(CHOSEN[section.ordinal()]).known) {
            part(g, RIGHT - 8, 96, 60, 80, 16, 16);
        }
        double written = writing == 0 ? 1 : (Util.getMillis() - writing) / (decoding ? WRITES * 2 : WRITES);
        double ink = written >= 1 ? Double.MAX_VALUE : written / 0.72 * letters;
        double before = 0;
        int nib = -1;
        int nibY = 0;
        for (int line = 0; line < texts.size(); line++) {
            Text text = texts.get(line);
            if (line >= runesFrom && (line < runesTo || decoding && written < 1)) {
                runes(g, text, line < runesTo ? 0 : ink - before, written);
                before += text.text.length();
                continue;
            }
            int length = text.text.length();
            int shown = (int) Mth.clamp(ink - before, 0, length);
            if (shown > 0) {
                if (written >= 1) {
                    g.drawString(font, text.bold ? bold(text.text) : Component.literal(text.text), left + text.x, top + text.y, text.color, false);
                } else {
                    int x = left + text.x;
                    for (int i = 0; i < shown; i++) {
                        // Every letter burns aqua before it dries.
                        double wet = Mth.clamp(1 - (ink - before - i) / 42.0, 0, 1);
                        String letter = text.text.substring(i, i + 1);
                        Component one = text.bold ? bold(letter) : Component.literal(letter);
                        g.drawString(font, one, x, top + text.y, DragonArt.mix(text.color, GLOW, wet), false);
                        x += font.width(one);
                    }
                    if (shown < length || nib < 0) {
                        nib = x;
                        nibY = top + text.y + 4;
                    }
                }
            }
            before += length;
        }
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            double age = written >= 1 ? 1 : Mth.clamp((written - 0.52 - i * 0.03) / 0.12, 0, 1);
            if (age <= 0) {
                continue;
            }
            int size = slot.result ? 26 : 18;
            int inset = slot.result ? 5 : 1;
            RenderSystem.enableBlend();
            g.setColor(1, 1, 1, (float) age);
            part(g, slot.x, slot.y, slot.result ? 118 : 96, 0, size, size);
            if (slot.result) {
                part(g, slot.x - 19, slot.y + 6, 96, 31, 14, 14);
            }
            g.setColor(1, 1, 1, 1);
            if (age > 0.4) {
                g.renderFakeItem(slot.now(), left + slot.x + inset, top + slot.y + inset);
            }
            if (written < 1) {
                int flash = (int) (190 * Math.sin(Math.PI * age));
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(left + slot.x + 1, top + slot.y + 1, left + slot.x + size - 1, top + slot.y + size - 1, flash << 24 | 0x9FF6FF);
                g.pose().popPose();
            }
        }
        if (written < 0.74 && nib >= 0 && section != Section.PAGES) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            spark(g, nib, nibY, written);
            g.pose().popPose();
        }
    }

    /** A line in runes, word by word. As the ink reaches a word, its runes burn up and the word is left behind. */
    private void runes(GuiGraphics g, Text text, double ink, double written) {
        int x = text.x;
        int at = 0;
        for (String word : text.text.split(" ")) {
            int wide = font.width(word);
            // How far along this word is: 0 runes, 1 readable.
            double read = Mth.clamp((ink - at) / DECODES, 0, 1);
            double fadeIn = decoding || writing == 0 ? 1 : Mth.clamp(written * 6 - (text.y - 58) / 30.0, 0, 1);
            if (read < 0.6) {
                int many = Math.max(1, (wide + 2) / 8);
                double step = many == 1 ? 0 : (wide - 7) / (double) (many - 1);
                double stir = 0.5 + 0.5 * Math.sin(Util.getMillis() / 700.0 + (x + text.y * 3) * 0.05);
                int rgb = DragonArt.mix(DragonArt.mix(0x2C6C92, 0x1FA6C8, stir), 0xE8FFFF, read / 0.6);
                RenderSystem.enableBlend();
                g.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, (float) (fadeIn * (1 - read / 0.75)));
                for (int i = 0; i < many; i++) {
                    int kind = Math.floorMod(word.hashCode() * 31 + i * 7 + word.length() * i, RUNES);
                    int lift = (int) Math.round(read * 10 * (i % 2 == 0 ? 1 : 0.6));
                    part(g, (many == 1 ? x + (wide - 7) / 2 : x + (int) Math.round(i * step)), text.y - lift, kind * 8, 180, 7, 7);
                }
                g.setColor(1, 1, 1, 1);
            }
            if (read > 0.35) {
                g.drawString(font, word, left + x, top + text.y, DragonArt.mix(GLOW, text.color, Mth.clamp((read - 0.5) * 2, 0, 1)), false);
            }
            x += font.width(word + " ");
            at += word.length() + 1;
        }
    }

    /** The point of light that does the writing. */
    private void spark(GuiGraphics g, int x, int y, double written) {
        for (int ring = 5; ring >= 1; ring--) {
            int alpha = 26 + (5 - ring) * 34;
            g.fill(x - ring, y - ring + 1, x + ring, y + ring - 1, alpha << 24 | 0x8FF4FF);
            g.fill(x - ring + 1, y - ring, x + ring - 1, y + ring, alpha << 24 | 0x8FF4FF);
        }
        for (int i = 0; i < 6; i++) {
            double k = (written * 9 + i * 0.37) % 1;
            int px = x - (int) (k * 10 * (0.4 + i % 3 * 0.4));
            int py = y + (int) (Math.sin(i * 2.3) * 5 + k * k * 8);
            g.fill(px, py, px + 1, py + 1, (int) (220 * (1 - k)) << 24 | (i % 2 == 0 ? 0x6FE8F2 : 0xB58CFF));
        }
    }

    private void tooltips(GuiGraphics g, int mouseX, int mouseY) {
        if (writing == 0 || Util.getMillis() - writing > WRITES) {
            for (Slot slot : slots) {
                int size = slot.result ? 26 : 18;
                if (over(mouseX, mouseY, slot.x, slot.y, size, size) && !slot.now().isEmpty()) {
                    g.fill(left + slot.x + 1, top + slot.y + 1, left + slot.x + size - 1, top + slot.y + size - 1, 0x50FFFFFF);
                    g.renderTooltip(font, slot.now(), mouseX, mouseY);
                    return;
                }
            }
        }
        for (Section kind : shown) {
            if (over(mouseX, mouseY, WIDTH - 2, tabY(kind), 26, 20)) {
                g.renderTooltip(font, Component.translatable(KEY + "section." + kind.name().toLowerCase(java.util.Locale.ROOT)), mouseX, mouseY);
            }
        }
    }

    // Input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Section kind : shown) {
            if (over(mouseX, mouseY, WIDTH - 2, tabY(kind), 26, 20)) {
                turnTo(kind);
                return true;
            }
        }
        for (int i = first; i < Math.min(first + ROWS, list().size()); i++) {
            if (over(mouseX, mouseY, 28, LIST_TOP + (i - first) * ROW - 2, 127, ROW)) {
                if (i != CHOSEN[section.ordinal()]) {
                    play(ModSounds.GRIMOIRE_PAGE.get(), 1.1F);
                    choose(i);
                }
                return true;
            }
        }
        if (over(mouseX, mouseY, 28, 177, 18, 16)) {
            turnList(-1);
            return true;
        }
        if (over(mouseX, mouseY, 136, 177, 18, 16)) {
            turnList(1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turnList(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        int step = key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 : 0;
        int to = CHOSEN[section.ordinal()] + step;
        if (step != 0 && to >= 0 && to < list().size()) {
            play(ModSounds.GRIMOIRE_PAGE.get(), 1.1F);
            choose(to);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}

package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternBlock;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import com.tac5studios.codexspellbrew.warp.WarpPadBlock;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The open guide book: chapters on the left, one page of the chosen chapter on the right. */
public final class GuideScreen extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/guide.png");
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
    private static final int ROW = 11;
    private static final int LIST_TOP = 51;
    private static final int TEXT_TOP = 54;
    private static final int INK = 0x2E3A48;
    private static final int SOFT = 0x64788C;
    private static final int TITLE = 0x14566A;
    private static final int GEM = 0x2C96AE;
    private static final int[] TIERS = {0x5C5C6C, 0x265CBE, 0x8830BE, 0xB06808, 0xBC222C, 0x008CA0};
    private static final String KEY = "guide.codex_spellbrew.";
    private static final double OPENS = 260;

    /** What stands under the text of a page. */
    private enum Kind { NONE, ROW, GRID, PLAN, TIERS }

    private record Page(Kind kind, List<ItemStack> shown) {
    }

    private record Chapter(String id, List<Page> pages) {
    }

    private record Spot(ItemStack stack, int x, int y, int size) {
    }

    private static int chapter;
    private static int page;

    private final List<Chapter> chapters = new ArrayList<>();
    private final List<Spot> spots = new ArrayList<>();
    private final long opened = Util.getMillis();
    private int left;
    private int top;

    private GuideScreen() {
        super(Component.translatable("item.codex_spellbrew.guide_book"));
        write();
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideScreen());
    }

    // What it says

    private void write() {
        ItemStack[] essence = ModItems.ESSENCE_TIERS.stream().map(tier -> new ItemStack(ModItems.ESSENCE_SHARDS.get(tier).get())).toArray(ItemStack[]::new);
        ItemStack[] ascension = ModItems.ASCENSION_TIERS.stream().map(tier -> new ItemStack(ModItems.ASCENSION_SHARDS.get(tier).get())).toArray(ItemStack[]::new);
        chapter("start", row(ModItems.ESSENCE_SHARDS.get(Tier.EPIC).get(), ModItems.ASCENSION_SHARDS.get(Tier.EPIC).get(), ModItems.DIVINE_SHARD.get()),
                row(ModItems.GRIMOIRE.get()));
        chapter("shards", new Page(Kind.ROW, List.of(essence)), new Page(Kind.ROW, List.of(ascension)), row(ModItems.DIVINE_SHARD.get()));
        chapter("essence", row(ModItems.ESSENCE_SHARDS.get(Tier.RARE).get(), Items.STONECUTTER, ModItems.ESSENCE_OF_MAGIC.get()));
        chapter("books", row(ModItems.BOOKS.get(Tier.COMMON).get(), ModItems.BOOKS.get(Tier.EPIC).get(), ModItems.BOOKS.get(Tier.S_CLASS).get()), row(ModItems.BOOKS.get(Tier.LEGENDARY).get()), row(ModItems.BOOKS.get(Tier.GOD).get()));
        chapter("table", row(ModItems.ARCANE_TABLE.get()));
        chapter("anvil", row(ModItems.ARCANE_ANVIL.get()));
        chapter("cauldron", row(ModItems.ARCANE_CAULDRON.get()), new Page(Kind.NONE, List.of()),
                new Page(Kind.ROW, List.of(RecipeItem.of(ArcanePotion.SUREFOOT), RecipeItem.of(ArcanePotion.PLUNDER), RecipeItem.of(ArcanePotion.TITAN))));
        chapter("grimoire", row(ModItems.GRIMOIRE.get()), row(ModItems.MISSING_PAGE.get()));
        chapter("attunement", row(ModItems.ARCANE_TABLE.get(), ModItems.ARCANE_ANVIL.get(), ModItems.ARCANE_CAULDRON.get()));
        chapter("magus", new Page(Kind.PLAN, stacks(ModItems.ARCANE_TABLE.get(), ModItems.ARCANE_ANVIL.get(), ModItems.ARCANE_CAULDRON.get())), row(Items.EMERALD, ModItems.GRIMOIRE.get()));
        ItemStack none = ItemStack.EMPTY;
        ItemStack slab = new ItemStack(Items.STONE_SLAB);
        ItemStack stone = new ItemStack(Items.STONE);
        ItemStack dust = new ItemStack(ModItems.ESSENCE_OF_MAGIC.get());
        chapter("pads", new Page(Kind.ROW, List.of(WarpPadBlock.of(Blocks.STONE, 1), WarpPadBlock.of(Blocks.AMETHYST_BLOCK, 1), WarpPadBlock.of(Blocks.GOLD_BLOCK, 1))),
                new Page(Kind.GRID, List.of(slab, slab, slab, none, dust, none, stone, stone, stone, WarpPadBlock.of(Blocks.STONE, 2))));
        ItemStack brick = new ItemStack(Items.STONE_BRICK_SLAB);
        chapter("lecterns", new Page(Kind.GRID, List.of(brick, brick, brick, none, new ItemStack(Items.BOOKSHELF), none, none, brick, none, MaterialLecternBlock.of(Blocks.STONE_BRICKS, 1))),
                new Page(Kind.ROW, List.of(MaterialLecternBlock.of(Blocks.STONE_BRICKS, 1), MaterialLecternBlock.of(Blocks.POLISHED_BLACKSTONE, 1), MaterialLecternBlock.of(Blocks.QUARTZ_BLOCK, 1))));
        chapter("rarities", new Page(Kind.TIERS, Arrays.stream(Tier.values()).map(tier -> new ItemStack(ModItems.BOOKS.get(tier).get())).toList()));
        chapter = Math.min(chapter, chapters.size() - 1);
        page = Math.min(page, chapters.get(chapter).pages.size() - 1);
    }

    private void chapter(String id, Page... pages) {
        chapters.add(new Chapter(id, List.of(pages)));
    }

    private static Page row(ItemLike... items) {
        return new Page(Kind.ROW, stacks(items));
    }

    private static List<ItemStack> stacks(ItemLike... items) {
        return Arrays.stream(items).map(ItemStack::new).toList();
    }

    private Page now() {
        return chapters.get(chapter).pages.get(page);
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        lay();
    }

    /** Where the pictures of this page go. */
    private void lay() {
        spots.clear();
        List<ItemStack> shown = now().shown;
        switch (now().kind) {
            case ROW -> {
                int step = shown.size() > 3 ? 23 : 34;
                for (int i = 0; i < shown.size(); i++) {
                    spots.add(new Spot(shown.get(i), RIGHT - (shown.size() - 1) * step / 2 + i * step - 8, 154, 18));
                }
            }
            case GRID -> {
                for (int i = 0; i < 9; i++) {
                    spots.add(new Spot(shown.get(i), RIGHT - 55 + i % 3 * 19, 118 + i / 3 * 19, 18));
                }
                spots.add(new Spot(shown.get(9), RIGHT + 26, 133, 26));
            }
            case PLAN -> {
                // Seen from above.
                spots.add(new Spot(shown.get(0), RIGHT - 19, 130, 18));
                spots.add(new Spot(shown.get(1), RIGHT, 130, 18));
                spots.add(new Spot(shown.get(2), RIGHT - 19, 149, 18));
            }
            case TIERS -> {
                for (int i = 0; i < shown.size(); i++) {
                    spots.add(new Spot(shown.get(i), RIGHT - 50, 70 + i * 18, 18));
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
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
        g.setColor(1, 1, 1, (float) open);
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT, SHEET_WIDTH, SHEET_HEIGHT);
        g.setColor(1, 1, 1, 1);
        if (open > 0.5) {
            chapterList(g, mouseX, mouseY);
            page(g, mouseX, mouseY);
        }
        g.pose().popPose();
        if (open >= 1) {
            for (Spot spot : spots) {
                if (!spot.stack.isEmpty() && over(mouseX, mouseY, spot.x, spot.y, spot.size, spot.size)) {
                    g.renderTooltip(font, spot.stack, mouseX, mouseY);
                    return;
                }
            }
        }
    }

    private void part(GuiGraphics g, int x, int y, int u, int v, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left + x, top + y, PARTS + u, v, w, h, SHEET_WIDTH, SHEET_HEIGHT);
    }

    private boolean over(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= left + x && mouseX < left + x + w && mouseY >= top + y && mouseY < top + y + h;
    }

    private void centered(GuiGraphics g, Component text, int x, int y, int color, boolean bold) {
        Component shown = bold ? text.copy().withStyle(Style.EMPTY.withBold(true)) : text;
        if (bold && font.width(shown) > COLUMN) {
            shown = text;
        }
        g.drawString(font, shown, left + x - font.width(shown) / 2, top + y, color, false);
    }

    private void gem(GuiGraphics g, int y, int rgb) {
        for (int row = -2; row <= 2; row++) {
            int wide = 2 - Math.abs(row);
            g.fill(left + 33 - wide, top + y + row, left + 33 + wide + 1, top + y + row + 1, 0xFF000000 | rgb);
        }
    }

    private void chapterList(GuiGraphics g, int mouseX, int mouseY) {
        centered(g, title, LEFT, 30, TITLE, true);
        part(g, LEFT - 60, 40, 0, 66, 120, 9);
        for (int i = 0; i < chapters.size(); i++) {
            int y = LIST_TOP + i * ROW;
            boolean chosen = i == chapter;
            if (chosen || over(mouseX, mouseY, 28, y - 2, 127, ROW)) {
                g.fill(left + 28, top + y - 2, left + 155, top + y + 9, chosen ? 0x442C96AE : 0x222C96AE);
            }
            gem(g, y + 3, chosen ? TITLE : GEM);
            g.drawString(font, Component.translatable(KEY + chapters.get(i).id), left + 40, top + y, chosen ? TITLE : INK, false);
        }
    }

    private void page(GuiGraphics g, int mouseX, int mouseY) {
        Chapter open = chapters.get(chapter);
        centered(g, Component.translatable(KEY + open.id), RIGHT, 30, TITLE, true);
        part(g, RIGHT - 60, 40, 0, 66, 120, 9);
        int y = TEXT_TOP;
        for (FormattedText line : font.getSplitter().splitLines(Component.translatable(KEY + open.id + "." + (page + 1), GodKey.KEY.getTranslatedKeyMessage()), COLUMN, Style.EMPTY)) {
            g.drawString(font, line.getString(), left + RIGHT - COLUMN / 2, top + y, INK, false);
            y += LINE;
        }
        for (int i = 0; i < spots.size(); i++) {
            Spot spot = spots.get(i);
            boolean big = spot.size > 18;
            part(g, spot.x, spot.y, big ? 118 : 96, 0, spot.size, spot.size);
            if (big) {
                part(g, spot.x - 19, spot.y + 6, 96, 31, 14, 14);
            }
            g.renderFakeItem(spot.stack, left + spot.x + (big ? 5 : 1), top + spot.y + (big ? 5 : 1));
            if (spot.stack.getCount() > 1) {
                g.renderItemDecorations(font, spot.stack, left + spot.x + (big ? 5 : 1), top + spot.y + (big ? 5 : 1));
            }
            if (now().kind == Kind.TIERS) {
                g.drawString(font, Component.translatable("tier.codex_spellbrew." + Tier.values()[i].id()).getString(), left + spot.x + 26, top + spot.y + 5, TIERS[i], false);
            }
        }
        if (open.pages.size() > 1) {
            centered(g, Component.literal((page + 1) + " / " + open.pages.size()), RIGHT, 181, SOFT, false);
        }
        if (page > 0) {
            part(g, 184, 179, 0, over(mouseX, mouseY, 182, 177, 18, 16) ? 94 : 80, 15, 12);
        }
        if (page + 1 < open.pages.size()) {
            part(g, 292, 179, 20, over(mouseX, mouseY, 290, 177, 18, 16) ? 94 : 80, 15, 12);
        }
    }

    // Input

    private void go(int toChapter, int toPage) {
        chapter = toChapter;
        page = toPage;
        lay();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GRIMOIRE_PAGE.get(), 1.05F, 0.8F));
    }

    /** One page on or back, over the end of a chapter into the next. */
    private void turn(int way) {
        int to = page + way;
        if (to >= 0 && to < chapters.get(chapter).pages.size()) {
            go(chapter, to);
        } else if (way > 0 && chapter + 1 < chapters.size()) {
            go(chapter + 1, 0);
        } else if (way < 0 && chapter > 0) {
            go(chapter - 1, chapters.get(chapter - 1).pages.size() - 1);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < chapters.size(); i++) {
            if (over(mouseX, mouseY, 28, LIST_TOP + i * ROW - 2, 127, ROW)) {
                go(i, 0);
                return true;
            }
        }
        if (page > 0 && over(mouseX, mouseY, 182, 177, 18, 16)) {
            go(chapter, page - 1);
            return true;
        }
        if (page + 1 < chapters.get(chapter).pages.size() && over(mouseX, mouseY, 290, 177, 18, 16)) {
            go(chapter, page + 1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turn(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_UP) {
            turn(key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_DOWN ? 1 : -1);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}

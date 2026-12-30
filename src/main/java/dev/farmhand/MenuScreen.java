package dev.farmhand;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Custom drawn menu: sidebar with tabs and START, content on the right. */
public class MenuScreen extends Screen {
    private static final int W = 316, H = 232;
    private static final int PANEL = 0xF0141821, SIDE = 0xFF10131A, CARD = 0xFF222837, HOVER = 0xFF2F374B,
            ACCENT = 0xFF3DDC84, DANGER = 0xFFE5484D, TEXT = 0xFFE8ECF4, MUTED = 0xFF8A93A6, DARK = 0xFF0B1A10;
    private static int tab;
    private final BlockPos looked;
    private int left, top;

    public MenuScreen(BlockPos looked) {
        super(Component.literal("FarmHand"));
        this.looked = looked;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        add(6, 32, 66, 22, () -> "Bot", () -> tab == 0, () -> tab = 0);
        add(6, 57, 66, 22, () -> "Settings", () -> tab == 1, () -> tab = 1);
        add(6, 202, 66, 24, () -> FarmHand.BOT.running() ? "STOP" : "START", null, () -> {
            FarmHand.BOT.toggle();
            onClose();
        }).color = FarmHand.BOT.running() ? DANGER : ACCENT;
        if (tab == 0) botTab();
        else settingsTab();
    }

    private void botTab() {
        Config.Data d = Config.data;
        Config.Mode[] modes = Config.Mode.values();
        String[] names = {"Mine", "Farm", "Get blocks"};
        for (int i = 0; i < 3; i++) {
            Config.Mode m = modes[i];
            String name = names[i];
            add(80 + i * 77, 32, 74, 20, () -> name, () -> d.mode == m, () -> {
                FarmHand.BOT.stop("Job changed");
                d.mode = m;
            });
        }
        if (d.mode == Config.Mode.GATHER) {
            add(80, 60, 228, 22, () -> "1  Block: " + (d.gather == null ? "click to pick" : d.gather.replace("minecraft:", "")), null, () -> {
                if (looked != null) d.gather = BuiltInRegistries.BLOCK.getKey(minecraft.level.getBlockState(looked).getBlock()).toString();
            });
            add(80, 86, 228, 22, () -> "2  Amount: " + d.amount, null, () -> d.amount = d.amount >= 2048 ? 16 : d.amount * 2);
        } else {
            add(80, 60, 228, 22, () -> "1  Corner A: " + text(d.a), null, () -> Config.setCorner(1, looked));
            add(80, 86, 228, 22, () -> "2  Corner B: " + text(d.b), null, () -> Config.setCorner(2, looked));
        }
        add(80, 112, 228, 22, () -> "3  Chests: " + d.chests.size() + "  (add / remove)", null, () -> Config.toggleChest(looked));
        if (d.mode == Config.Mode.FARM) {
            add(80, 140, 74, 20, () -> "Learn crop", null, () -> Config.learnCrop(looked));
            add(157, 140, 74, 20, () -> "Learn seed", null, Config::learnSeed);
            add(234, 140, 74, 20, () -> "Forget", null, d.crops::clear);
            var box = new EditBox(font, left + 234, top + 165, 74, 18, Component.literal("Minimum ripe crops"));
            box.setMaxLength(5);
            box.setValue(String.valueOf(d.minRipe));
            box.setResponder(value -> {
                if (value.matches("\\d{1,5}")) {
                    d.minRipe = Integer.parseInt(value);
                    Config.save();
                }
            });
            addRenderableWidget(box);
        }
        add(80, 192, 228, 20, () -> "Reset corners and chests", null, () -> {
            FarmHand.BOT.stop("Cleared");
            d.a = d.b = null;
            d.chests.clear();
        });
    }

    private void settingsTab() {
        Config.Data d = Config.data;
        toggle(0, "Run from mobs", () -> d.flee, () -> d.flee = !d.flee);
        toggle(1, "Fight mobs", () -> d.fight, () -> d.fight = !d.fight);
        toggle(2, "Guard idle", () -> d.guard, () -> d.guard = !d.guard);
        toggle(3, "Auto eat", () -> d.eat, () -> d.eat = !d.eat);
        toggle(4, "Use ladders", () -> d.ladders, () -> d.ladders = !d.ladders);
        toggle(5, "Pillar up", () -> d.pillar, () -> d.pillar = !d.pillar);
        toggle(6, "Tunneling", () -> d.digThrough, () -> d.digThrough = !d.digThrough);
        toggle(7, "Avoid liquids", () -> d.avoidLiquids, () -> d.avoidLiquids = !d.avoidLiquids);
        toggle(8, "Replant", () -> d.replant, () -> d.replant = !d.replant);
        toggle(9, "Pick up drops", () -> d.collect, () -> d.collect = !d.collect);
        toggle(10, "Save tools", () -> d.protectTools, () -> d.protectTools = !d.protectTools);
        toggle(11, "Area outline", () -> d.outline, () -> d.outline = !d.outline);
        toggle(12, "Status box", () -> d.hud, () -> d.hud = !d.hud);
        toggle(13, "Toss seeds", () -> d.tossSeeds, () -> d.tossSeeds = !d.tossSeeds);
        String[] crops = {"nothing", "wheat", "carrot", "potato", "beetroot"};
        add(80, 208, 228, 19, () -> "Sow empty farmland: " + crops[Math.floorMod(d.plant, 5)], null,
                () -> d.plant = (d.plant + 1) % 5);
        add(80, 186, 112, 19, () -> "Store at free: " + d.freeSlots, null, () -> d.freeSlots = (d.freeSlots + 1) % 8);
        add(196, 186, 112, 19, () -> "Stop at " + d.stopHealth / 2 + " hearts", null,
                () -> d.stopHealth = d.stopHealth >= 16 ? 4 : d.stopHealth + 2);
    }

    private static String text(int[] p) {
        return p == null ? "click to set" : p[0] + " " + p[1] + " " + p[2];
    }

    private void toggle(int i, String name, BooleanSupplier value, Runnable flip) {
        add(80 + (i % 2) * 116, 32 + (i / 2) * 22, 112, 19, () -> name, null, flip).on = value;
    }

    /** x and y are relative to the panel. A non-null selected makes a tab style button. */
    private Btn add(int x, int y, int w, int h, Supplier<String> label, BooleanSupplier selected, Runnable action) {
        return addRenderableWidget(new Btn(left + x, top + y, w, h, label, selected, action));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, ACCENT);
        g.fill(left, top, left + W, top + H, PANEL);
        g.fill(left, top + 24, left + 74, top + H, SIDE);
        g.fill(left, top + 24, left + W, top + 25, CARD);
        g.text(font, "§lFarmHand", left + 9, top + 8, ACCENT, true);
        String status = FarmHand.BOT.running() ? FarmHand.BOT.status : "Ready";
        status = font.plainSubstrByWidth(status, 200);
        g.text(font, status, left + W - 9 - font.width(status), top + 8, MUTED, true);
        if (tab == 0) {
            if (Config.data.mode == Config.Mode.FARM) g.text(font, "Harvest when ripe (min)", left + 82, top + 170, TEXT, true);
            g.centeredText(font, "Look at a block, press K, click a step", left + 194, top + 218, MUTED);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private class Btn extends AbstractButton {
        private final Supplier<String> label;
        private final BooleanSupplier selected;
        private final Runnable action;
        private BooleanSupplier on;
        private int color;

        Btn(int x, int y, int w, int h, Supplier<String> label, BooleanSupplier selected, Runnable action) {
            super(x, y, w, h, Component.literal(label.get()));
            this.label = label;
            this.selected = selected;
            this.action = action;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean active = selected != null && selected.getAsBoolean();
            int back = color != 0 ? color : active ? ACCENT : isHovered() ? HOVER : CARD;
            g.fill(x + 1, y, x + w - 1, y + h, back);
            g.fill(x, y + 1, x + w, y + h - 1, back);
            if (isHovered()) g.fill(x + 1, y + h - 1, x + w - 1, y + h, TEXT);
            int ink = color != 0 || active ? DARK : TEXT;
            int textY = y + (h - 8) / 2;
            String s = font.plainSubstrByWidth(label.get(), w - (on == null ? 6 : 30));
            if (on == null) {
                g.text(font, s, x + (w - font.width(s)) / 2, textY, ink, false);
                return;
            }
            // Toggle switch.
            g.text(font, s, x + 5, textY, ink, false);
            boolean yes = on.getAsBoolean();
            int sx = x + w - 23, sy = y + h / 2 - 5;
            g.fill(sx, sy, sx + 19, sy + 10, yes ? ACCENT : MUTED);
            int knob = sx + (yes ? 10 : 1);
            g.fill(knob, sy + 1, knob + 8, sy + 9, TEXT);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            int before = tab;
            Config.Mode mode = Config.data.mode;
            action.run();
            Config.save();
            if (before != tab || mode != Config.data.mode) rebuildWidgets();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }
}

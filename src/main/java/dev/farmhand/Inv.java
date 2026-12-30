package dev.farmhand;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/** Inventory helpers. */
final class Inv {
    static final Set<Item> THROWAWAY = Set.of(Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.DIRT,
            Items.NETHERRACK, Items.STONE);
    static final Set<Item> SEEDS = Set.of(Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO,
            Items.BEETROOT_SEEDS, Items.NETHER_WART);
    static final Set<Item> BAD_FOOD = Set.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO,
            Items.PUFFERFISH, Items.CHORUS_FRUIT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE);

    static ItemStack get(int slot) {
        return Minecraft.getInstance().player.getInventory().getItem(slot);
    }

    static boolean isFood(ItemStack s) {
        return s.has(DataComponents.FOOD) && !BAD_FOOD.contains(s.getItem());
    }

    static int find(Predicate<ItemStack> test) {
        for (int i = 0; i < 36; i++) if (!get(i).isEmpty() && test.test(get(i))) return i;
        return -1;
    }

    static int freeSlots() {
        int n = 0;
        for (int i = 0; i < 36; i++) if (get(i).isEmpty()) n++;
        return n;
    }

    /** Puts the given inventory slot into the player's hand. */
    static void hold(int slot) {
        var mc = Minecraft.getInstance();
        var inv = mc.player.getInventory();
        if (slot < 9) {
            inv.setSelectedSlot(slot);
        } else {
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot,
                    inv.getSelectedSlot(), ContainerInput.SWAP, mc.player);
        }
    }

    private static boolean nearlyBroken(ItemStack s) {
        return Config.data.protectTools && s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() <= 5;
    }

    /** Holds the fastest tool for this block. False if the block needs a tool we lack. */
    static boolean holdTool(BlockState state) {
        int best = -1;
        float speed = 1f;
        for (int i = 0; i < 36; i++) {
            ItemStack s = get(i);
            if (nearlyBroken(s)) continue;
            if (state.requiresCorrectToolForDrops() && !s.isCorrectToolForDrops(state)) continue;
            float v = s.getDestroySpeed(state);
            if (v > speed || (state.requiresCorrectToolForDrops() && best < 0)) {
                best = i;
                speed = v;
            }
        }
        if (best >= 0) {
            hold(best);
            return true;
        }
        if (state.requiresCorrectToolForDrops()) return false;
        // Hand is fine; avoid wasting durability.
        if (get(Minecraft.getInstance().player.getInventory().getSelectedSlot()).isDamageableItem()) {
            for (int i = 0; i < 9; i++) if (!get(i).isDamageableItem()) { hold(i); break; }
        }
        return true;
    }

    /** Inventory slots that go in the chest. Keeps tools, food, and one stack of each seed/block. */
    static Set<Integer> toDeposit() {
        Set<Integer> out = new HashSet<>();
        Set<Item> kept = new HashSet<>();
        boolean keptFood = false, keptBlock = false;
        for (int i = 0; i < 36; i++) {
            ItemStack s = get(i);
            if (s.isEmpty() || s.isDamageableItem()) continue;
            boolean seed = SEEDS.contains(s.getItem()) || Config.data.crops.containsValue(Config.itemKey(s));
            // With "Toss seeds" on, wheat seeds are planted or thrown away, never stored.
            if (Config.data.tossSeeds && Config.data.mode == Config.Mode.FARM && s.is(Items.WHEAT_SEEDS)) continue;
            if (seed && kept.add(s.getItem())) continue;
            boolean gathering = Config.data.mode == Config.Mode.GATHER
                    && Config.itemKey(s).split("\\|")[0].equals(Config.data.gather);
            if (!gathering && THROWAWAY.contains(s.getItem()) && !keptBlock) { keptBlock = true; continue; }
            if (isFood(s) && !keptFood) { keptFood = true; continue; }
            out.add(i);
        }
        return out;
    }
}

package dev.farmhand;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

public class FarmHand implements ClientModInitializer {
    public static final Bot BOT = new Bot();
    private int ticks;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("farmhand", "main"));
        KeyMapping menu = key("menu", GLFW.GLFW_KEY_K, cat);
        KeyMapping toggle = key("toggle", GLFW.GLFW_KEY_J, cat);
        KeyMapping pos1 = key("pos1", GLFW.GLFW_KEY_LEFT_BRACKET, cat);
        KeyMapping pos2 = key("pos2", GLFW.GLFW_KEY_RIGHT_BRACKET, cat);
        KeyMapping chest = key("chest", GLFW.GLFW_KEY_BACKSLASH, cat);


        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.level == null) {
                BOT.stop(null);
                return;
            }
            while (menu.consumeClick()) mc.setScreen(new MenuScreen(looked(mc)));
            while (toggle.consumeClick()) BOT.toggle();
            while (pos1.consumeClick()) Config.setCorner(1, looked(mc));
            while (pos2.consumeClick()) Config.setCorner(2, looked(mc));
            while (chest.consumeClick()) Config.toggleChest(looked(mc));
            if (ticks % 20 == 0) Config.pruneChests();
            BOT.tick(mc);
            if (++ticks % 10 == 0 && Config.data.outline) {
                outline(mc);
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("farmhand", "hud"), (g, delta) -> {
            if (!Config.data.hud || !BOT.running()) return;
            var font = Minecraft.getInstance().font;
            g.fill(4, 4, 190, 42, 0xA0000000);
            g.text(font, "BOT MODE: " + Config.data.mode, 9, 9, 0xFF55FF55, true);
            g.text(font, BOT.status, 9, 20, 0xFFFFFFFF, true);
            g.text(font, "Blocks done: " + BOT.done + "   J = stop", 9, 31, 0xFFAAAAAA, true);
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.farmhand." + name, InputConstants.Type.KEYSYM, code, cat));
    }

    static BlockPos looked(Minecraft mc) {
        return mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? hit.getBlockPos() : null;
    }

    /** Draws the edges of the selected box with particles. */
    private static void outline(Minecraft mc) {
        Config.Data d = Config.data;
        if (d.a == null || d.b == null) return;
        BlockPos min = Config.min(), max = Config.max().offset(1, 1, 1);
        int[] lo = {min.getX(), min.getY(), min.getZ()}, hi = {max.getX(), max.getY(), max.getZ()};
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3, v = (axis + 2) % 3;
            int step = Math.max(1, (hi[axis] - lo[axis]) / 40);
            for (int i = lo[axis]; i <= hi[axis]; i += step) {
                for (int corner = 0; corner < 4; corner++) {
                    int[] p = new int[3];
                    p[axis] = i;
                    p[u] = (corner & 1) == 0 ? lo[u] : hi[u];
                    p[v] = (corner & 2) == 0 ? lo[v] : hi[v];
                    mc.level.addParticle(ParticleTypes.END_ROD, p[0], p[1], p[2], 0, 0, 0);
                }
            }
        }
    }
}

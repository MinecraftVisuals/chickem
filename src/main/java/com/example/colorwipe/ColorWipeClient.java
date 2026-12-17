package com.example.colorwipe;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.glfw.GLFW;

public class ColorWipeClient implements ClientModInitializer {
    private static final int RADIUS = 30;
    private static final int ROLL_TICKS = 40;
    private static final int COUNTDOWN_TICKS = 200; // 10 seconds
    private static final int AUTO_TICKS = 1200; // 1 minute
    private static final int BLOCKS_PER_TICK = 60000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
            | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    private final Random random = new Random();
    KeyMapping menuKey;
    KeyMapping rollKey;
    boolean autoMode;
    boolean autoOn;
    private int autoTimer;
    private int timer = -1;
    private WipeColor color;

    // Only touched on the server thread
    private Wipe wipe;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("colorwipe", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.colorwipe.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_MINUS, category));
        rollKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.colorwipe.roll", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_EQUAL, category));

        ClientTickEvents.END_CLIENT_TICK.register(this::clientTick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (wipe != null && wipe.step()) wipe = null;
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> wipe = null);
    }

    void toggleMode() {
        autoMode = !autoMode;
        autoOn = false;
        timer = -1;
    }

    void toggleAuto() {
        autoOn = !autoOn;
        autoTimer = 0;
        if (!autoOn) timer = -1;
    }

    private void clientTick(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            timer = -1;
            autoOn = false;
        }
        if (server == null || mc.player == null) return;

        while (menuKey.consumeClick()) {
            mc.setScreen(new ColorWipeScreen(this));
        }
        while (rollKey.consumeClick()) {
            if (!autoMode && timer < 0) timer = 0;
        }
        if (mc.isPaused()) return;

        if (autoOn && mc.player.isAlive() && ++autoTimer >= AUTO_TICKS) {
            autoTimer = 0;
            if (timer < 0) timer = 0;
        }
        if (timer < 0) return;

        if (timer < ROLL_TICKS && timer % 4 == 0) {
            WipeColor next;
            do {
                next = WipeColor.values()[random.nextInt(WipeColor.values().length)];
            } while (next == color);
            color = next;
            showTitle(mc, Component.empty(), 10);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.6f));
        } else if (timer == ROLL_TICKS) {
            showTitle(mc, Component.literal("You have 10s"), 30);
        } else if (timer == ROLL_TICKS + COUNTDOWN_TICKS) {
            UUID id = mc.player.getUUID();
            WipeColor chosen = color;
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    wipe = new Wipe(player.level(), player.blockPosition(), chosen);
                }
            });
            timer = -1;
            return;
        }
        timer++;
    }

    private void showTitle(Minecraft mc, Component subtitle, int stay) {
        mc.gui.setTimes(0, stay, 10);
        mc.gui.setSubtitle(subtitle);
        mc.gui.setTitle(Component.literal(color.label)
                .withStyle(s -> s.withColor(color.rgb).withBold(true)));
    }

    // Deletes a circle from the top of the world down to the void
    private static class Wipe {
        private final ServerLevel level;
        private final BlockPos center;
        private final WipeColor color;
        private int y;

        Wipe(ServerLevel level, BlockPos center, WipeColor color) {
            this.level = level;
            this.center = center;
            this.color = color;
            this.y = level.getMaxY();
        }

        boolean step() {
            int changed = 0;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            boolean keepWater = color == WipeColor.BLUE || color == WipeColor.LIGHT_BLUE;

            while (y >= level.getMinY() && changed < BLOCKS_PER_TICK) {
                for (int x = -RADIUS; x <= RADIUS; x++) {
                    for (int z = -RADIUS; z <= RADIUS; z++) {
                        if (x * x + z * z > RADIUS * RADIUS) continue;
                        pos.set(center.getX() + x, y, center.getZ() + z);
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || color.matches(state)) continue;

                        BlockState replacement = Blocks.AIR.defaultBlockState();
                        if (keepWater && state.getFluidState().is(FluidTags.WATER)) {
                            replacement = state.getFluidState().createLegacyBlock();
                        }
                        level.setBlock(pos, replacement, FLAGS);
                        changed++;
                    }
                }
                y--;
            }
            return y < level.getMinY();
        }
    }
}

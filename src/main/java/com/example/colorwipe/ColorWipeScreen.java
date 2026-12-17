package com.example.colorwipe;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ColorWipeScreen extends Screen {
    private final ColorWipeClient mod;
    private Button modeButton;
    private Button actionButton;
    private boolean listening;

    public ColorWipeScreen(ColorWipeClient mod) {
        super(Component.literal("Color Wipe"));
        this.mod = mod;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 34;

        modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            mod.toggleMode();
            listening = false;
            refresh();
        }).bounds(x, y, 200, 20).build());

        actionButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (mod.autoMode) {
                mod.toggleAuto();
            } else {
                listening = true;
            }
            refresh();
        }).bounds(x, y + 24, 200, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y + 48, 200, 20).build());
        refresh();
    }

    private void refresh() {
        modeButton.setMessage(Component.literal(
                "Mode: " + (mod.autoMode ? "Every 1 minute" : "Keybind")));
        if (mod.autoMode) {
            actionButton.setMessage(Component.literal(mod.autoOn ? "Stop" : "Start"));
        } else if (listening) {
            actionButton.setMessage(Component.literal("Press a key..."));
        } else {
            actionButton.setMessage(Component.literal("Roll key: ")
                    .append(mod.rollKey.getTranslatedKeyMessage()));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening) {
            listening = false;
            if (!event.isEscape() && !mod.menuKey.matches(event)) {
                mod.rollKey.setKey(InputConstants.getKey(event));
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
            refresh();
            return true;
        }
        if (mod.menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 54, 0xFFFFFFFF);
    }
}

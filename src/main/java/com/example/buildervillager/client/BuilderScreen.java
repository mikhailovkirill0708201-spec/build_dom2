package com.example.buildervillager.client;

import com.example.buildervillager.net.ChoicePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class BuilderScreen extends Screen {
    private static final int PANEL_WIDTH = 310;
    private static final int PANEL_HEIGHT = 184;
    /** Порядок совпадает с enum House. */
    private static final String[] HOUSES = {"cozy", "single", "double", "storage", "enchant", "bunker", "pro"};
    /** По умолчанию выключено; выбор помнится до выхода из игры. */
    private static boolean tips = false;

    private final int entityId;

    public BuilderScreen(int entityId) {
        super(Text.translatable("screen.buildervillager.title"));
        this.entityId = entityId;
    }

    @Override
    protected void init() {
        int x = (width - PANEL_WIDTH) / 2 + 10;
        int y = (height - PANEL_HEIGHT) / 2 + 26;
        for (int i = 0; i < HOUSES.length; i++) {
            final int choice = i;
            boolean last = i == HOUSES.length - 1;
            String key = "screen.buildervillager." + HOUSES[i];
            addDrawableChild(ButtonWidget.builder(Text.translatable(key), b -> choose(choice))
                    .dimensions(x + (i % 2) * 147, y + (i / 2) * 24, last ? 290 : 143, 20)
                    .tooltip(Tooltip.of(Text.translatable(key + ".desc")))
                    .build());
        }
        addDrawableChild(ButtonWidget.builder(tipLabel(), b -> {
                    tips = !tips;
                    b.setMessage(tipLabel());
                })
                .dimensions(x, y + 102, 290, 20)
                .build());
        addDrawableChild(ButtonWidget.builder(
                        Text.translatable("screen.buildervillager.cancel"), b -> choose(-1))
                .dimensions(x, y + 126, 290, 20)
                .build());
    }

    private static Text tipLabel() {
        return Text.translatable(tips ? "screen.buildervillager.tip_on" : "screen.buildervillager.tip_off");
    }

    private void choose(int choice) {
        ClientPlayNetworking.send(new ChoicePayload(entityId, choice, tips));
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        context.fill(left - 2, top - 2, left + PANEL_WIDTH + 2, top + PANEL_HEIGHT + 2, 0xFFC8902F);
        context.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0201A14);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top + 10, 0xFFFFD36B);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

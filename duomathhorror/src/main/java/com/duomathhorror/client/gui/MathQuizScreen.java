package com.duomathhorror.client.gui;

import com.duomathhorror.network.ModNetworking;
import com.duomathhorror.network.packet.SubmitAnswerC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MathQuizScreen extends Screen {
    private final String prompt;
    private final int anger;
    private EditBox answerBox;

    public MathQuizScreen(String prompt, int anger) {
        super(Component.literal("DuoMath Lesson"));
        this.prompt = prompt;
        this.anger = anger;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.answerBox = new EditBox(this.font, cx - 80, cy - 6, 160, 22, Component.literal("Answer"));
        this.answerBox.setMaxLength(12);
        this.addRenderableWidget(this.answerBox);
        this.setInitialFocus(this.answerBox);

        this.addRenderableWidget(Button.builder(Component.literal("Submit Answer"), btn -> submit())
                .bounds(cx - 80, cy + 26, 160, 22).build());
    }

    private void submit() {
        try {
            int val = Integer.parseInt(this.answerBox.getValue().trim());
            ModNetworking.CHANNEL.sendToServer(new SubmitAnswerC2SPacket(val));
            this.onClose();
        } catch (NumberFormatException ignored) {
            ModNetworking.CHANNEL.sendToServer(new SubmitAnswerC2SPacket(Integer.MIN_VALUE));
            this.onClose();
        }
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int border = anger >= 5 ? 0xFFDC2626 : 0xFF58CC02;
        gfx.fill(cx - 120, cy - 64, cx + 120, cy + 64, 0xEE0F1711);
        gfx.fill(cx - 120, cy - 64, cx + 120, cy - 60, border);
        gfx.drawCenteredString(this.font, "§a§lDUO MATH CHECK", cx, cy - 50, border);
        gfx.drawCenteredString(this.font, prompt, cx, cy - 28, 0xFFFFFF);
        super.render(gfx, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

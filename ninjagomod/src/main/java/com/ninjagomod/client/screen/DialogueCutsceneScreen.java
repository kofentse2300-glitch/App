package com.ninjagomod.client.screen;

import com.ninjagomod.client.CutsceneManager;
import com.ninjagomod.network.C2SDialogueActionPacket;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.network.S2CStartCutscenePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DialogueCutsceneScreen extends Screen {
    private final S2CStartCutscenePacket packet;

    public DialogueCutsceneScreen(S2CStartCutscenePacket packet) {
        super(Component.literal(packet.getSpeakerName()));
        this.packet = packet;
    }

    @Override
    protected void init() {
        super.init();
        int boxW = Math.min(380, this.width - 28);
        int boxX = (this.width - boxW) / 2;
        int btnY = this.height - 34;

        if (!packet.getChoiceALabel().isEmpty()) {
            int btnW = packet.getChoiceBLabel().isEmpty() ? boxW - 20 : (boxW - 28) / 2;
            addRenderableWidget(Button.builder(Component.literal(packet.getChoiceALabel()), b -> {
                ModNetwork.CHANNEL.sendToServer(new C2SDialogueActionPacket(packet.getFocusEntityId(), packet.getChoiceAId()));
                onClose();
            }).bounds(boxX + 10, btnY, btnW, 20).build());

            if (!packet.getChoiceBLabel().isEmpty()) {
                addRenderableWidget(Button.builder(Component.literal(packet.getChoiceBLabel()), b -> {
                    ModNetwork.CHANNEL.sendToServer(new C2SDialogueActionPacket(packet.getFocusEntityId(), packet.getChoiceBId()));
                    onClose();
                }).bounds(boxX + 18 + btnW, btnY, btnW, 20).build());
            }
        } else {
            addRenderableWidget(Button.builder(Component.literal("Continue"), b -> onClose())
                    .bounds(boxX + 10, btnY, boxW - 20, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        // Cinematic Cutscene Letterbox Bars
        gfx.fill(0, 0, this.width, 28, 0xE605070B);
        gfx.fill(0, this.height - 104, this.width, this.height, 0xEE070B12);
        gfx.fill(0, this.height - 105, this.width, this.height - 103, packet.getAccentColor());

        int boxW = Math.min(380, this.width - 28);
        int boxX = (this.width - boxW) / 2;
        gfx.drawString(this.font, packet.getSpeakerName(), boxX + 10, this.height - 96, packet.getAccentColor(), true);
        gfx.drawWordWrap(this.font, Component.literal(packet.getDialogueLine()),
                boxX + 10, this.height - 80, boxW - 20, 0xFFF1F5F9);

        super.render(gfx, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        CutsceneManager.endCutscene();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

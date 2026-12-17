package com.duomathhorror.client.gui;

import com.duomathhorror.network.ModNetworking;
import com.duomathhorror.network.packet.TriggerPhaseC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PhaseGrimoireScreen extends Screen {
    private static final String[] LABELS = {
            "0. Trigger Math Quiz (1-Min Loop)",
            "1. Happy & 5-Streak Reward",
            "2. Angry Tantrum & Flee",
            "3. 10-Wrong 30s Hide Warning",
            "4. Start 2-Minute Horror Hunt",
            "5. Preview Catch Jumpscare",
            "6. Survival Apology & Bonus Reward"
    };

    public PhaseGrimoireScreen() {
        super(Component.literal("Book of the Owl"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int startY = this.height / 2 - 84;
        for (int i = 0; i < LABELS.length; i++) {
            final int phaseId = i;
            this.addRenderableWidget(Button.builder(Component.literal(LABELS[i]), btn -> {
                ModNetworking.CHANNEL.sendToServer(new TriggerPhaseC2SPacket(phaseId));
                this.onClose();
            }).bounds(cx - 115, startY + i * 24, 230, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);
        gfx.drawCenteredString(this.font, "§a§lBOOK OF THE OWL — TRIGGER PHASE", this.width / 2, this.height / 2 - 104, 0x58CC02);
        super.render(gfx, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

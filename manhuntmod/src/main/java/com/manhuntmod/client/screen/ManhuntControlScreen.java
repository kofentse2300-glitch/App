package com.manhuntmod.client.screen;

import com.manhuntmod.client.ClientManhuntState;
import com.manhuntmod.network.ManhuntActionPacket;
import com.manhuntmod.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ManhuntControlScreen extends Screen {
    public ManhuntControlScreen() {
        super(Component.literal("Manhunt Protocol Control"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new ManhuntControlScreen());
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        String primaryLabel = switch (ClientManhuntState.stateOrdinal) {
            case 1 -> "HUNT ACTIVE (RUNNING)";
            case 2 -> "RESUME MANHUNT";
            default -> "START MANHUNT";
        };

        Button startBtn = Button.builder(Component.literal(primaryLabel), b -> {
            int act = ClientManhuntState.stateOrdinal == 2 ? ManhuntActionPacket.RESUME : ManhuntActionPacket.START;
            ModNetwork.CHANNEL.sendToServer(new ManhuntActionPacket(act, 0));
            this.onClose();
        }).bounds(cx - 105, cy - 48, 210, 24).build();
        startBtn.active = (ClientManhuntState.stateOrdinal != 1);
        addRenderableWidget(startBtn);

        Button pauseBtn = Button.builder(Component.literal("PAUSE CHALLENGE"), b -> {
            ModNetwork.CHANNEL.sendToServer(new ManhuntActionPacket(ManhuntActionPacket.PAUSE, 0));
            this.onClose();
        }).bounds(cx - 105, cy - 18, 102, 24).build();
        pauseBtn.active = (ClientManhuntState.stateOrdinal == 1);
        addRenderableWidget(pauseBtn);

        Button endBtn = Button.builder(Component.literal("END CHALLENGE"), b -> {
            ModNetwork.CHANNEL.sendToServer(new ManhuntActionPacket(ManhuntActionPacket.END, 0));
            this.onClose();
        }).bounds(cx + 3, cy - 18, 102, 24).build();
        endBtn.active = (ClientManhuntState.stateOrdinal != 0);
        addRenderableWidget(endBtn);

        String diffName = switch (ClientManhuntState.difficulty) {
            case 0 -> "Intensity: Standard";
            case 1 -> "Intensity: Relentless";
            default -> "Intensity: Nightmare";
        };
        addRenderableWidget(Button.builder(Component.literal(diffName), b -> {
            int next = (ClientManhuntState.difficulty + 1) % 3;
            ModNetwork.CHANNEL.sendToServer(new ManhuntActionPacket(ManhuntActionPacket.SET_DIFFICULTY, next));
            ClientManhuntState.difficulty = next;
            b.setMessage(Component.literal(switch (next) {
                case 0 -> "Intensity: Standard";
                case 1 -> "Intensity: Relentless";
                default -> "Intensity: Nightmare";
            }));
        }).bounds(cx - 105, cy + 16, 210, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Equip Tactical Loadout Kit"), b -> {
            ModNetwork.CHANNEL.sendToServer(new ManhuntActionPacket(ManhuntActionPacket.GIVE_KIT, 0));
            this.onClose();
        }).bounds(cx - 105, cy + 44, 210, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        int cx = this.width / 2;
        int cy = this.height / 2;
        g.fill(cx - 122, cy - 84, cx + 122, cy + 78, 0xCC111622);
        g.fill(cx - 122, cy - 84, cx + 122, cy - 82, 0xFFEF4444);

        g.drawCenteredString(this.font, "MANHUNT PROTOCOL CONTROLLER", cx, cy - 72, 0xFFF8FAFC);
        String st = switch (ClientManhuntState.stateOrdinal) {
            case 1 -> "ACTIVE - Wave " + ClientManhuntState.wave + " (" + ClientManhuntState.hunterCount + " Hunters)";
            case 2 -> "PAUSED - Hunters Frozen";
            default -> "IDLE - Ready to Launch";
        };
        g.drawCenteredString(this.font, st, cx, cy - 60, 0xFFFBBF24);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

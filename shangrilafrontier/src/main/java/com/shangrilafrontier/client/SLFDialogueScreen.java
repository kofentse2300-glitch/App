package com.shangrilafrontier.client;

import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Interactive branching NPC dialogue screen with stylized portraits and clickable choices.
 * Opened via pressing F or Right-Clicking Emul / Vysache (never blocks on a tiny timer!).
 */
public class SLFDialogueScreen extends Screen {
    private final String dialogueId;
    private String speaker = "Emul";
    private String body = "";
    private int portraitKind = 2;
    private int accent = 0xFFFF7AA2;
    private String[] choiceLabels = new String[0];
    private int[] choiceActions = new int[0];
    private int tickAge = 0;

    public SLFDialogueScreen(String dialogueId) {
        super(Component.literal("Dialogue"));
        this.dialogueId = dialogueId;
        configure(dialogueId);
    }

    public static void open(String dialogueId) {
        Minecraft.getInstance().setScreen(new SLFDialogueScreen(dialogueId));
    }

    private void configure(String id) {
        switch (id) {
            case "emul_intro" -> {
                speaker = "Emul (Vorpal Bunny)";
                portraitKind = 2;
                accent = 0xFFFF7AA2;
                body = "Hiya, Sanraku! You skipped straight out of Firstia wearing a bird mask?! Defeat 3 monsters down the Rampant Forest trail to catch Lycagon's eye — then I'll invite you to Rabituza!";
                choiceLabels = new String[] {
                    "Accept Unique Scenario!",
                    "Replay Opening Anime Intro",
                    "Ask about Controls & Abilities",
                    "Maybe later"
                };
                choiceActions = new int[] { 1, 2, 3, 0 };
            }
            case "emul_after_lycagon", "emul_rabituza" -> {
                speaker = "Emul (Vorpal Bunny)";
                portraitKind = 2;
                accent = 0xFFFFCF5E;
                body = "WHOA!! You survived Lycagon's Mark! Father Vysache heard of your Vorpal Soul! Visit him beside the crimson Rabituza Torii gate to forge Togetsu & gear up for the Seven Colossi!";
                choiceLabels = new String[] {
                    "Open Rabituza Portal Cutscene!",
                    "Open Vysache's Forge",
                    "Summon Lycagon Rematch",
                    "Close"
                };
                choiceActions = new int[] { 4, 5, 6, 0 };
            }
            case "emul_colossi" -> {
                speaker = "Emul (Vorpal Bunny)";
                portraitKind = 2;
                accent = 0xFF5CE1FF;
                body = "Ready to make server history, Sanraku? Which of the Seven Colossi do you want to track down next?";
                choiceLabels = new String[] {
                    "Challenge Lycagon the Nightslayer",
                    "Challenge Wezaemon the Tombguard",
                    "Challenge Ctarnidd of the Abyss",
                    "Open Vysache's Forge"
                };
                choiceActions = new int[] { 6, 7, 8, 5 };
            }
            default -> {
                speaker = "Vysache (Boss of Rabituza)";
                portraitKind = 3;
                accent = 0xFFFFD468;
                body = "You've got nerve walking into my forge wearing that goofy bird head. Bring me Vorpal Shards and Colossus relics — I'll craft blades worthy of legend.";
                choiceLabels = new String[] { "Open Vysache's Forge", "Replay Rabituza Cutscene", "Close" };
                choiceActions = new int[] { 5, 4, 0 };
            }
        }
    }

    @Override
    protected void init() {
        int panelW = Math.min(540, this.width - 40);
        int left = (this.width - panelW) / 2;
        int startY = this.height - 134;
        for (int i = 0; i < choiceLabels.length; i++) {
            final int act = choiceActions[i];
            int row = i / 2;
            int col = i % 2;
            int btnW = (panelW - 12) / 2;
            this.addRenderableWidget(Button.builder(Component.literal(choiceLabels[i]), b -> handleAction(act))
                .bounds(left + col * (btnW + 12), startY + row * 26, btnW, 22).build());
        }
    }

    private void handleAction(int action) {
        switch (action) {
            case 1 -> {
                SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.DialogueChoiceC2S("emul_intro", 1));
                onClose();
            }
            case 2 -> {
                onClose();
                SLFCutsceneEngine.startCutscene("opening_anime_prologue");
            }
            case 3 -> {
                SLFDialogueScreen next = new SLFDialogueScreen("emul_tips");
                next.speaker = "Emul — Controls Tip";
                next.body = "Combat: RMB = Weapon Skill · R = Vorpal Dash · G = Twin Moon Ultimate · Z = Sky Parry · C = Vorpal Tempest · X = Lock-On. Menus: K = Skill Tree · J = Story Journal · F = Talk to NPC · F6 = RPG Camera · M = Soundtrack!";
                next.choiceLabels = new String[] { "Got it!" };
                next.choiceActions = new int[] { 0 };
                Minecraft.getInstance().setScreen(next);
            }
            case 4 -> {
                SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.DialogueChoiceC2S("emul_rabituza", 4));
                onClose();
                SLFCutsceneEngine.startCutscene("act4_rabituza_portal");
            }
            case 5 -> {
                onClose();
                SLFVysacheForgeScreen.open();
            }
            case 6 -> {
                SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.DialogueChoiceC2S("spawn_boss", 1));
                onClose();
            }
            case 7 -> {
                SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.DialogueChoiceC2S("spawn_boss", 2));
                onClose();
            }
            case 8 -> {
                SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.DialogueChoiceC2S("spawn_boss", 3));
                onClose();
            }
            default -> onClose();
        }
    }

    @Override
    public void tick() {
        super.tick();
        tickAge++;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int panelW = Math.min(540, this.width - 40);
        int left = (this.width - panelW) / 2;
        int top = this.height - 210;
        g.fill(left - 8, top - 8, left + panelW + 8, this.height - 62, 0xEA080D18);
        g.fill(left - 8, top - 8, left + panelW + 8, top - 6, accent);
        SLFCutsceneEngine.drawPortrait(g, left + 2, top + 6, 52, portraitKind, accent);
        g.drawString(this.font, speaker, left + 68, top + 6, accent, true);
        int chars = Math.min(body.length(), tickAge * 4 + 12);
        g.drawWordWrap(this.font, Component.literal(body.substring(0, chars)), left + 68, top + 20, panelW - 76, 0xFFF2F6FA);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

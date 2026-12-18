package com.shangrilafrontier.client;

import com.shangrilafrontier.core.SLFSkillTree;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SLFSkillTreeScreen extends Screen {
    public SLFSkillTreeScreen() {
        super(Component.literal("Vorpal Skill Tree"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new SLFSkillTreeScreen());
    }

    @Override
    protected void init() {
        int colW = Math.min(185, (this.width - 60) / 3);
        int startX = (this.width - colW * 3 - 24) / 2;
        SLFSkillTree.Branch[] branches = SLFSkillTree.Branch.values();
        for (int bi = 0; bi < branches.length; bi++) {
            SLFSkillTree.Branch br = branches[bi];
            int cx = startX + bi * (colW + 12);
            int row = 0;
            for (SLFSkillTree.SkillNode node : SLFSkillTree.NODES) {
                if (node.branch() != br) continue;
                int cy = 84 + row * 68;
                boolean unlocked = SLFClientState.hasSkill(node.id());
                boolean reqMet = node.requires().isEmpty() || SLFClientState.hasSkill(node.requires());
                String label = unlocked ? "\u2713 " + node.name() : node.name() + " (" + node.cost() + " SP)";
                Button btn = Button.builder(Component.literal(label), b -> {
                    SLFNetwork.CHANNEL.sendToServer(new SLFNetwork.UnlockSkillC2S(node.id()));
                    this.rebuildWidgets();
                }).bounds(cx, cy, colW, 24).build();
                btn.active = !unlocked && reqMet && SLFClientState.skillPoints >= node.cost();
                this.addRenderableWidget(btn);
                row++;
            }
        }
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(this.width / 2 - 50, this.height - 36, 100, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        this.renderBackground(g);
        g.fill(16, 16, this.width - 16, this.height - 16, 0xCC0A121F);
        g.fill(16, 16, this.width - 16, 18, 0xFF4BE4FF);
        g.drawCenteredString(this.font, "\u00a7bSHANGRI-LA FRONTIER — SKILL TREE", this.width / 2, 28, 0xFFFFFFFF);
        g.drawCenteredString(this.font, "Level " + SLFClientState.level + "  |  Available Skill Points: " + SLFClientState.skillPoints, this.width / 2, 42, 0xFFFFC95C);

        int colW = Math.min(185, (this.width - 60) / 3);
        int startX = (this.width - colW * 3 - 24) / 2;
        SLFSkillTree.Branch[] branches = SLFSkillTree.Branch.values();
        for (int bi = 0; bi < branches.length; bi++) {
            SLFSkillTree.Branch br = branches[bi];
            int cx = startX + bi * (colW + 12);
            g.drawCenteredString(this.font, br.title, cx + colW / 2, 64, br.accentColor);
            int row = 0;
            for (SLFSkillTree.SkillNode node : SLFSkillTree.NODES) {
                if (node.branch() != br) continue;
                int cy = 84 + row * 68;
                g.drawWordWrap(this.font, Component.literal(node.desc()), cx + 2, cy + 28, colW - 4, 0xFFB8CCE0);
                row++;
            }
        }
        super.render(g, mouseX, mouseY, pt);
    }

    @Override public boolean isPauseScreen() { return false; }
}

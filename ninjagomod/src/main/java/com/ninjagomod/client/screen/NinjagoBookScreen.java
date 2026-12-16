package com.ninjagomod.client.screen;

import com.ninjagomod.client.ClientPacketHandler;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.data.NinjagoSkill;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.network.C2SBookActionPacket;
import com.ninjagomod.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class NinjagoBookScreen extends Screen {
    private enum Tab {
        ELEMENTS("Elements"),
        SKILL_TREE("Skill Tree"),
        WEAPONS_FORGE("4-Arms & Forge"),
        QUESTS_REALMS("Quests & Realms");

        final String label;
        Tab(String label) { this.label = label; }
    }

    private Tab currentTab = Tab.ELEMENTS;
    private int panelX, panelY, panelW, panelH;

    public NinjagoBookScreen() {
        super(Component.literal("Book of Spinjitzu"));
    }

    @Override
    protected void init() {
        super.init();
        this.panelW = Math.min(340, this.width - 24);
        this.panelH = Math.min(230, this.height - 24);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        rebuildTabWidgets();
    }

    private void switchTab(Tab tab) {
        this.currentTab = tab;
        rebuildTabWidgets();
    }

    private void rebuildTabWidgets() {
        this.clearWidgets();

        // Top tab bar
        int tabW = (panelW - 20) / 4;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            String label = (t == currentTab ? "> " : "") + t.label;
            addRenderableWidget(Button.builder(Component.literal(label), b -> switchTab(t))
                    .bounds(panelX + 8 + i * (tabW + 1), panelY + 22, tabW, 18)
                    .build());
        }

        // Close button
        addRenderableWidget(Button.builder(Component.literal("X"), b -> onClose())
                .bounds(panelX + panelW - 24, panelY + 4, 18, 16)
                .build());

        PlayerNinjagoData data = ClientPacketHandler.getLocalData();
        int bodyY = panelY + 48;

        switch (currentTab) {
            case ELEMENTS -> buildElementsTab(data, bodyY);
            case SKILL_TREE -> buildSkillTreeTab(data, bodyY);
            case WEAPONS_FORGE -> buildWeaponsTab(data, bodyY);
            case QUESTS_REALMS -> buildQuestsTab(data, bodyY);
        }
    }

    private void buildElementsTab(PlayerNinjagoData data, int bodyY) {
        NinjagoElement[] list = {
                NinjagoElement.FIRE,
                NinjagoElement.LIGHTNING,
                NinjagoElement.EARTH,
                NinjagoElement.ICE,
                NinjagoElement.GOLDEN
        };
        int btnW = (panelW - 24) / 2;
        for (int i = 0; i < list.length; i++) {
            NinjagoElement el = list[i];
            int col = i % 2;
            int row = i / 2;
            int x = panelX + 10 + col * (btnW + 4);
            int y = bodyY + 14 + row * 34;
            int w = (i == 4) ? panelW - 20 : btnW;

            boolean active = data.getActiveElement() == el;
            boolean unlocked = data.hasElement(el);
            String prefix = active ? "[ACTIVE] " : (unlocked ? "[OWNED] " : "Attune: ");
            addRenderableWidget(Button.builder(Component.literal(prefix + el.getDisplayName()), b -> {
                ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.SELECT_ELEMENT, el.getId()));
            }).bounds(x, y, w, 24).build());
        }
    }

    private void buildSkillTreeTab(PlayerNinjagoData data, int bodyY) {
        NinjagoSkill[] skills = NinjagoSkill.values();
        int colW = (panelW - 24) / 2;
        for (int i = 0; i < skills.length; i++) {
            NinjagoSkill sk = skills[i];
            int col = i % 2;
            int row = i / 2;
            int x = panelX + 10 + col * (colW + 4);
            int y = bodyY + 14 + row * 48;

            boolean owned = data.hasSkill(sk);
            String label = owned
                    ? "[OK] " + sk.getDisplayName()
                    : sk.getDisplayName() + " (" + sk.getCost() + " MP)";
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.UNLOCK_SKILL, sk.getId()));
            }).bounds(x, y, colW, 20).build());
        }
    }

    private void buildWeaponsTab(PlayerNinjagoData data, int bodyY) {
        int fullW = panelW - 20;
        String armsText = data.isFourArmsActive() ? "Four-Arms Technique: ON (Click to Turn Off)" : "Activate Four-Arms Technique";
        addRenderableWidget(Button.builder(Component.literal(armsText), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.TOGGLE_FOUR_ARMS, ""));
        }).bounds(panelX + 10, bodyY + 14, fullW, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Merge 4 Golden Weapons -> Golden Mega-Weapon"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.MERGE_WEAPONS, ""));
        }).bounds(panelX + 10, bodyY + 42, fullW, 22).build());

        addRenderableWidget(Button.builder(Component.literal("Split Golden Mega-Weapon -> 4 Golden Weapons"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.SPLIT_MEGA_WEAPON, ""));
        }).bounds(panelX + 10, bodyY + 70, fullW, 22).build());
    }

    private void buildQuestsTab(PlayerNinjagoData data, int bodyY) {
        int halfW = (panelW - 24) / 2;
        addRenderableWidget(Button.builder(Component.literal("Travel: Ninjago Monastery"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.TRAVEL_DIMENSION, "overworld"));
            onClose();
        }).bounds(panelX + 10, bodyY + 96, halfW, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Travel: Underworld"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.TRAVEL_DIMENSION, "underworld"));
            onClose();
        }).bounds(panelX + 14 + halfW, bodyY + 96, halfW, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Travel: Never-Realm"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.TRAVEL_DIMENSION, "never_realm"));
            onClose();
        }).bounds(panelX + 10, bodyY + 120, halfW, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Travel: Dark Island (Boss)"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.TRAVEL_DIMENSION, "dark_island"));
            onClose();
        }).bounds(panelX + 14 + halfW, bodyY + 120, halfW, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Summon Master Wu Nearby"), b -> {
            ModNetwork.CHANNEL.sendToServer(new C2SBookActionPacket(C2SBookActionPacket.Action.SUMMON_WU, ""));
            onClose();
        }).bounds(panelX + 10, bodyY + 146, panelW - 20, 20).build());
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        renderBackground(gfx);

        // Ninjago Scroll & Gold Frame
        gfx.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, 0xFFD97706);
        gfx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE0B101B);
        gfx.fill(panelX, panelY, panelX + panelW, panelY + 20, 0xFF171E2E);

        PlayerNinjagoData data = ClientPacketHandler.getLocalData();
        gfx.drawString(this.font, "Book of Spinjitzu  |  Mastery Points: " + data.getMasteryPoints(),
                panelX + 8, panelY + 6, 0xFFFACC15, true);

        int bodyY = panelY + 48;
        if (currentTab == Tab.ELEMENTS) {
            gfx.drawString(this.font, "Active Element: " + data.getActiveElement().getDisplayName(),
                    panelX + 10, bodyY, data.getActiveElement().getPrimaryColor(), false);
            gfx.drawString(this.font, "Attune all 4 elements to awaken Golden Power!",
                    panelX + 10, bodyY + 126, 0xFFCBD5E1, false);
        } else if (currentTab == Tab.SKILL_TREE) {
            gfx.drawString(this.font, "Mastery XP: " + data.getMasteryXp() + "/100  (Defeat mobs or train!)",
                    panelX + 10, bodyY, 0xFFFACC15, false);
            NinjagoSkill[] skills = NinjagoSkill.values();
            int colW = (panelW - 24) / 2;
            for (int i = 0; i < skills.length; i++) {
                int col = i % 2;
                int row = i / 2;
                int x = panelX + 10 + col * (colW + 4);
                int y = bodyY + 36 + row * 48;
                String desc = skills[i].getDescription();
                if (desc.length() > 32) desc = desc.substring(0, 31) + "..";
                gfx.drawString(this.font, desc, x, y, 0xFF94A3B8, false);
            }
        } else if (currentTab == Tab.WEAPONS_FORGE) {
            gfx.drawString(this.font, "Four-Arms lets you wield all 4 Golden Weapons & fire Quad-Barrage!",
                    panelX + 10, bodyY, 0xFFE2E8F0, false);
            gfx.drawString(this.font, "Keys: [R] Blast  [Z] Dash  [G] Ultimate  [C] Spinjitzu  [RMB] Weapon",
                    panelX + 10, bodyY + 104, 0xFFFACC15, false);
        } else if (currentTab == Tab.QUESTS_REALMS) {
            gfx.drawString(this.font, data.getQuestStage().getTitle(), panelX + 10, bodyY, 0xFFFACC15, true);
            gfx.drawWordWrap(this.font, Component.literal(data.getQuestStage().getObjective()),
                    panelX + 10, bodyY + 14, panelW - 20, 0xFFE2E8F0);
            String rescued = String.format("Rescued: Kai[%s]  Cole[%s]  Zane[%s]  Jay[%s]  Garmadon[%s]",
                    data.isRescuedKai() ? "X" : " ",
                    data.isRescuedCole() ? "X" : " ",
                    data.isRescuedZane() ? "X" : " ",
                    data.isRescuedJay() ? "X" : " ",
                    data.isGarmadonDefeated() ? "X" : " ");
            gfx.drawString(this.font, rescued, panelX + 10, bodyY + 52, 0xFF38BDF8, false);
            gfx.drawString(this.font, "Realm Gate Quick Travel:", panelX + 10, bodyY + 82, 0xFFFBBF24, false);
        }

        super.render(gfx, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

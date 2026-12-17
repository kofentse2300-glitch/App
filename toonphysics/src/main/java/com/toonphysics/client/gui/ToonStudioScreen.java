package com.toonphysics.client.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.toonphysics.client.ClientCartoonState;
import com.toonphysics.core.AnimationClip;
import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.Keyframe;
import com.toonphysics.core.MobRigConfig;
import com.toonphysics.core.PartTransform;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.network.UpdateStudioConfigC2SPacket;
import com.toonphysics.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

import java.util.List;

/**
 * Dedicated Mob Body-Part Rearranger & Full Animation Studio GUI.
 * Features a live 360-degree draggable 3D entity preview, real-time part offsets/rotations/
 * scales/visibility/wobble/swapping/presets, full rubber-hose animation sliders, custom
 * keyframe sequence editor, JSON clipboard import/export, and server sync.
 */
public class ToonStudioScreen extends Screen {
    private static final int TAB_QUICK = 0;
    private static final int TAB_PARTS = 1;
    private static final int TAB_ANIM = 2;
    private static final int TAB_KEYS = 3;

    private final LivingEntity target;
    private final String entityKey;
    private final String speciesKey;
    private List<String> partNames;

    private int activeTab = TAB_QUICK;
    private int scope = UpdateStudioConfigC2SPacket.SCOPE_ENTITY; // ENTITY or SPECIES for rigs
    private int animScope = UpdateStudioConfigC2SPacket.SCOPE_GLOBAL;

    private MobRigConfig editRig;
    private AnimationProfile editProfile;
    private String selectedPart = "head";
    private int partScroll = 0;
    private int selectedClipIdx = 0;
    private int selectedKeyIdx = 0;

    private float previewYaw = 28.0F;
    private boolean draggingPreview = false;
    private String statusMsg = "";

    private int panelX, panelY, panelW = 468, panelH = 266;
    private int prevX, prevY, prevW = 112, prevH = 156;

    public ToonStudioScreen(LivingEntity target) {
        super(Component.translatable("screen.toonphysics.studio"));
        this.target = target;
        this.entityKey = target.getUUID().toString();
        this.speciesKey = ClientCartoonState.speciesKey(target);
        this.partNames = ClientCartoonState.getDiscoveredParts(target);
        if (!partNames.isEmpty()) this.selectedPart = partNames.get(0);
        loadDrafts();
    }

    private void loadDrafts() {
        MobRigConfig base = (scope == UpdateStudioConfigC2SPacket.SCOPE_ENTITY)
                ? ClientCartoonState.entityRigs.get(entityKey)
                : ClientCartoonState.speciesRigs.get(speciesKey);
        this.editRig = base == null ? new MobRigConfig() : base.copy();
        if (animScope == UpdateStudioConfigC2SPacket.SCOPE_GLOBAL) {
            this.editProfile = ClientCartoonState.globalProfile.copy();
        } else {
            this.editProfile = editRig.animationProfile != null
                    ? editRig.animationProfile.copy()
                    : ClientCartoonState.globalProfile.copy();
        }
        pushLivePreview();
    }

    private void pushLivePreview() {
        ClientCartoonState.previewTargetKey = (scope == UpdateStudioConfigC2SPacket.SCOPE_ENTITY) ? entityKey : speciesKey;
        ClientCartoonState.previewRig = editRig;
        if (activeTab == TAB_QUICK || activeTab == TAB_ANIM || activeTab == TAB_KEYS) {
            ClientCartoonState.previewProfile = editProfile;
            if (animScope == UpdateStudioConfigC2SPacket.SCOPE_GLOBAL && activeTab != TAB_QUICK) {
                ClientCartoonState.previewTargetKey = "";
            }
        } else {
            ClientCartoonState.previewProfile = null;
        }
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GUI_CLICK.get(), 1.0F));
    }

    @Override
    protected void init() {
        super.init();
        clearWidgets();
        panelW = Math.min(468, this.width - 12);
        panelH = Math.min(266, this.height - 12);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        prevX = panelX + 10;
        prevY = panelY + 28;
        partNames = ClientCartoonState.getDiscoveredParts(target);
        if (!partNames.isEmpty() && !partNames.contains(selectedPart)) {
            selectedPart = partNames.get(0);
        }

        // Left column: Scope toggle below 3D preview
        String scopeLbl = scope == UpdateStudioConfigC2SPacket.SCOPE_ENTITY ? "Scope: This Mob" : "Scope: Species";
        addRenderableWidget(Button.builder(Component.literal(scopeLbl), b -> {
            scope = (scope == UpdateStudioConfigC2SPacket.SCOPE_ENTITY)
                    ? UpdateStudioConfigC2SPacket.SCOPE_SPECIES
                    : UpdateStudioConfigC2SPacket.SCOPE_ENTITY;
            loadDrafts();
            playClick();
            rebuildWidgets();
        }).bounds(prevX, prevY + prevH + 6, prevW, 18).build());

        // Bottom left: Save & Close
        addRenderableWidget(Button.builder(Component.literal("Save & Sync"), b -> {
            saveAndSync();
            playClick();
            statusMsg = "Saved & synced!";
        }).bounds(prevX, panelY + panelH - 46, prevW, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(prevX, panelY + panelH - 25, prevW, 18).build());

        // Top navigation tabs on right area
        int rx = prevX + prevW + 10;
        int rw = panelW - prevW - 30;
        int tw = (rw - 9) / 4;
        addRenderableWidget(Button.builder(Component.literal(activeTab == TAB_QUICK ? "[Quick]" : "Quick"), b -> {
            activeTab = TAB_QUICK; pushLivePreview(); playClick(); rebuildWidgets();
        }).bounds(rx, panelY + 26, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(activeTab == TAB_PARTS ? "[Parts]" : "Parts"), b -> {
            activeTab = TAB_PARTS; pushLivePreview(); playClick(); rebuildWidgets();
        }).bounds(rx + tw + 3, panelY + 26, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(activeTab == TAB_ANIM ? "[Anim]" : "Anim"), b -> {
            activeTab = TAB_ANIM; pushLivePreview(); playClick(); rebuildWidgets();
        }).bounds(rx + (tw + 3) * 2, panelY + 26, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(activeTab == TAB_KEYS ? "[Keys]" : "Keys"), b -> {
            activeTab = TAB_KEYS; pushLivePreview(); playClick(); rebuildWidgets();
        }).bounds(rx + (tw + 3) * 3, panelY + 26, tw, 18).build());

        int cy = panelY + 50;
        if (activeTab == TAB_QUICK) {
            buildQuickTab(rx, cy, rw);
        } else if (activeTab == TAB_PARTS) {
            buildPartsTab(rx, cy, rw);
        } else if (activeTab == TAB_ANIM) {
            buildAnimTab(rx, cy, rw);
        } else {
            buildKeysTab(rx, cy, rw);
        }
        pushLivePreview();
    }

    private void buildQuickTab(int rx, int cy, int rw) {
        String[][] presets = {
            {"Normal", "normal"}, {"Bobblehead", "bobblehead"},
            {"Giant Arms", "giant_arms"}, {"Noodle Legs", "noodle_legs"},
            {"Upside-Down", "upside_down"}, {"Picasso", "picasso"},
            {"Floater", "floating"}, {"Scramble!", "scramble"}
        };
        int bw = (rw - 6) / 2;
        for (int i = 0; i < presets.length; i++) {
            String label = presets[i][0];
            String id = presets[i][1];
            int bx = rx + (i % 2) * (bw + 6);
            int by = cy + (i / 2) * 21;
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                editRig = MobRigConfig.applyPreset(id, partNames, System.nanoTime());
                pushLivePreview();
                playClick();
                statusMsg = label + "!";
            }).bounds(bx, by, bw, 19).build());
        }
        int sy = cy + 94;
        addRenderableWidget(new FloatSlider(rx, sy, rw, 18, "Cartooniness", 0.0F, 2.8F, editProfile.squashIntensity, "x", v -> {
            editProfile.squashIntensity = v;
            editProfile.locomotiveLean = v;
            editProfile.overshoot = v;
            pushLivePreview();
        }));
        addRenderableWidget(new FloatSlider(rx, sy + 22, rw, 18, "Bounciness", 0.0F, 2.4F, editProfile.idleBounceAmp, "x", v -> {
            editProfile.idleBounceAmp = v;
            editProfile.springDamping = CartoonMath.clamp(14.0F - v * 3.8F, 3.5F, 18.0F);
            pushLivePreview();
        }));
        addRenderableWidget(new FloatSlider(rx, sy + 44, rw, 18, "Noodle Bend", 0.0F, 2.4F, editProfile.noodleFactor, "x", v -> {
            editProfile.noodleFactor = v;
            editProfile.headBobble = v;
            pushLivePreview();
        }));
        String[] styles = {"classic", "slapstick", "stepped", "subtle", "vanilla"};
        addRenderableWidget(Button.builder(Component.literal("Style: " + editProfile.stepMode.label), b -> {
            int next = (editProfile.stepMode.ordinal() + 1) % CartoonMath.StepMode.values().length;
            editProfile.stepMode = CartoonMath.StepMode.byOrdinal(next);
            pushLivePreview();
            playClick();
            rebuildWidgets();
        }).bounds(rx, sy + 68, bw, 19).build());
        addRenderableWidget(Button.builder(Component.literal("MAX SLAPSTICK!"), b -> {
            editProfile = AnimationProfile.preset("slapstick");
            pushLivePreview();
            playClick();
            statusMsg = "MAX SLAPSTICK!";
            rebuildWidgets();
        }).bounds(rx + bw + 6, sy + 68, bw, 19).build());
    }

    private void buildPartsTab(int rx, int cy, int rw) {
        int listW = 92;
        int maxVis = 8;
        partScroll = Math.max(0, Math.min(partScroll, Math.max(0, partNames.size() - maxVis)));
        for (int i = 0; i < maxVis; i++) {
            int idx = partScroll + i;
            if (idx >= partNames.size()) break;
            String pn = partNames.get(idx);
            String label = pn.equals(selectedPart) ? ("> " + trim(pn, 10)) : trim(pn, 12);
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                selectedPart = pn;
                playClick();
                rebuildWidgets();
            }).bounds(rx, cy + i * 19, listW, 17).build());
        }
        if (partNames.size() > maxVis) {
            addRenderableWidget(Button.builder(Component.literal("Up"), b -> {
                partScroll = Math.max(0, partScroll - 3); rebuildWidgets();
            }).bounds(rx, cy + maxVis * 19 + 2, 44, 16).build());
            addRenderableWidget(Button.builder(Component.literal("Down"), b -> {
                partScroll = Math.min(partNames.size() - maxVis, partScroll + 3); rebuildWidgets();
            }).bounds(rx + 48, cy + maxVis * 19 + 2, 44, 16).build());
        }

        int sx = rx + listW + 8;
        int sw = rw - listW - 8;
        int colW = (sw - 4) / 2;
        PartTransform pt = editRig.getOrCreate(selectedPart);

        addRenderableWidget(new FloatSlider(sx, cy, colW, 17, "Off X", -24, 24, pt.offX, "", v -> pt.offX = v));
        addRenderableWidget(new FloatSlider(sx + colW + 4, cy, colW, 17, "Rot X", -180, 180, pt.rotX, "d", v -> pt.rotX = v));
        addRenderableWidget(new FloatSlider(sx, cy + 20, colW, 17, "Off Y", -24, 24, pt.offY, "", v -> pt.offY = v));
        addRenderableWidget(new FloatSlider(sx + colW + 4, cy + 20, colW, 17, "Rot Y", -180, 180, pt.rotY, "d", v -> pt.rotY = v));
        addRenderableWidget(new FloatSlider(sx, cy + 40, colW, 17, "Off Z", -24, 24, pt.offZ, "", v -> pt.offZ = v));
        addRenderableWidget(new FloatSlider(sx + colW + 4, cy + 40, colW, 17, "Rot Z", -180, 180, pt.rotZ, "d", v -> pt.rotZ = v));
        addRenderableWidget(new FloatSlider(sx, cy + 60, colW, 17, "Scale X", 0.1F, 3.5F, pt.scaleX, "x", v -> pt.scaleX = v));
        addRenderableWidget(new FloatSlider(sx + colW + 4, cy + 60, colW, 17, "Scale Y", 0.1F, 3.5F, pt.scaleY, "x", v -> pt.scaleY = v));
        addRenderableWidget(new FloatSlider(sx, cy + 80, colW, 17, "Scale Z", 0.1F, 3.5F, pt.scaleZ, "x", v -> pt.scaleZ = v));

        // Swap target cycler
        String swapLbl = "Swap: " + (pt.swapTarget == null || pt.swapTarget.isEmpty() ? "None" : trim(pt.swapTarget, 8));
        addRenderableWidget(Button.builder(Component.literal(swapLbl), b -> {
            if (partNames.size() >= 2) {
                int cur = partNames.indexOf(pt.swapTarget);
                if (cur < 0) {
                    pt.swapTarget = partNames.get(0).equals(selectedPart) ? partNames.get(1) : partNames.get(0);
                } else if (cur >= partNames.size() - 1) {
                    pt.swapTarget = "";
                } else {
                    String nxt = partNames.get(cur + 1);
                    pt.swapTarget = nxt.equals(selectedPart) ? "" : nxt;
                }
            }
            playClick();
            rebuildWidgets();
        }).bounds(sx + colW + 4, cy + 80, colW, 17).build());

        // Toggles: Visible, Wobble, Reset Part, Reset All
        int qw = (sw - 6) / 3;
        addRenderableWidget(Button.builder(Component.literal(pt.visible ? "Vis: ON" : "Vis: OFF"), b -> {
            pt.visible = !pt.visible; playClick(); rebuildWidgets();
        }).bounds(sx, cy + 102, qw, 17).build());
        addRenderableWidget(Button.builder(Component.literal(pt.wobble ? "Wob: ON" : "Wob: Off"), b -> {
            pt.wobble = !pt.wobble; playClick(); rebuildWidgets();
        }).bounds(sx + qw + 3, cy + 102, qw, 17).build());
        addRenderableWidget(Button.builder(Component.literal("Reset Part"), b -> {
            editRig.parts.remove(selectedPart); playClick(); rebuildWidgets();
        }).bounds(sx + (qw + 3) * 2, cy + 102, qw, 17).build());

        // Presets
        String[][] presets = {
                {"Bobblehead", "bobblehead"}, {"Picasso", "picasso"}, {"Upside-Down", "upside_down"},
                {"Tiny Head", "tiny_head"}, {"Floating", "floating"}, {"Scramble!", "scramble"}
        };
        int pw = (sw - 6) / 3;
        for (int i = 0; i < presets.length; i++) {
            String lbl = presets[i][0];
            String id = presets[i][1];
            addRenderableWidget(Button.builder(Component.literal(lbl), b -> {
                AnimationProfile kept = editRig.animationProfile;
                editRig = MobRigConfig.applyPreset(id, partNames, System.nanoTime());
                editRig.animationProfile = kept;
                pushLivePreview();
                playClick();
                rebuildWidgets();
            }).bounds(sx + (i % 3) * (pw + 3), cy + 132 + (i / 3) * 20, pw, 18).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Reset All Parts"), b -> {
            editRig.parts.clear();
            playClick();
            rebuildWidgets();
        }).bounds(sx, cy + 178, sw, 18).build());
    }

    private void buildAnimTab(int rx, int cy, int rw) {
        int colW = (rw - 6) / 2;
        AnimationProfile p = editProfile;

        addRenderableWidget(new FloatSlider(rx, cy, colW, 17, "Squash", 0, 3.0F, p.squashIntensity, "x", v -> p.squashIntensity = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy, colW, 17, "Hose Bend", 0, 2.5F, p.noodleFactor, "x", v -> p.noodleFactor = v));
        addRenderableWidget(new FloatSlider(rx, cy + 20, colW, 17, "Stiffness", 30, 500, p.springStiffness, "", v -> p.springStiffness = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy + 20, colW, 17, "Damping", 1.5F, 30, p.springDamping, "", v -> p.springDamping = v));
        addRenderableWidget(new FloatSlider(rx, cy + 40, colW, 17, "Run Lean", 0, 2.5F, p.locomotiveLean, "x", v -> p.locomotiveLean = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy + 40, colW, 17, "Wheel Spd", 0.2F, 3.5F, p.wheelSpinSpeed, "x", v -> p.wheelSpinSpeed = v));
        addRenderableWidget(new FloatSlider(rx, cy + 60, colW, 17, "Idle Bob", 0, 2.5F, p.idleBounceAmp, "x", v -> p.idleBounceAmp = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy + 60, colW, 17, "Bob Freq", 0.4F, 5.0F, p.idleBounceFreq, "Hz", v -> p.idleBounceFreq = v));
        addRenderableWidget(new FloatSlider(rx, cy + 80, colW, 17, "Overshoot", 0, 2.5F, p.overshoot, "x", v -> p.overshoot = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy + 80, colW, 17, "Head Bob", 0, 2.5F, p.headBobble, "x", v -> p.headBobble = v));

        int tw = (rw - 6) / 3;
        addRenderableWidget(Button.builder(Component.literal(p.stepMode.label), b -> {
            p.stepMode = CartoonMath.StepMode.byOrdinal(p.stepMode.ordinal() + 1);
            playClick(); rebuildWidgets();
        }).bounds(rx, cy + 104, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(p.wheelLegsEnabled ? "Wheels: ON" : "Wheels: Off"), b -> {
            p.wheelLegsEnabled = !p.wheelLegsEnabled;
            playClick(); rebuildWidgets();
        }).bounds(rx + tw + 3, cy + 104, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(animScope == 0 ? "Target: Global" : "Target: Rig"), b -> {
            animScope = (animScope == 0) ? scope : 0;
            loadDrafts(); playClick(); rebuildWidgets();
        }).bounds(rx + (tw + 3) * 2, cy + 104, tw, 18).build());

        // Presets row
        String[][] presets = {
                {"Classic", "classic"}, {"Slapstick", "slapstick"}, {"12fps", "stepped"},
                {"Subtle", "subtle"}, {"Vanilla", "vanilla"}
        };
        int pw = (rw - 12) / 5;
        for (int i = 0; i < presets.length; i++) {
            String lbl = presets[i][0];
            String id = presets[i][1];
            addRenderableWidget(Button.builder(Component.literal(lbl), b -> {
                editProfile = AnimationProfile.preset(id);
                pushLivePreview(); playClick(); rebuildWidgets();
            }).bounds(rx + i * (pw + 3), cy + 132, pw, 18).build());
        }

        // JSON Export / Import + HUD toggle
        addRenderableWidget(Button.builder(Component.literal("Copy JSON"), b -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(editProfile.toJson());
            statusMsg = "Copied animation JSON";
            playClick();
        }).bounds(rx, cy + 158, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Paste JSON"), b -> {
            String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
            AnimationProfile parsed = AnimationProfile.fromJson(clip);
            if (parsed != null) {
                editProfile = parsed;
                pushLivePreview();
                statusMsg = "Imported JSON!";
                rebuildWidgets();
            } else {
                statusMsg = "Invalid clipboard JSON";
            }
            playClick();
        }).bounds(rx + tw + 3, cy + 158, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal(p.showHudHints ? "HUD: ON" : "HUD: Off"), b -> {
            p.showHudHints = !p.showHudHints; playClick(); rebuildWidgets();
        }).bounds(rx + (tw + 3) * 2, cy + 158, tw, 18).build());
    }

    private void buildKeysTab(int rx, int cy, int rw) {
        List<AnimationClip> clips = editProfile.clips;
        int tw = (rw - 6) / 3;
        addRenderableWidget(Button.builder(Component.literal("+ Wave Clip"), b -> {
            clips.add(AnimationProfile.createSampleWaveClip());
            selectedClipIdx = clips.size() - 1;
            selectedKeyIdx = 0;
            playClick(); rebuildWidgets();
        }).bounds(rx, cy, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+ Blank Clip"), b -> {
            AnimationClip c = new AnimationClip("Clip " + (clips.size() + 1), "always", selectedPart, 20.0F);
            c.keyframes.add(new Keyframe(0.0F, 0, 0, -20, 0, 1.0F, CartoonMath.Easing.EASE_IN_OUT));
            c.keyframes.add(new Keyframe(0.5F, 0, 0, 20, -1.5F, 1.1F, CartoonMath.Easing.EASE_IN_OUT));
            clips.add(c);
            selectedClipIdx = clips.size() - 1;
            selectedKeyIdx = 0;
            playClick(); rebuildWidgets();
        }).bounds(rx + tw + 3, cy, tw, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Delete Clip"), b -> {
            if (!clips.isEmpty()) {
                clips.remove(Math.min(selectedClipIdx, clips.size() - 1));
                selectedClipIdx = Math.max(0, selectedClipIdx - 1);
                selectedKeyIdx = 0;
            }
            playClick(); rebuildWidgets();
        }).bounds(rx + (tw + 3) * 2, cy, tw, 18).build());

        if (clips.isEmpty()) return;
        selectedClipIdx = Math.max(0, Math.min(selectedClipIdx, clips.size() - 1));
        AnimationClip clip = clips.get(selectedClipIdx);

        addRenderableWidget(Button.builder(Component.literal("Clip " + (selectedClipIdx + 1) + "/" + clips.size() + ": " + clip.name), b -> {
            selectedClipIdx = (selectedClipIdx + 1) % clips.size();
            selectedKeyIdx = 0;
            playClick(); rebuildWidgets();
        }).bounds(rx, cy + 24, rw - 68, 18).build());
        addRenderableWidget(Button.builder(Component.literal(clip.enabled ? "ON" : "OFF"), b -> {
            clip.enabled = !clip.enabled; playClick(); rebuildWidgets();
        }).bounds(rx + rw - 64, cy + 24, 64, 18).build());

        String[] states = {"always", "idle", "walk", "run", "air"};
        addRenderableWidget(Button.builder(Component.literal("State: " + clip.stateTrigger), b -> {
            int i = java.util.Arrays.asList(states).indexOf(clip.stateTrigger);
            clip.stateTrigger = states[(i + 1) % states.length];
            playClick(); rebuildWidgets();
        }).bounds(rx, cy + 46, tw, 17).build());
        addRenderableWidget(Button.builder(Component.literal("Part: " + trim(clip.partName, 8)), b -> {
            if (!partNames.isEmpty()) {
                int i = partNames.indexOf(clip.partName);
                clip.partName = partNames.get((i + 1) % partNames.size());
            }
            playClick(); rebuildWidgets();
        }).bounds(rx + tw + 3, cy + 46, tw, 17).build());
        addRenderableWidget(new FloatSlider(rx + (tw + 3) * 2, cy + 46, tw, 17, "Len", 4, 120, clip.durationTicks, "t",
                v -> clip.durationTicks = v));

        // Keyframe selector
        if (clip.keyframes.isEmpty()) {
            clip.keyframes.add(new Keyframe(0.0F, 0, 0, 0, 0, 1.0F, CartoonMath.Easing.EASE_IN_OUT));
        }
        selectedKeyIdx = Math.max(0, Math.min(selectedKeyIdx, clip.keyframes.size() - 1));
        Keyframe kf = clip.keyframes.get(selectedKeyIdx);

        addRenderableWidget(Button.builder(Component.literal("Key " + (selectedKeyIdx + 1) + "/" + clip.keyframes.size()), b -> {
            selectedKeyIdx = (selectedKeyIdx + 1) % clip.keyframes.size();
            playClick(); rebuildWidgets();
        }).bounds(rx, cy + 72, tw, 17).build());
        addRenderableWidget(Button.builder(Component.literal("+ Add Key"), b -> {
            clip.keyframes.add(new Keyframe(Math.min(1.0F, kf.time + 0.25F), kf.rotX, kf.rotY, kf.rotZ, kf.offY, kf.scaleY, kf.easing));
            selectedKeyIdx = clip.keyframes.size() - 1;
            playClick(); rebuildWidgets();
        }).bounds(rx + tw + 3, cy + 72, tw, 17).build());
        addRenderableWidget(Button.builder(Component.literal("- Del Key"), b -> {
            if (clip.keyframes.size() > 1) {
                clip.keyframes.remove(selectedKeyIdx);
                selectedKeyIdx = Math.max(0, selectedKeyIdx - 1);
            }
            playClick(); rebuildWidgets();
        }).bounds(rx + (tw + 3) * 2, cy + 72, tw, 17).build());

        int colW = (rw - 6) / 2;
        addRenderableWidget(new FloatSlider(rx, cy + 96, colW, 17, "Time", 0, 1, kf.time, "", v -> kf.time = v));
        addRenderableWidget(Button.builder(Component.literal("Ease: " + kf.easing.name()), b -> {
            kf.easing = CartoonMath.Easing.byOrdinal(kf.easing.ordinal() + 1);
            playClick(); rebuildWidgets();
        }).bounds(rx + colW + 6, cy + 96, colW, 17).build());
        addRenderableWidget(new FloatSlider(rx, cy + 116, colW, 17, "Rot X", -180, 180, kf.rotX, "d", v -> kf.rotX = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy + 116, colW, 17, "Rot Z", -180, 180, kf.rotZ, "d", v -> kf.rotZ = v));
        addRenderableWidget(new FloatSlider(rx, cy + 136, colW, 17, "Off Y", -12, 12, kf.offY, "", v -> kf.offY = v));
        addRenderableWidget(new FloatSlider(rx + colW + 6, cy + 136, colW, 17, "Scale Y", 0.3F, 2.5F, kf.scaleY, "x", v -> kf.scaleY = v));
    }

    private void saveAndSync() {
        String key = (scope == UpdateStudioConfigC2SPacket.SCOPE_ENTITY) ? entityKey : speciesKey;
        if (animScope != UpdateStudioConfigC2SPacket.SCOPE_GLOBAL) {
            editRig.animationProfile = editProfile.copy();
        } else {
            ToonNetwork.CHANNEL.sendToServer(new UpdateStudioConfigC2SPacket(
                    UpdateStudioConfigC2SPacket.SCOPE_GLOBAL, "global", editProfile.toTag()));
        }
        ToonNetwork.CHANNEL.sendToServer(new UpdateStudioConfigC2SPacket(scope, key, editRig.toTag()));
    }

    private static String trim(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + ".";
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= prevX && mx <= prevX + prevW && my >= prevY && my <= prevY + prevH) {
            draggingPreview = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingPreview) {
            previewYaw -= (float) dx * 1.4F;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingPreview = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        pushLivePreview();

        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF216181E);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF3A4150);

        String titleStr = "Toon Studio — " + target.getName().getString();
        g.drawString(font, titleStr, panelX + 10, panelY + 10, 0xFFF7F1E1, false);
        if (!statusMsg.isEmpty()) {
            g.drawString(font, statusMsg, panelX + panelW - font.width(statusMsg) - 12, panelY + 10, 0xFFFFBC12, false);
        }

        // Warm studio 3D viewport box
        g.fill(prevX, prevY, prevX + prevW, prevY + prevH, 0xFFF1EBD9);
        g.renderOutline(prevX - 1, prevY - 1, prevW + 2, prevH + 2, 0xFF1D4ED8);
        renderEntityPreview(g, prevX + prevW / 2, prevY + prevH - 22, 46, previewYaw, target);
        g.drawCenteredString(font, "Drag to spin", prevX + prevW / 2, prevY + prevH - 12, 0xFF475569);

        if (activeTab == TAB_PARTS) {
            g.drawString(font, "Presets", prevX + prevW + 110, panelY + 171, 0xFFCBD5E1, false);
        } else if (activeTab == TAB_KEYS && editProfile.clips.isEmpty()) {
            g.drawString(font, "Click + Wave Clip to add a custom animation loop.", prevX + prevW + 12, panelY + 86, 0xFFCBD5E1, false);
        }

        super.render(g, mx, my, pt);
    }

    private void renderEntityPreview(GuiGraphics g, int cx, int cy, int scale, float yawDeg, LivingEntity entity) {
        g.enableScissor(prevX, prevY, prevX + prevW, prevY + prevH);
        float fit = scale / Math.max(1.0F, Math.max(entity.getBbHeight() / 1.9F, entity.getBbWidth() / 0.9F));
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 120.0);
        ps.scale(fit, fit, -fit);
        ps.mulPose(Axis.ZP.rotationDegrees(180.0F));
        ps.mulPose(Axis.YP.rotationDegrees(yawDeg));

        float oldBody = entity.yBodyRot;
        float oldBodyO = entity.yBodyRotO;
        float oldY = entity.getYRot();
        float oldYO = entity.yRotO;
        float oldX = entity.getXRot();
        float oldHead = entity.yHeadRot;
        float oldHeadO = entity.yHeadRotO;
        entity.yBodyRot = 180.0F;
        entity.yBodyRotO = 180.0F;
        entity.setYRot(180.0F);
        entity.yRotO = 180.0F;
        entity.setXRot(0.0F);
        entity.yHeadRot = 180.0F;
        entity.yHeadRotO = 180.0F;

        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher disp = Minecraft.getInstance().getEntityRenderDispatcher();
        disp.overrideCameraOrientation(new Quaternionf().rotateX((float) Math.toRadians(12.0)));
        disp.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> disp.render(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F, ps, g.bufferSource(), 0xF000F0));
        g.flush();
        disp.setRenderShadow(true);

        entity.yBodyRot = oldBody;
        entity.yBodyRotO = oldBodyO;
        entity.setYRot(oldY);
        entity.yRotO = oldYO;
        entity.setXRot(oldX);
        entity.yHeadRot = oldHead;
        entity.yHeadRotO = oldHeadO;

        ps.popPose();
        Lighting.setupFor3DItems();
        g.disableScissor();
    }

    @Override
    public void removed() {
        super.removed();
        ClientCartoonState.clearPreview();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

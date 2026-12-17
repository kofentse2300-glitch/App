package com.rigstudio.client;

import com.rigstudio.ai.GeminiAnimationClient;
import com.rigstudio.ai.GeminiConfig;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.BlendMode;
import com.rigstudio.data.BoneMirror;
import com.rigstudio.data.BoneTransform;
import com.rigstudio.data.EasingType;
import com.rigstudio.data.Keyframe;
import com.rigstudio.data.RigState;
import com.rigstudio.network.RigNetwork;
import com.rigstudio.network.SyncClipPacket;
import com.rigstudio.network.UpdateRigStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Floating in-world 3D rigging and keyframe animation studio.
 * Keeps the central viewport transparent so the live rigged mob or player renders directly in-world
 * while surrounded by a bone hierarchy, transform/clips/Gemini inspector, and scrubbing timeline.
 */
public final class RigStudioScreen extends Screen {
    private enum ToolMode {
        MOVE("Move"),
        ROTATE("Rotate"),
        SCALE("Scale");

        final String label;

        ToolMode(String label) {
            this.label = label;
        }
    }

    private enum InspectorTab {
        POSE,
        CLIPS,
        AI
    }

    private static final int COL_PANEL = 0xE612161F;
    private static final int COL_HEADER = 0xF20D1017;
    private static final int COL_BORDER = 0xFF2B3445;
    private static final int COL_ROW_ALT = 0xFF171C27;
    private static final int COL_ROW_SEL = 0xFF2A3548;
    private static final int COL_ACCENT = 0xFFF5B038;
    private static final int COL_TEXT = 0xFFE5EAF2;
    private static final int COL_MUTED = 0xFF8E9BB0;
    private static final int COL_X = 0xFFEF5350;
    private static final int COL_Y = 0xFF4ADE80;
    private static final int COL_Z = 0xFF60A5FA;

    private static final int TOP_H = 24;
    private static final int TIMELINE_H = 88;
    private static final int MAX_UNDO = 30;

    private int targetEntityId;
    private RigState rigState;
    private AnimationClip clip;
    private float currentTick = 0.0F;
    private boolean playing = false;
    private boolean autoKey = true;
    private ToolMode toolMode = ToolMode.ROTATE;
    private InspectorTab activeTab = InspectorTab.POSE;
    private String selectedBone = "root";
    private EasingType currentEasing = EasingType.EASE_IN_OUT;
    private Map<String, BoneTransform> livePose = new LinkedHashMap<>();
    private boolean livePoseDirty = false;
    private Map<String, BoneTransform> copiedPose = null;
    private int selectedStateSlotIdx = 0; // "always", "idle", "walk", "jump", "attack"

    private final Deque<AnimationClip> undoStack = new ArrayDeque<>();
    private final Deque<AnimationClip> redoStack = new ArrayDeque<>();

    // Layout bounds
    private int leftW;
    private int rightW;
    private int rightX;
    private int panelBottom;
    private int boneListTop;
    private int boneListBottom;
    private int clipListTop;
    private int clipListBottom;
    private int timelineX;
    private int timelineW;
    private int rulerTop;
    private int tracksTop;
    private int boneScroll = 0;
    private int clipScroll = 0;

    // Drag states
    private boolean draggingOrbit = false;
    private boolean draggingPose = false;
    private boolean draggingScrub = false;
    private boolean poseDragPushedUndo = false;
    private String draggingKeyBone = null;
    private int draggingKeyTick = -1;

    // Widget groups
    private final List<AbstractWidget> poseWidgets = new ArrayList<>();
    private final List<AbstractWidget> clipsWidgets = new ArrayList<>();
    private final List<AbstractWidget> aiWidgets = new ArrayList<>();

    // Dynamic widgets needing text/value updates
    private Button btnRigToggle;
    private Button btnFreeze;
    private Button btnBlend;
    private Button btnTabPose;
    private Button btnTabClips;
    private Button btnTabAi;
    private Button btnToolMove;
    private Button btnToolRot;
    private Button btnToolScale;
    private StudioSliderWidget sliderX;
    private StudioSliderWidget sliderY;
    private StudioSliderWidget sliderZ;
    private Button btnEasing;
    private Button btnPlay;
    private Button btnLoop;
    private Button btnAutoKey;
    private Button btnDuration;
    private Button btnSpeed;
    private Button btnHoldEnd;
    private Button btnStateSlot;
    private EditBox clipNameBox;

    // Gemini AI tab state & widgets
    private EditBox apiKeyBox;
    private EditBox modelBox;
    private MultiLineEditBox promptBox;
    private Button btnShowKey;
    private Button btnAiGenerate;
    private Button btnAiRefine;
    private Button btnAiTest;
    private boolean showApiKey = false;
    private boolean aiBusy = false;
    private String aiStatus = "";
    private String draftApiKey = "";
    private String draftModel = "";
    private String draftPrompt = "";
    private int aiStatusColor = COL_MUTED;
    private int aiTickCounter = 0;

    // Short status feedback toast
    private String toastMessage = "";
    private long toastUntilMs = 0L;

    public RigStudioScreen(LivingEntity initialTarget) {
        super(Component.translatable("screen.rigstudio.title"));
        RigClipStorage.ensureLoaded();
        GeminiConfig.load();
        this.targetEntityId = initialTarget.getId();
        this.rigState = ClientRigManager.getState(this.targetEntityId);
        if (!this.rigState.rigged) {
            this.rigState.rigged = true;
            pushRigState();
        }

        AnimationClip initial = null;
        if (this.rigState.activeClip != null && !this.rigState.activeClip.isBlank()) {
            initial = RigClipStorage.getClip(this.rigState.activeClip);
        }
        if (initial == null) {
            initial = RigClipStorage.getClip("wave_hello");
        }
        if (initial == null) {
            initial = new AnimationClip("my_animation", 40, true, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        }
        this.clip = initial.copy();
        this.livePose = this.clip.evaluate(0.0F);
        this.draftApiKey = GeminiConfig.getApiKey();
        this.draftModel = GeminiConfig.getModel();
        this.aiStatus = GeminiConfig.hasApiKey()
                ? "API key saved locally (" + GeminiConfig.getModel() + ")."
                : "Paste your Gemini API key below (saved locally on your PC).";

        StudioCameraController.enter(initialTarget);
        syncPreviewToManager();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics) {
        // Keep the live 3D Minecraft world completely clear in the center viewport.
    }

    private LivingEntity getTarget() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        Entity e = mc.level.getEntity(targetEntityId);
        return e instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    private void computeLayout() {
        this.leftW = Mth.clamp(this.width / 5, 112, 146);
        this.rightW = Mth.clamp(this.width / 4, 144, 178);
        this.rightX = this.width - this.rightW;
        this.panelBottom = this.height - TIMELINE_H;
        this.boneListTop = TOP_H + 80;
        this.boneListBottom = this.panelBottom - 6;
        this.timelineX = 92;
        this.timelineW = Math.max(80, this.width - this.timelineX - 12);
        this.rulerTop = this.panelBottom + 24;
        this.tracksTop = this.panelBottom + 38;
    }

    @Override
    protected void init() {
        if (apiKeyBox != null) {
            draftApiKey = apiKeyBox.getValue();
        }
        if (modelBox != null) {
            draftModel = modelBox.getValue();
        }
        if (promptBox != null) {
            draftPrompt = promptBox.getValue();
        }
        if (clipNameBox != null && !clipNameBox.getValue().isBlank()) {
            clip.name = AnimationClip.sanitizeName(clipNameBox.getValue());
        }

        clearWidgets();
        poseWidgets.clear();
        clipsWidgets.clear();
        aiWidgets.clear();
        computeLayout();

        // Top bar Done button
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(this.width - 52, 4, 46, 16).build());

        // Left panel controls
        int lx = 6;
        int lw = this.leftW - 12;
        int halfL = (lw - 3) / 2;
        addRenderableWidget(Button.builder(Component.literal("Self"), b -> switchTargetToSelf())
                .bounds(lx, TOP_H + 6, halfL, 16).build());
        addRenderableWidget(Button.builder(Component.literal("Nearest"), b -> switchTargetToNearest())
                .bounds(lx + halfL + 3, TOP_H + 6, lw - halfL - 3, 16).build());

        btnRigToggle = addRenderableWidget(Button.builder(Component.literal("Rig: On"), b -> toggleRigged())
                .bounds(lx, TOP_H + 25, halfL, 16).build());
        btnFreeze = addRenderableWidget(Button.builder(Component.literal("Freeze"), b -> toggleFreeze())
                .bounds(lx + halfL + 3, TOP_H + 25, lw - halfL - 3, 16).build());

        btnBlend = addRenderableWidget(Button.builder(Component.literal("Mode: Override"), b -> toggleBlendMode())
                .bounds(lx, TOP_H + 44, lw, 16).build());

        // Right panel tabs
        int rx = this.rightX + 6;
        int rw = this.rightW - 12;
        int tabW = (rw - 4) / 3;
        btnTabPose = addRenderableWidget(Button.builder(Component.literal("Pose"), b -> setActiveTab(InspectorTab.POSE))
                .bounds(rx, TOP_H + 6, tabW, 16).build());
        btnTabClips = addRenderableWidget(Button.builder(Component.literal("Clips"), b -> setActiveTab(InspectorTab.CLIPS))
                .bounds(rx + tabW + 2, TOP_H + 6, tabW, 16).build());
        btnTabAi = addRenderableWidget(Button.builder(Component.literal("Gemini AI"), b -> setActiveTab(InspectorTab.AI))
                .bounds(rx + (tabW + 2) * 2, TOP_H + 6, rw - (tabW + 2) * 2, 16).build());

        initPoseTab(rx, rw);
        initClipsTab(rx, rw);
        initAiTab(rx, rw);
        initTimelineBar();

        setActiveTab(this.activeTab);
        refreshButtonLabels();
        refreshSlidersFromPose();
    }

    private void initPoseTab(int rx, int rw) {
        int y = TOP_H + 30;
        int third = (rw - 4) / 3;
        int half = (rw - 3) / 2;

        btnToolMove = addPose(Button.builder(Component.literal("Move"), b -> setToolMode(ToolMode.MOVE))
                .bounds(rx, y, third, 16).build());
        btnToolRot = addPose(Button.builder(Component.literal("Rot"), b -> setToolMode(ToolMode.ROTATE))
                .bounds(rx + third + 2, y, third, 16).build());
        btnToolScale = addPose(Button.builder(Component.literal("Scale"), b -> setToolMode(ToolMode.SCALE))
                .bounds(rx + (third + 2) * 2, y, rw - (third + 2) * 2, 16).build());
        y += 28;

        sliderX = addPose(new StudioSliderWidget(rx, y, rw, 16, "X", COL_X, -180, 180, 0, "°", 1,
                v -> onAxisSliderChanged(0, (float) v)));
        y += 19;
        sliderY = addPose(new StudioSliderWidget(rx, y, rw, 16, "Y", COL_Y, -180, 180, 0, "°", 1,
                v -> onAxisSliderChanged(1, (float) v)));
        y += 19;
        sliderZ = addPose(new StudioSliderWidget(rx, y, rw, 16, "Z", COL_Z, -180, 180, 0, "°", 1,
                v -> onAxisSliderChanged(2, (float) v)));
        y += 22;

        btnEasing = addPose(Button.builder(Component.literal("Ease: Ease In-Out"), b -> cycleEasing())
                .bounds(rx, y, rw, 16).build());
        y += 20;

        addPose(Button.builder(Component.literal("+ Key"), b -> insertSelectedBoneKeyframe())
                .bounds(rx, y, half, 16).build());
        addPose(Button.builder(Component.literal("Key All"), b -> insertAllBoneKeyframes())
                .bounds(rx + half + 3, y, rw - half - 3, 16).build());
        y += 19;

        addPose(Button.builder(Component.literal("Del Key"), b -> deleteSelectedBoneKeyframe())
                .bounds(rx, y, half, 16).build());
        addPose(Button.builder(Component.literal("Reset Bone"), b -> resetSelectedBone())
                .bounds(rx + half + 3, y, rw - half - 3, 16).build());
        y += 22;

        addPose(Button.builder(Component.literal("Mirror L/R"), b -> mirrorSelectedBone())
                .bounds(rx, y, rw, 16).build());
        y += 19;

        addPose(Button.builder(Component.literal("Copy Pose"), b -> copyPose())
                .bounds(rx, y, half, 16).build());
        addPose(Button.builder(Component.literal("Paste Pose"), b -> pastePose())
                .bounds(rx + half + 3, y, rw - half - 3, 16).build());
        y += 19;

        addPose(Button.builder(Component.literal("Undo"), b -> undo())
                .bounds(rx, y, half, 16).build());
        addPose(Button.builder(Component.literal("Redo"), b -> redo())
                .bounds(rx + half + 3, y, rw - half - 3, 16).build());
    }

    private void initClipsTab(int rx, int rw) {
        int y = TOP_H + 30;
        int saveW = 42;
        clipNameBox = addClips(new EditBox(this.font, rx, y, rw - saveW - 3, 16, Component.literal("Clip Name")));
        clipNameBox.setMaxLength(48);
        clipNameBox.setValue(clip.name);
        addClips(Button.builder(Component.literal("Save"), b -> saveCurrentClip())
                .bounds(rx + rw - saveW, y, saveW, 16).build());
        y += 20;

        int stepW = 24;
        int durW = rw - stepW * 2 - 4;
        addClips(Button.builder(Component.literal("-10"), b -> adjustDuration(-10))
                .bounds(rx, y, stepW, 16).build());
        btnDuration = addClips(Button.builder(Component.literal("40t"), b -> adjustDuration(0))
                .bounds(rx + stepW + 2, y, durW, 16).build());
        addClips(Button.builder(Component.literal("+10"), b -> adjustDuration(10))
                .bounds(rx + stepW + 2 + durW + 2, y, stepW, 16).build());
        y += 19;

        int half = (rw - 3) / 2;
        btnSpeed = addClips(Button.builder(Component.literal("Spd: 1.0x"), b -> cycleSpeed())
                .bounds(rx, y, half, 16).build());
        btnHoldEnd = addClips(Button.builder(Component.literal("Hold: Off"), b -> toggleHoldEnd())
                .bounds(rx + half + 3, y, rw - half - 3, 16).build());
        y += 19;

        addClips(Button.builder(Component.literal("Play Live"), b -> playLiveOnEntity())
                .bounds(rx, y, half, 16).build());
        addClips(Button.builder(Component.literal("Stop Live"), b -> stopLiveOnEntity())
                .bounds(rx + half + 3, y, rw - half - 3, 16).build());
        y += 19;

        int bindW = 40;
        btnStateSlot = addClips(Button.builder(Component.literal("State: idle"), b -> cycleStateSlot())
                .bounds(rx, y, rw - bindW - 3, 16).build());
        addClips(Button.builder(Component.literal("Bind"), b -> bindCurrentClipToState())
                .bounds(rx + rw - bindW, y, bindW, 16).build());
        y += 19;

        int third = (rw - 4) / 3;
        addClips(Button.builder(Component.literal("Slot 1"), b -> assignQuickSlot(0))
                .bounds(rx, y, third, 15).build());
        addClips(Button.builder(Component.literal("Slot 2"), b -> assignQuickSlot(1))
                .bounds(rx + third + 2, y, third, 15).build());
        addClips(Button.builder(Component.literal("Slot 3"), b -> assignQuickSlot(2))
                .bounds(rx + (third + 2) * 2, y, rw - (third + 2) * 2, 15).build());
        y += 18;

        addClips(Button.builder(Component.literal("New"), b -> createNewClip())
                .bounds(rx, y, third, 15).build());
        addClips(Button.builder(Component.literal("Delete"), b -> deleteCurrentClip())
                .bounds(rx + third + 2, y, third, 15).build());
        addClips(Button.builder(Component.literal("Sync"), b -> syncCurrentClipToServer())
                .bounds(rx + (third + 2) * 2, y, rw - (third + 2) * 2, 15).build());
        y += 28;

        this.clipListTop = y;
        this.clipListBottom = this.panelBottom - 6;
    }

    private void initAiTab(int rx, int rw) {
        int y = TOP_H + 38;
        apiKeyBox = addAi(new EditBox(this.font, rx, y, rw, 16, Component.literal("Gemini API Key")));
        apiKeyBox.setMaxLength(200);
        apiKeyBox.setValue(draftApiKey);
        apiKeyBox.setFormatter((text, firstIdx) -> showApiKey
                ? FormattedCharSequence.forward(text, Style.EMPTY)
                : FormattedCharSequence.forward("*".repeat(text.length()), Style.EMPTY));
        y += 19;

        int q = (rw - 6) / 4;
        addAi(Button.builder(Component.literal("Paste"), b -> pasteApiKeyFromClipboard())
                .bounds(rx, y, q, 15).build());
        btnShowKey = addAi(Button.builder(Component.literal(showApiKey ? "Hide" : "Show"), b -> toggleShowApiKey())
                .bounds(rx + q + 2, y, q, 15).build());
        addAi(Button.builder(Component.literal("Save"), b -> saveGeminiConfig())
                .bounds(rx + (q + 2) * 2, y, q, 15).build());
        btnAiTest = addAi(Button.builder(Component.literal("Test"), b -> testGeminiKey())
                .bounds(rx + (q + 2) * 3, y, rw - (q + 2) * 3, 15).build());
        y += 28;

        int nextW = 36;
        modelBox = addAi(new EditBox(this.font, rx, y, rw - nextW - 3, 16, Component.literal("Model")));
        modelBox.setMaxLength(80);
        modelBox.setValue(draftModel.isBlank() ? GeminiConfig.DEFAULT_MODEL : draftModel);
        addAi(Button.builder(Component.literal("Next"), b -> {
            String next = GeminiConfig.nextModelPreset(modelBox.getValue());
            modelBox.setValue(next);
            draftModel = next;
        }).bounds(rx + rw - nextW, y, nextW, 16).build());
        y += 28;

        int promptH = Mth.clamp(this.panelBottom - y - 92, 34, 72);
        promptBox = addAi(new MultiLineEditBox(
                this.font, rx, y, rw, promptH,
                Component.literal("Describe animation..."),
                Component.literal("Prompt")
        ));
        promptBox.setCharacterLimit(600);
        promptBox.setValue(draftPrompt);
        y += promptH + 4;

        // Quick prompt buttons
        addAi(Button.builder(Component.literal("Wave"), b -> setPrompt("Friendly energetic wave with a slight torso lean and cheerful head tilt"))
                .bounds(rx, y, q, 15).build());
        addAi(Button.builder(Component.literal("Flip"), b -> setPrompt("Athletic crouch anticipation into a crisp airborne backflip and stable landing"))
                .bounds(rx + q + 2, y, q, 15).build());
        addAi(Button.builder(Component.literal("Slash"), b -> setPrompt("Heavy heroic sword slash: wide wind-up, fast diagonal strike, follow-through recovery"))
                .bounds(rx + (q + 2) * 2, y, q, 15).build());
        addAi(Button.builder(Component.literal("Dance"), b -> setPrompt("Smooth rhythmic looping dance groove with alternating arms and buoyant bounce"))
                .bounds(rx + (q + 2) * 3, y, rw - (q + 2) * 3, 15).build());
        y += 18;

        int half = (rw - 3) / 2;
        btnAiGenerate = addAi(Button.builder(Component.literal("Generate"), b -> runGemini(false))
                .bounds(rx, y, half, 17).build());
        btnAiRefine = addAi(Button.builder(Component.literal("Refine"), b -> runGemini(true))
                .bounds(rx + half + 3, y, rw - half - 3, 17).build());
    }

    private void initTimelineBar() {
        int y = this.panelBottom + 4;
        int x = 6;
        addRenderableWidget(Button.builder(Component.literal("|<"), b -> setTick(0))
                .bounds(x, y, 22, 16).build());
        x += 24;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> jumpToNeighborKey(-1))
                .bounds(x, y, 18, 16).build());
        x += 20;
        btnPlay = addRenderableWidget(Button.builder(Component.literal("Play"), b -> togglePlayPreview())
                .bounds(x, y, 42, 16).build());
        x += 44;
        addRenderableWidget(Button.builder(Component.literal(">"), b -> jumpToNeighborKey(1))
                .bounds(x, y, 18, 16).build());
        x += 20;
        addRenderableWidget(Button.builder(Component.literal(">|"), b -> setTick(clip.durationTicks))
                .bounds(x, y, 22, 16).build());
        x += 26;
        btnLoop = addRenderableWidget(Button.builder(Component.literal("Loop: On"), b -> toggleLoop())
                .bounds(x, y, 56, 16).build());
        x += 58;
        btnAutoKey = addRenderableWidget(Button.builder(Component.literal("Auto: On"), b -> toggleAutoKey())
                .bounds(x, y, 56, 16).build());
    }

    private <T extends AbstractWidget> T addPose(T w) {
        poseWidgets.add(w);
        return addRenderableWidget(w);
    }

    private <T extends AbstractWidget> T addClips(T w) {
        clipsWidgets.add(w);
        return addRenderableWidget(w);
    }

    private <T extends AbstractWidget> T addAi(T w) {
        aiWidgets.add(w);
        return addRenderableWidget(w);
    }

    private void setActiveTab(InspectorTab tab) {
        this.activeTab = tab;
        for (AbstractWidget w : poseWidgets) {
            w.visible = (tab == InspectorTab.POSE);
        }
        for (AbstractWidget w : clipsWidgets) {
            w.visible = (tab == InspectorTab.CLIPS);
        }
        for (AbstractWidget w : aiWidgets) {
            w.visible = (tab == InspectorTab.AI);
        }
        if (btnTabPose != null) {
            btnTabPose.active = (tab != InspectorTab.POSE);
            btnTabClips.active = (tab != InspectorTab.CLIPS);
            btnTabAi.active = (tab != InspectorTab.AI);
        }
    }

    private void setToolMode(ToolMode mode) {
        this.toolMode = mode;
        refreshButtonLabels();
        refreshSlidersFromPose();
    }

    private void refreshButtonLabels() {
        if (btnRigToggle != null) {
            btnRigToggle.setMessage(Component.literal(rigState.rigged ? "Rig: On" : "Rig: Off"));
        }
        if (btnFreeze != null) {
            btnFreeze.setMessage(Component.literal(rigState.frozen ? "Unfreeze" : "Freeze"));
        }
        if (btnBlend != null) {
            btnBlend.setMessage(Component.literal("Mode: " + clip.blendMode.getLabel()));
        }
        if (btnToolMove != null) {
            btnToolMove.active = toolMode != ToolMode.MOVE;
            btnToolRot.active = toolMode != ToolMode.ROTATE;
            btnToolScale.active = toolMode != ToolMode.SCALE;
        }
        if (btnEasing != null) {
            btnEasing.setMessage(Component.literal("Ease: " + currentEasing.getLabel()));
        }
        if (btnPlay != null) {
            btnPlay.setMessage(Component.literal(playing ? "Pause" : "Play"));
        }
        if (btnLoop != null) {
            btnLoop.setMessage(Component.literal(clip.loop ? "Loop: On" : "Loop: Off"));
        }
        if (btnAutoKey != null) {
            btnAutoKey.setMessage(Component.literal(autoKey ? "Auto: On" : "Auto: Off"));
        }
        if (btnDuration != null) {
            btnDuration.setMessage(Component.literal(clip.durationTicks + "t"));
        }
        if (btnSpeed != null) {
            btnSpeed.setMessage(Component.literal(String.format(Locale.ROOT, "Spd: %.2gx", clip.speed)));
        }
        if (btnHoldEnd != null) {
            btnHoldEnd.setMessage(Component.literal(clip.holdEnd ? "Hold: On" : "Hold: Off"));
        }
        if (btnStateSlot != null) {
            String slot = RigState.STATE_SLOTS.get(selectedStateSlotIdx);
            String bound = rigState.getStateClip(slot);
            String text = "State: " + slot + (bound.isBlank() ? "" : "*");
            btnStateSlot.setMessage(Component.literal(text));
        }
        if (btnAiGenerate != null) {
            btnAiGenerate.active = !aiBusy;
            btnAiRefine.active = !aiBusy;
            btnAiTest.active = !aiBusy;
            btnAiGenerate.setMessage(Component.literal(aiBusy ? "Working..." : "Generate"));
        }
    }

    private BoneTransform getSelectedBoneTransform() {
        return livePose.computeIfAbsent(selectedBone, k -> clip.evaluateBone(k, currentTick));
    }

    private void refreshSlidersFromPose() {
        if (sliderX == null) {
            return;
        }
        BoneTransform t = getSelectedBoneTransform();
        Keyframe kf = clip.getKeyframeAt(selectedBone, Math.round(currentTick));
        if (kf != null) {
            currentEasing = kf.easing;
            if (btnEasing != null) {
                btnEasing.setMessage(Component.literal("Ease: " + currentEasing.getLabel()));
            }
        }
        switch (toolMode) {
            case ROTATE -> {
                sliderX.configure(-360, 360, t.rx, "°", 1);
                sliderY.configure(-360, 360, t.ry, "°", 1);
                sliderZ.configure(-360, 360, t.rz, "°", 1);
            }
            case MOVE -> {
                double range = "root".equals(selectedBone) ? 48.0 : 24.0;
                sliderX.configure(-range, range, t.px, "", 1);
                sliderY.configure(-range, range, t.py, "", 1);
                sliderZ.configure(-range, range, t.pz, "", 1);
            }
            case SCALE -> {
                sliderX.configure(0.1, 3.0, t.sx, "x", 2);
                sliderY.configure(0.1, 3.0, t.sy, "x", 2);
                sliderZ.configure(0.1, 3.0, t.sz, "x", 2);
            }
        }
    }

    private void onAxisSliderChanged(int axis, float value) {
        if (playing) {
            playing = false;
            refreshButtonLabels();
        }
        BoneTransform t = getSelectedBoneTransform();
        switch (toolMode) {
            case ROTATE -> {
                if (axis == 0) t.rx = value;
                else if (axis == 1) t.ry = value;
                else t.rz = value;
            }
            case MOVE -> {
                if (axis == 0) t.px = value;
                else if (axis == 1) t.py = value;
                else t.pz = value;
            }
            case SCALE -> {
                if (axis == 0) t.sx = value;
                else if (axis == 1) t.sy = value;
                else t.sz = value;
            }
        }
        t.clampInPlace();
        livePoseDirty = true;
        if (autoKey) {
            clip.setKeyframe(selectedBone, Math.round(currentTick), t, currentEasing);
        }
        syncPreviewToManager();
    }

    private void pushUndo() {
        undoStack.push(clip.copy());
        while (undoStack.size() > MAX_UNDO) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    private void undo() {
        if (undoStack.isEmpty()) {
            toast("Nothing to undo");
            return;
        }
        redoStack.push(clip.copy());
        clip = undoStack.pop();
        if (clipNameBox != null) {
            clipNameBox.setValue(clip.name);
        }
        reevaluateLivePose();
        refreshButtonLabels();
        toast("Undid change");
    }

    private void redo() {
        if (redoStack.isEmpty()) {
            toast("Nothing to redo");
            return;
        }
        undoStack.push(clip.copy());
        clip = redoStack.pop();
        if (clipNameBox != null) {
            clipNameBox.setValue(clip.name);
        }
        reevaluateLivePose();
        refreshButtonLabels();
        toast("Redid change");
    }

    private void setTick(float tick) {
        this.currentTick = Mth.clamp(tick, 0.0F, (float) clip.durationTicks);
        reevaluateLivePose();
    }

    private void reevaluateLivePose() {
        this.livePose = this.clip.evaluate(this.currentTick);
        this.livePoseDirty = false;
        refreshSlidersFromPose();
        syncPreviewToManager();
    }

    private void syncPreviewToManager() {
        ClientRigManager.setStudioPreview(
                targetEntityId,
                rigState.rigged ? clip : null,
                currentTick,
                livePoseDirty ? livePose : null,
                selectedBone
        );
    }

    private void pushRigState() {
        rigState.blendMode = clip != null ? clip.blendMode : BlendMode.OVERRIDE;
        ClientRigManager.updateRemoteState(targetEntityId, rigState);
        RigNetwork.sendToServer(new UpdateRigStatePacket(targetEntityId, rigState));
    }

    private void switchTargetToSelf() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            switchTarget(p);
        }
    }

    private void switchTargetToNearest() {
        LocalPlayer p = Minecraft.getInstance().player;
        LivingEntity nearest = RigStudioClient.findNearestMob(p, 24.0D);
        if (nearest != null) {
            switchTarget(nearest);
        } else {
            toast("No mob within 24 blocks");
        }
    }

    private void switchTarget(LivingEntity next) {
        this.targetEntityId = next.getId();
        this.rigState = ClientRigManager.getState(this.targetEntityId);
        if (!this.rigState.rigged) {
            this.rigState.rigged = true;
            pushRigState();
        }
        this.selectedBone = "root";
        this.boneScroll = 0;
        StudioCameraController.enter(next);
        reevaluateLivePose();
        refreshButtonLabels();
        toast("Target: " + next.getDisplayName().getString());
    }

    private void toggleRigged() {
        rigState.rigged = !rigState.rigged;
        if (!rigState.rigged) {
            rigState.frozen = false;
            rigState.playing = false;
        }
        pushRigState();
        syncPreviewToManager();
        refreshButtonLabels();
        toast(rigState.rigged ? "Rig enabled" : "Rig removed");
    }

    private void toggleFreeze() {
        rigState.rigged = true;
        rigState.frozen = !rigState.frozen;
        pushRigState();
        refreshButtonLabels();
        toast(rigState.frozen ? "Mob AI frozen" : "Mob AI unfrozen");
    }

    private void toggleBlendMode() {
        pushUndo();
        clip.blendMode = clip.blendMode.toggle();
        pushRigState();
        syncPreviewToManager();
        refreshButtonLabels();
    }

    private void togglePlayPreview() {
        playing = !playing;
        if (playing && currentTick >= clip.durationTicks && !clip.loop) {
            currentTick = 0.0F;
        }
        refreshButtonLabels();
    }

    private void toggleLoop() {
        pushUndo();
        clip.loop = !clip.loop;
        refreshButtonLabels();
    }

    private void toggleAutoKey() {
        autoKey = !autoKey;
        refreshButtonLabels();
    }

    private void cycleEasing() {
        currentEasing = currentEasing.next();
        int t = Math.round(currentTick);
        Keyframe kf = clip.getKeyframeAt(selectedBone, t);
        if (kf != null) {
            pushUndo();
            kf.easing = currentEasing;
        }
        refreshButtonLabels();
    }

    private void insertSelectedBoneKeyframe() {
        pushUndo();
        int t = Math.round(currentTick);
        clip.setKeyframe(selectedBone, t, getSelectedBoneTransform(), currentEasing);
        livePoseDirty = false;
        syncPreviewToManager();
        toast("Keyed " + selectedBone + " at t=" + t);
    }

    private void insertAllBoneKeyframes() {
        pushUndo();
        int t = Math.round(currentTick);
        List<ModelRigInspector.BoneEntry> bones = ClientRigManager.getKnownBones(targetEntityId);
        for (ModelRigInspector.BoneEntry b : bones) {
            BoneTransform bt = livePose.getOrDefault(b.name, clip.evaluateBone(b.name, currentTick));
            clip.setKeyframe(b.name, t, bt, currentEasing);
        }
        livePoseDirty = false;
        syncPreviewToManager();
        toast("Keyed all " + bones.size() + " bones at t=" + t);
    }

    private void deleteSelectedBoneKeyframe() {
        int t = Math.round(currentTick);
        if (!clip.hasKeyframeAt(selectedBone, t)) {
            toast("No key on " + selectedBone + " at t=" + t);
            return;
        }
        pushUndo();
        clip.removeKeyframe(selectedBone, t);
        reevaluateLivePose();
        toast("Removed key at t=" + t);
    }

    private void resetSelectedBone() {
        pushUndo();
        BoneTransform zero = BoneTransform.identity();
        livePose.put(selectedBone, zero);
        livePoseDirty = true;
        if (autoKey) {
            clip.setKeyframe(selectedBone, Math.round(currentTick), zero, currentEasing);
        }
        refreshSlidersFromPose();
        syncPreviewToManager();
        toast("Reset " + selectedBone);
    }

    private void mirrorSelectedBone() {
        String opposite = BoneMirror.mirrorBoneName(selectedBone);
        if (opposite.equals(selectedBone)) {
            toast("No left/right mirror for " + selectedBone);
            return;
        }
        pushUndo();
        BoneTransform mirrored = BoneMirror.mirrorTransform(getSelectedBoneTransform());
        livePose.put(opposite, mirrored);
        clip.setKeyframe(opposite, Math.round(currentTick), mirrored, currentEasing);
        livePoseDirty = true;
        syncPreviewToManager();
        toast("Mirrored to " + opposite);
    }

    private void copyPose() {
        copiedPose = new LinkedHashMap<>();
        for (Map.Entry<String, BoneTransform> e : livePose.entrySet()) {
            copiedPose.put(e.getKey(), e.getValue().copy());
        }
        toast("Copied pose (" + copiedPose.size() + " bones)");
    }

    private void pastePose() {
        if (copiedPose == null || copiedPose.isEmpty()) {
            toast("No pose copied");
            return;
        }
        pushUndo();
        int t = Math.round(currentTick);
        for (Map.Entry<String, BoneTransform> e : copiedPose.entrySet()) {
            livePose.put(e.getKey(), e.getValue().copy());
            clip.setKeyframe(e.getKey(), t, e.getValue(), currentEasing);
        }
        livePoseDirty = false;
        refreshSlidersFromPose();
        syncPreviewToManager();
        toast("Pasted pose at t=" + t);
    }

    private void jumpToNeighborKey(int dir) {
        TreeSet<Integer> ticks = clip.getAllKeyframeTicks();
        if (ticks.isEmpty()) {
            return;
        }
        int cur = Math.round(currentTick);
        Integer target = dir < 0 ? ticks.lower(cur) : ticks.higher(cur);
        if (target == null) {
            target = dir < 0 ? ticks.first() : ticks.last();
        }
        setTick(target);
    }

    private void saveCurrentClip() {
        if (clipNameBox != null) {
            clip.name = AnimationClip.sanitizeName(clipNameBox.getValue());
            clipNameBox.setValue(clip.name);
        }
        if (RigClipStorage.saveClip(clip)) {
            syncCurrentClipToServer();
            toast("Saved " + clip.name + ".json");
        } else {
            toast("Failed to save clip");
        }
    }

    private void adjustDuration(int delta) {
        if (delta == 0) {
            return;
        }
        pushUndo();
        clip.durationTicks = AnimationClip.clampDuration(clip.durationTicks + delta);
        clip.sortAndClampTracks();
        if (currentTick > clip.durationTicks) {
            currentTick = clip.durationTicks;
        }
        refreshButtonLabels();
        reevaluateLivePose();
    }

    private void cycleSpeed() {
        float[] speeds = {0.25F, 0.5F, 0.75F, 1.0F, 1.25F, 1.5F, 2.0F, 3.0F};
        float next = speeds[0];
        for (int i = 0; i < speeds.length; i++) {
            if (Math.abs(clip.speed - speeds[i]) < 0.05F) {
                next = speeds[(i + 1) % speeds.length];
                break;
            }
        }
        pushUndo();
        clip.speed = next;
        refreshButtonLabels();
    }

    private void toggleHoldEnd() {
        pushUndo();
        clip.holdEnd = !clip.holdEnd;
        refreshButtonLabels();
    }

    private void playLiveOnEntity() {
        saveCurrentClip();
        rigState.rigged = true;
        rigState.activeClip = clip.name;
        rigState.loop = clip.loop;
        rigState.speed = clip.speed;
        rigState.blendMode = clip.blendMode;
        rigState.playing = true;
        pushRigState();
        toast("Playing " + clip.name + " in world");
    }

    private void stopLiveOnEntity() {
        rigState.playing = false;
        pushRigState();
        toast("Stopped world playback");
    }

    private void cycleStateSlot() {
        selectedStateSlotIdx = (selectedStateSlotIdx + 1) % RigState.STATE_SLOTS.size();
        refreshButtonLabels();
    }

    private void bindCurrentClipToState() {
        saveCurrentClip();
        String slot = RigState.STATE_SLOTS.get(selectedStateSlotIdx);
        String existing = rigState.getStateClip(slot);
        if (clip.name.equals(existing)) {
            rigState.setStateClip(slot, "");
            toast("Unbound " + slot + " state");
        } else {
            rigState.setStateClip(slot, clip.name);
            toast("Bound " + clip.name + " -> " + slot);
        }
        pushRigState();
        refreshButtonLabels();
    }

    private void assignQuickSlot(int idx) {
        saveCurrentClip();
        RigClipStorage.setQuickSlot(idx, clip.name);
        toast("Slot " + (idx + 1) + " = " + clip.name);
    }

    private void createNewClip() {
        pushUndo();
        String hint = getTarget() != null ? getTarget().getType().getDescriptionId() : "humanoid";
        clip = new AnimationClip("clip_" + (RigClipStorage.listAllClipNames().size() + 1),
                40, true, false, 1.0F, BlendMode.OVERRIDE, hint);
        if (clipNameBox != null) {
            clipNameBox.setValue(clip.name);
        }
        currentTick = 0.0F;
        playing = false;
        reevaluateLivePose();
        refreshButtonLabels();
        toast("Created " + clip.name);
    }

    private void deleteCurrentClip() {
        String name = clip.name;
        if (RigClipStorage.deleteClip(name)) {
            toast("Deleted " + name);
        } else {
            toast("Built-in presets cannot be deleted");
        }
    }

    private void syncCurrentClipToServer() {
        String json = AnimationSerializer.toJson(clip, false);
        RigNetwork.sendToServer(new SyncClipPacket(clip.name, json));
        toast("Synced " + clip.name + " to server");
    }

    private void loadClipByName(String name) {
        AnimationClip loaded = RigClipStorage.getClip(name);
        if (loaded == null) {
            return;
        }
        pushUndo();
        clip = loaded.copy();
        if (clipNameBox != null) {
            clipNameBox.setValue(clip.name);
        }
        currentTick = 0.0F;
        playing = false;
        reevaluateLivePose();
        refreshButtonLabels();
        toast("Loaded " + clip.name);
    }

    private void pasteApiKeyFromClipboard() {
        String cb = Minecraft.getInstance().keyboardHandler.getClipboard();
        if (cb != null && !cb.isBlank() && apiKeyBox != null) {
            apiKeyBox.setValue(cb.trim());
            draftApiKey = cb.trim();
            setAiStatus("Pasted key — click Save to store locally.", COL_ACCENT);
        } else {
            setAiStatus("Clipboard is empty.", COL_X);
        }
    }

    private void toggleShowApiKey() {
        showApiKey = !showApiKey;
        if (btnShowKey != null) {
            btnShowKey.setMessage(Component.literal(showApiKey ? "Hide" : "Show"));
        }
    }

    private void saveGeminiConfig() {
        String key = apiKeyBox != null ? apiKeyBox.getValue().trim() : draftApiKey;
        String model = modelBox != null ? modelBox.getValue().trim() : draftModel;
        draftApiKey = key;
        draftModel = model;
        GeminiConfig.save(key, model);
        if (modelBox != null) {
            modelBox.setValue(GeminiConfig.getModel());
        }
        setAiStatus(key.isEmpty()
                ? "Cleared saved API key."
                : "Saved locally to config/rigstudio-gemini.json.", COL_Y);
    }

    private void setPrompt(String text) {
        draftPrompt = text;
        if (promptBox != null) {
            promptBox.setValue(text);
        }
    }

    private void testGeminiKey() {
        if (aiBusy) {
            return;
        }
        saveGeminiConfig();
        aiBusy = true;
        refreshButtonLabels();
        setAiStatus("Testing connection...", COL_ACCENT);
        GeminiAnimationClient.testApiKey(GeminiConfig.getApiKey(), GeminiConfig.getModel())
                .whenComplete((msg, err) -> Minecraft.getInstance().execute(() -> {
                    aiBusy = false;
                    refreshButtonLabels();
                    if (err != null) {
                        setAiStatus(unwrapError(err), COL_X);
                    } else {
                        setAiStatus(msg, COL_Y);
                    }
                }));
    }

    private void runGemini(boolean refine) {
        if (aiBusy) {
            return;
        }
        saveGeminiConfig();
        String prompt = promptBox != null ? promptBox.getValue().trim() : draftPrompt.trim();
        draftPrompt = prompt;
        if (!GeminiConfig.hasApiKey()) {
            setAiStatus("Paste and save a Gemini API key first.", COL_X);
            return;
        }
        if (prompt.isEmpty()) {
            setAiStatus("Describe the animation you want first.", COL_X);
            return;
        }
        LivingEntity target = getTarget();
        String label = target != null ? target.getDisplayName().getString() : "Player";
        List<String> bones = new ArrayList<>();
        for (ModelRigInspector.BoneEntry b : ClientRigManager.getKnownBones(targetEntityId)) {
            bones.add(b.name);
        }
        AnimationClip base = refine ? clip.copy() : null;

        aiBusy = true;
        refreshButtonLabels();
        setAiStatus(refine ? "Refining clip with Gemini..." : "Generating clip with Gemini...", COL_ACCENT);

        GeminiAnimationClient.generateOrRefine(
                GeminiConfig.getApiKey(),
                GeminiConfig.getModel(),
                prompt,
                label,
                bones,
                clip.durationTicks,
                clip.loop,
                base
        ).whenComplete((generated, err) -> Minecraft.getInstance().execute(() -> {
            aiBusy = false;
            refreshButtonLabels();
            if (err != null) {
                setAiStatus(unwrapError(err), COL_X);
                return;
            }
            if (Minecraft.getInstance().screen != this) {
                return;
            }
            pushUndo();
            clip = generated;
            if (clipNameBox != null) {
                clipNameBox.setValue(clip.name);
            }
            currentTick = 0.0F;
            playing = true;
            reevaluateLivePose();
            refreshButtonLabels();
            setAiStatus("Applied '" + clip.name + "' (" + clip.tracks.size() + " bones, "
                    + clip.totalKeyframeCount() + " keys, " + clip.durationTicks + "t).", COL_Y);
            toast("Gemini generated " + clip.name);
        }));
    }

    private String unwrapError(Throwable err) {
        Throwable cur = err;
        while (cur.getCause() != null) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        return (msg == null || msg.isBlank()) ? cur.getClass().getSimpleName() : msg;
    }

    private void setAiStatus(String msg, int color) {
        this.aiStatus = msg != null ? msg : "";
        this.aiStatusColor = color;
    }

    private void toast(String msg) {
        this.toastMessage = msg;
        this.toastUntilMs = System.currentTimeMillis() + 2600L;
    }

    @Override
    public void tick() {
        super.tick();
        if (clipNameBox != null && clipNameBox.visible) {
            clipNameBox.tick();
        }
        if (apiKeyBox != null && apiKeyBox.visible) {
            apiKeyBox.tick();
        }
        if (modelBox != null && modelBox.visible) {
            modelBox.tick();
        }
        if (promptBox != null && promptBox.visible) {
            promptBox.tick();
        }
        aiTickCounter++;
        if (getTarget() == null) {
            onClose();
            return;
        }
        if (playing) {
            currentTick += clip.speed;
            if (currentTick >= clip.durationTicks) {
                if (clip.loop) {
                    currentTick = currentTick % clip.durationTicks;
                } else {
                    currentTick = clip.durationTicks;
                    playing = false;
                    refreshButtonLabels();
                }
            }
            reevaluateLivePose();
        } else {
            syncPreviewToManager();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Top header bar
        g.fill(0, 0, this.width, TOP_H, COL_HEADER);
        g.hLine(0, this.width, TOP_H, COL_BORDER);
        LivingEntity target = getTarget();
        String targetName = target != null ? target.getDisplayName().getString() : "None";
        g.drawString(this.font, "RigStudio", 8, 8, COL_ACCENT, false);
        g.drawString(this.font, "· " + targetName + " · " + clip.name, 62, 8, COL_TEXT, false);

        String hint = "R-drag orbit · Scroll zoom · L-drag pose";
        int hintW = this.font.width(hint);
        if (this.width - 70 - hintW > 220) {
            g.drawString(this.font, hint, this.width - 62 - hintW, 8, COL_MUTED, false);
        }

        // Left hierarchy panel
        g.fill(0, TOP_H + 1, this.leftW, this.panelBottom, COL_PANEL);
        g.vLine(this.leftW, TOP_H, this.panelBottom, COL_BORDER);
        List<ModelRigInspector.BoneEntry> bones = ClientRigManager.getKnownBones(targetEntityId);
        g.drawString(this.font, "Bones (" + bones.size() + ")", 6, this.boneListTop - 12, COL_MUTED, false);
        renderBoneList(g, bones, mouseX, mouseY);

        // Right inspector panel
        g.fill(this.rightX, TOP_H + 1, this.width, this.panelBottom, COL_PANEL);
        g.vLine(this.rightX, TOP_H, this.panelBottom, COL_BORDER);
        if (activeTab == InspectorTab.POSE) {
            String boneHdr = "Bone: " + trimToWidth(selectedBone, this.rightW - 44);
            g.drawString(this.font, boneHdr, this.rightX + 6, TOP_H + 49, COL_ACCENT, false);
        } else if (activeTab == InspectorTab.CLIPS) {
            List<String> names = RigClipStorage.listAllClipNames();
            g.drawString(this.font, "Library (" + names.size() + ")", this.rightX + 6, this.clipListTop - 11, COL_MUTED, false);
            renderClipList(g, names, mouseX, mouseY);
        } else if (activeTab == InspectorTab.AI) {
            g.drawString(this.font, "Gemini API Key (local)", this.rightX + 6, TOP_H + 28, COL_MUTED, false);
            g.drawString(this.font, "Model", this.rightX + 6, TOP_H + 75, COL_MUTED, false);
            g.drawString(this.font, "Prompt", this.rightX + 6, TOP_H + 119, COL_MUTED, false);
            if (!aiStatus.isBlank() && btnAiGenerate != null) {
                int sy = btnAiGenerate.getY() + 23;
                String display = aiBusy ? aiStatus + ".".repeat((aiTickCounter / 8) % 4) : aiStatus;
                for (FormattedCharSequence line : this.font.split(Component.literal(display), this.rightW - 12)) {
                    if (sy + 9 > this.panelBottom - 4) {
                        break;
                    }
                    g.drawString(this.font, line, this.rightX + 6, sy, aiStatusColor, false);
                    sy += 10;
                }
            }
        }

        // Bottom timeline panel
        g.fill(0, this.panelBottom, this.width, this.height, COL_PANEL);
        g.hLine(0, this.width, this.panelBottom, COL_BORDER);
        String timeStr = String.format(Locale.ROOT, "Tick %d / %d (%.2fs)",
                Math.round(currentTick), clip.durationTicks, currentTick / 20.0F);
        int tw = this.font.width(timeStr);
        g.drawString(this.font, timeStr, this.width - tw - 10, this.panelBottom + 8, COL_TEXT, false);
        renderTimeline(g, mouseX, mouseY);

        // Floating toast inside viewport
        if (System.currentTimeMillis() < toastUntilMs && !toastMessage.isBlank()) {
            int mw = this.font.width(toastMessage);
            int tx = this.leftW + 10;
            int ty = this.panelBottom - 20;
            g.fill(tx - 4, ty - 2, tx + mw + 4, ty + 10, 0xCC0D1017);
            g.renderOutline(tx - 4, ty - 2, mw + 8, 12, COL_BORDER);
            g.drawString(this.font, toastMessage, tx, ty, COL_TEXT, false);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderBoneList(GuiGraphics g, List<ModelRigInspector.BoneEntry> bones, int mouseX, int mouseY) {
        int x0 = 5;
        int x1 = this.leftW - 5;
        g.fill(x0, boneListTop, x1, boneListBottom, 0xFF0E121A);
        g.renderOutline(x0, boneListTop, x1 - x0, boneListBottom - boneListTop, COL_BORDER);

        int rowH = 14;
        int visibleRows = Math.max(1, (boneListBottom - boneListTop - 2) / rowH);
        int maxScroll = Math.max(0, bones.size() - visibleRows);
        boneScroll = Mth.clamp(boneScroll, 0, maxScroll);
        int curTickInt = Math.round(currentTick);

        g.enableScissor(x0 + 1, boneListTop + 1, x1 - 1, boneListBottom - 1);
        for (int i = boneScroll; i < Math.min(bones.size(), boneScroll + visibleRows + 1); i++) {
            ModelRigInspector.BoneEntry entry = bones.get(i);
            int ry = boneListTop + 1 + (i - boneScroll) * rowH;
            boolean sel = entry.name.equals(selectedBone);
            boolean hover = mouseX >= x0 && mouseX <= x1 && mouseY >= ry && mouseY < ry + rowH;
            if (sel) {
                g.fill(x0 + 1, ry, x1 - 1, ry + rowH, COL_ROW_SEL);
            } else if (hover) {
                g.fill(x0 + 1, ry, x1 - 1, ry + rowH, COL_ROW_ALT);
            }
            int indent = 4 + Math.min(entry.depth, 4) * 7;
            String label = trimToWidth(entry.name, (x1 - x0) - indent - 14);
            g.drawString(this.font, label, x0 + indent, ry + 3, sel ? COL_ACCENT : COL_TEXT, false);

            if (clip.hasKeyframeAt(entry.name, curTickInt)) {
                drawDiamond(g, x1 - 8, ry + 7, 3, COL_ACCENT);
            } else if (clip.tracks.containsKey(entry.name)) {
                g.fill(x1 - 9, ry + 6, x1 - 7, ry + 8, COL_MUTED);
            }
        }
        g.disableScissor();
    }

    private void renderClipList(GuiGraphics g, List<String> names, int mouseX, int mouseY) {
        if (clipListBottom - clipListTop < 18) {
            return;
        }
        int x0 = this.rightX + 6;
        int x1 = this.width - 6;
        g.fill(x0, clipListTop, x1, clipListBottom, 0xFF0E121A);
        g.renderOutline(x0, clipListTop, x1 - x0, clipListBottom - clipListTop, COL_BORDER);

        int rowH = 14;
        int visibleRows = Math.max(1, (clipListBottom - clipListTop - 2) / rowH);
        int maxScroll = Math.max(0, names.size() - visibleRows);
        clipScroll = Mth.clamp(clipScroll, 0, maxScroll);

        g.enableScissor(x0 + 1, clipListTop + 1, x1 - 1, clipListBottom - 1);
        for (int i = clipScroll; i < Math.min(names.size(), clipScroll + visibleRows + 1); i++) {
            String name = names.get(i);
            int ry = clipListTop + 1 + (i - clipScroll) * rowH;
            boolean sel = name.equals(clip.name);
            boolean hover = mouseX >= x0 && mouseX <= x1 && mouseY >= ry && mouseY < ry + rowH;
            if (sel) {
                g.fill(x0 + 1, ry, x1 - 1, ry + rowH, COL_ROW_SEL);
            } else if (hover) {
                g.fill(x0 + 1, ry, x1 - 1, ry + rowH, COL_ROW_ALT);
            }
            String tag = RigClipStorage.isSavedOnDisk(name) ? "" : " · built-in";
            String label = trimToWidth(name + tag, (x1 - x0) - 8);
            g.drawString(this.font, label, x0 + 4, ry + 3, sel ? COL_ACCENT : COL_TEXT, false);
        }
        g.disableScissor();
    }

    private List<String> getVisibleTrackBones() {
        List<String> rows = new ArrayList<>();
        rows.add("All");
        rows.add(selectedBone);
        for (String b : clip.tracks.keySet()) {
            if (!b.equals(selectedBone) && rows.size() < 4) {
                rows.add(b);
            }
        }
        return rows;
    }

    private void renderTimeline(GuiGraphics g, int mouseX, int mouseY) {
        int x0 = this.timelineX;
        int x1 = this.timelineX + this.timelineW;

        // Ruler background
        g.fill(x0, rulerTop, x1, rulerTop + 14, 0xFF19202D);
        g.hLine(x0, x1, rulerTop + 14, COL_BORDER);

        int step = clip.durationTicks <= 40 ? 5 : (clip.durationTicks <= 120 ? 10 : 20);
        for (int t = 0; t <= clip.durationTicks; t += step) {
            int px = tickToX(t);
            g.vLine(px, rulerTop + 8, rulerTop + 14, COL_MUTED);
            if (px + 14 < x1 || t == clip.durationTicks) {
                g.drawString(this.font, String.valueOf(t), Math.min(px + 2, x1 - 14), rulerTop + 2, COL_MUTED, false);
            }
        }

        // Track rows
        List<String> rows = getVisibleTrackBones();
        int rowH = 11;
        for (int i = 0; i < rows.size(); i++) {
            int ry = tracksTop + i * rowH;
            if (ry + rowH > this.height - 2) {
                break;
            }
            String label = rows.get(i);
            g.fill(6, ry, x0 - 4, ry + rowH, i == 1 ? COL_ROW_SEL : (i % 2 == 0 ? 0xFF141923 : 0xFF10141D));
            g.drawString(this.font, trimToWidth(label, x0 - 14), 8, ry + 2,
                    i == 1 ? COL_ACCENT : (i == 0 ? COL_MUTED : COL_TEXT), false);

            g.fill(x0, ry, x1, ry + rowH, i % 2 == 0 ? 0xFF0E121A : 0xFF121722);
            g.hLine(x0, x1, ry + rowH, 0xFF1E2534);

            int cy = ry + rowH / 2;
            if (i == 0) {
                for (Integer kt : clip.getAllKeyframeTicks()) {
                    drawDiamond(g, tickToX(kt), cy, 3, COL_MUTED);
                }
            } else {
                List<Keyframe> list = clip.tracks.get(label);
                if (list != null) {
                    for (Keyframe kf : list) {
                        boolean active = label.equals(selectedBone) && kf.tick == Math.round(currentTick);
                        drawDiamond(g, tickToX(kf.tick), cy, active ? 4 : 3, active ? COL_ACCENT : 0xFF60A5FA);
                    }
                }
            }
        }

        // Playhead line
        int headX = tickToX(currentTick);
        g.vLine(headX, rulerTop, this.height - 3, COL_ACCENT);
        drawDiamond(g, headX, rulerTop + 3, 4, COL_ACCENT);
    }

    private int tickToX(float tick) {
        if (clip.durationTicks <= 0) {
            return timelineX;
        }
        float norm = Mth.clamp(tick / (float) clip.durationTicks, 0.0F, 1.0F);
        return timelineX + Math.round(norm * (timelineW - 1));
    }

    private int xToTick(double mouseX) {
        float norm = Mth.clamp((float) ((mouseX - timelineX) / Math.max(1, timelineW - 1)), 0.0F, 1.0F);
        return Math.round(norm * clip.durationTicks);
    }

    private static void drawDiamond(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int span = r - Math.abs(dy);
            g.fill(cx - span, cy + dy, cx + span + 1, cy + dy + 1, color);
        }
    }

    private String trimToWidth(String text, int maxW) {
        if (text == null || maxW <= 8) {
            return "";
        }
        if (this.font.width(text) <= maxW) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(4, maxW - 6)) + "..";
    }

    private boolean isInViewport(double mx, double my) {
        return mx > this.leftW && mx < this.rightX && my > TOP_H && my < this.panelBottom;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        // Clear text focus when clicking outside edit boxes
        setFocused(null);

        // Left bone list click
        if (button == 0 && mouseX >= 5 && mouseX <= this.leftW - 5 && mouseY >= boneListTop && mouseY <= boneListBottom) {
            List<ModelRigInspector.BoneEntry> bones = ClientRigManager.getKnownBones(targetEntityId);
            int idx = boneScroll + (int) ((mouseY - boneListTop - 1) / 14);
            if (idx >= 0 && idx < bones.size()) {
                selectedBone = bones.get(idx).name;
                refreshSlidersFromPose();
                syncPreviewToManager();
                return true;
            }
        }

        // Right clip list click
        if (button == 0 && activeTab == InspectorTab.CLIPS
                && mouseX >= this.rightX + 6 && mouseX <= this.width - 6
                && mouseY >= clipListTop && mouseY <= clipListBottom) {
            List<String> names = RigClipStorage.listAllClipNames();
            int idx = clipScroll + (int) ((mouseY - clipListTop - 1) / 14);
            if (idx >= 0 && idx < names.size()) {
                loadClipByName(names.get(idx));
                return true;
            }
        }

        // Timeline ruler & keyframe diamonds
        if (button == 0 && mouseX >= timelineX - 4 && mouseX <= timelineX + timelineW + 4) {
            if (mouseY >= rulerTop - 2 && mouseY <= rulerTop + 15) {
                playing = false;
                refreshButtonLabels();
                draggingScrub = true;
                setTick(xToTick(mouseX));
                return true;
            }
            if (mouseY >= tracksTop && mouseY <= this.height - 2) {
                List<String> rows = getVisibleTrackBones();
                int rowIdx = (int) ((mouseY - tracksTop) / 11);
                if (rowIdx >= 1 && rowIdx < rows.size()) {
                    String bone = rows.get(rowIdx);
                    List<Keyframe> list = clip.tracks.get(bone);
                    if (list != null) {
                        for (Keyframe kf : list) {
                            if (Math.abs(tickToX(kf.tick) - mouseX) <= 5.0D) {
                                pushUndo();
                                selectedBone = bone;
                                draggingKeyBone = bone;
                                draggingKeyTick = kf.tick;
                                playing = false;
                                refreshButtonLabels();
                                setTick(kf.tick);
                                return true;
                            }
                        }
                    }
                    selectedBone = bone;
                }
                playing = false;
                refreshButtonLabels();
                draggingScrub = true;
                setTick(xToTick(mouseX));
                return true;
            }
        }

        // Center 3D viewport drag
        if (isInViewport(mouseX, mouseY)) {
            if (button == 1 || button == 2) {
                draggingOrbit = true;
                return true;
            }
            if (button == 0) {
                draggingPose = true;
                poseDragPushedUndo = false;
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (super.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (draggingOrbit) {
            if (hasShiftDown()) {
                StudioCameraController.panVertical(-dragY);
            } else {
                StudioCameraController.orbit(dragX, dragY);
            }
            return true;
        }
        if (draggingScrub) {
            setTick(xToTick(mouseX));
            return true;
        }
        if (draggingKeyBone != null && draggingKeyTick >= 0) {
            int nextTick = xToTick(mouseX);
            if (nextTick != draggingKeyTick) {
                clip.moveKeyframe(draggingKeyBone, draggingKeyTick, nextTick);
                draggingKeyTick = nextTick;
                setTick(nextTick);
            }
            return true;
        }
        if (draggingPose) {
            if (!poseDragPushedUndo) {
                pushUndo();
                poseDragPushedUndo = true;
            }
            if (playing) {
                playing = false;
                refreshButtonLabels();
            }
            float fine = hasAltDown() ? 0.25F : 1.0F;
            boolean zMod = hasShiftDown();
            BoneTransform t = getSelectedBoneTransform();
            switch (toolMode) {
                case ROTATE -> {
                    float s = 0.85F * fine;
                    if (zMod) {
                        t.rz += (float) dragX * s;
                    } else {
                        t.ry += (float) dragX * s;
                        t.rx += (float) dragY * s;
                    }
                }
                case MOVE -> {
                    float s = 0.14F * fine;
                    if (zMod) {
                        t.pz += (float) dragX * s;
                    } else {
                        t.px += (float) dragX * s;
                        t.py += (float) ("root".equals(selectedBone) ? -dragY * s : dragY * s);
                    }
                }
                case SCALE -> {
                    float s = 0.008F * fine;
                    float d = (float) (dragX - dragY) * s;
                    if (zMod) {
                        t.sz += d;
                    } else {
                        t.sx += d;
                        t.sy += d;
                        t.sz += d;
                    }
                }
            }
            t.clampInPlace();
            livePoseDirty = true;
            if (autoKey) {
                clip.setKeyframe(selectedBone, Math.round(currentTick), t, currentEasing);
            }
            refreshSlidersFromPose();
            syncPreviewToManager();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingOrbit = false;
        draggingPose = false;
        draggingScrub = false;
        draggingKeyBone = null;
        draggingKeyTick = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (super.mouseScrolled(mouseX, mouseY, delta)) {
            return true;
        }
        if (mouseX <= this.leftW && mouseY >= boneListTop && mouseY <= boneListBottom) {
            boneScroll += delta > 0 ? -1 : 1;
            return true;
        }
        if (activeTab == InspectorTab.CLIPS && mouseX >= this.rightX && mouseY >= clipListTop && mouseY <= clipListBottom) {
            clipScroll += delta > 0 ? -1 : 1;
            return true;
        }
        if (isInViewport(mouseX, mouseY)) {
            StudioCameraController.zoom(delta);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean typing = (getFocused() instanceof EditBox) || (getFocused() instanceof MultiLineEditBox);
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (typing) {
                setFocused(null);
                return true;
            }
            onClose();
            return true;
        }
        if (typing) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (hasControlDown()) {
            if (keyCode == GLFW.GLFW_KEY_Z) {
                undo();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_Y) {
                redo();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_S) {
                saveCurrentClip();
                return true;
            }
        }
        return switch (keyCode) {
            case GLFW.GLFW_KEY_SPACE -> {
                togglePlayPreview();
                yield true;
            }
            case GLFW.GLFW_KEY_G -> {
                setToolMode(ToolMode.MOVE);
                yield true;
            }
            case GLFW.GLFW_KEY_R -> {
                setToolMode(ToolMode.ROTATE);
                yield true;
            }
            case GLFW.GLFW_KEY_S -> {
                setToolMode(ToolMode.SCALE);
                yield true;
            }
            case GLFW.GLFW_KEY_I -> {
                insertSelectedBoneKeyframe();
                yield true;
            }
            case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> {
                deleteSelectedBoneKeyframe();
                yield true;
            }
            case GLFW.GLFW_KEY_LEFT -> {
                playing = false;
                setTick(currentTick - (hasShiftDown() ? 5 : 1));
                refreshButtonLabels();
                yield true;
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                playing = false;
                setTick(currentTick + (hasShiftDown() ? 5 : 1));
                refreshButtonLabels();
                yield true;
            }
            case GLFW.GLFW_KEY_K -> {
                onClose();
                yield true;
            }
            default -> super.keyPressed(keyCode, scanCode, modifiers);
        };
    }

    @Override
    public void onClose() {
        StudioCameraController.exit();
        ClientRigManager.clearStudioPreview();
        super.onClose();
    }
}

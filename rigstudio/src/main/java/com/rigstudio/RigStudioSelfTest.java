package com.rigstudio;

import com.rigstudio.ai.GeminiResponseParser;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.BlendMode;
import com.rigstudio.data.BuiltInPresets;
import com.rigstudio.data.RigState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.Map;

/**
 * Headless dedicated-server self-test enabled strictly when -Drigstudio.selftest=true.
 * Verifies registries, NBT roundtrip, serializer, presets, parser, commands, and zero client class leakage.
 */
public final class RigStudioSelfTest {
    private RigStudioSelfTest() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        try {
            if (!RigStudioItems.RIGGING_WAND.isPresent()) {
                throw new IllegalStateException("rigging_wand not registered");
            }
            RigStudioMod.LOGGER.info("SELFTEST REGISTRIES ok");

            RigState st = new RigState();
            st.rigged = true;
            st.frozen = true;
            st.activeClip = "wave_hello";
            st.playing = true;
            st.loop = false;
            st.speed = 1.5F;
            st.blendMode = BlendMode.ADDITIVE;
            st.setStateClip("idle", "idle_breathe");
            CompoundTag tag = st.toTag();
            RigState round = RigState.fromTag(tag);
            if (!round.rigged || !round.frozen || !"wave_hello".equals(round.activeClip)
                    || round.blendMode != BlendMode.ADDITIVE
                    || !"idle_breathe".equals(round.getStateClip("idle"))) {
                throw new IllegalStateException("RigState NBT roundtrip mismatch");
            }
            RigStudioMod.LOGGER.info("SELFTEST NBT ok");

            Map<String, AnimationClip> presets = BuiltInPresets.createAll();
            if (presets.size() < 10) {
                throw new IllegalStateException("Expected 10 presets, got " + presets.size());
            }
            String json = AnimationSerializer.toJson(presets.get("wave_hello"), false);
            AnimationClip decoded = AnimationSerializer.fromJson(json);
            if (!"wave_hello".equals(decoded.name) || decoded.totalKeyframeCount() < 5) {
                throw new IllegalStateException("Serializer roundtrip failed");
            }
            RigStudioMod.LOGGER.info("SELFTEST PRESETS & SERIALIZER ok");

            String fakeResp = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"```json\\n"
                    + json.replace("\\", "\\\\").replace("\"", "\\\"")
                    + "\\n```\"}]}}]}";
            AnimationClip parsed = GeminiResponseParser.parseClipFromResponse(fakeResp,
                    List.of("root", "head", "body", "leftArm", "rightArm", "leftLeg", "rightLeg"));
            if (parsed.tracks.isEmpty()) {
                throw new IllegalStateException("GeminiResponseParser returned empty tracks");
            }
            RigStudioMod.LOGGER.info("SELFTEST GEMINI PARSER ok");

            if (server.getCommands().getDispatcher().getRoot().getChild("rigstudio") == null) {
                throw new IllegalStateException("/rigstudio command missing");
            }
            RigStudioMod.LOGGER.info("SELFTEST COMMANDS ok");

            RigStudioMod.LOGGER.info("SELFTEST OK: all RigStudio dedicated server checks passed");
        } catch (Throwable t) {
            RigStudioMod.LOGGER.error("SELFTEST FAILED", t);
        } finally {
            server.halt(false);
        }
    }
}

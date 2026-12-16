package com.ninjagomod.network;

import com.ninjagomod.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CStartCutscenePacket {
    private final int focusEntityId;
    private final String speakerName;
    private final String dialogueLine;
    private final String choiceALabel;
    private final String choiceAId;
    private final String choiceBLabel;
    private final String choiceBId;
    private final int durationTicks;
    private final int accentColor;

    public S2CStartCutscenePacket(int focusEntityId, String speakerName, String dialogueLine,
                                  String choiceALabel, String choiceAId,
                                  String choiceBLabel, String choiceBId,
                                  int durationTicks, int accentColor) {
        this.focusEntityId = focusEntityId;
        this.speakerName = speakerName;
        this.dialogueLine = dialogueLine;
        this.choiceALabel = choiceALabel;
        this.choiceAId = choiceAId;
        this.choiceBLabel = choiceBLabel;
        this.choiceBId = choiceBId;
        this.durationTicks = durationTicks;
        this.accentColor = accentColor;
    }

    public static void encode(S2CStartCutscenePacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.focusEntityId);
        buf.writeUtf(msg.speakerName, 64);
        buf.writeUtf(msg.dialogueLine, 512);
        buf.writeUtf(msg.choiceALabel, 96);
        buf.writeUtf(msg.choiceAId, 64);
        buf.writeUtf(msg.choiceBLabel, 96);
        buf.writeUtf(msg.choiceBId, 64);
        buf.writeInt(msg.durationTicks);
        buf.writeInt(msg.accentColor);
    }

    public static S2CStartCutscenePacket decode(FriendlyByteBuf buf) {
        return new S2CStartCutscenePacket(
                buf.readInt(),
                buf.readUtf(64),
                buf.readUtf(512),
                buf.readUtf(96),
                buf.readUtf(64),
                buf.readUtf(96),
                buf.readUtf(64),
                buf.readInt(),
                buf.readInt()
        );
    }

    public static void handle(S2CStartCutscenePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleStartCutscene(msg));
        ctx.setPacketHandled(true);
    }

    public int getFocusEntityId() { return focusEntityId; }
    public String getSpeakerName() { return speakerName; }
    public String getDialogueLine() { return dialogueLine; }
    public String getChoiceALabel() { return choiceALabel; }
    public String getChoiceAId() { return choiceAId; }
    public String getChoiceBLabel() { return choiceBLabel; }
    public String getChoiceBId() { return choiceBId; }
    public int getDurationTicks() { return durationTicks; }
    public int getAccentColor() { return accentColor; }
}

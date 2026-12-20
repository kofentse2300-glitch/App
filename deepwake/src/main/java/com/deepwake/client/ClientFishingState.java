package com.deepwake.client;

import com.deepwake.network.FishingStatePacket;

public final class ClientFishingState {
    private static FishingStatePacket current = new FishingStatePacket(false, 0, 0, "", "", 0xFFFFFFFF, 0);

    private ClientFishingState() {}

    public static FishingStatePacket get() {
        return current;
    }

    public static void update(FishingStatePacket pkt) {
        if (pkt != null) {
            current = pkt;
        }
    }
}

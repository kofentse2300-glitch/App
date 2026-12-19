package com.thirdarm.client;

public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void handlePettingState(int playerEntityId, int targetEntityId) {
        ClientPettingState.setPetting(playerEntityId, targetEntityId);
    }
}

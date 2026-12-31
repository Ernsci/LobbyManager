package com.eren.lobbymanager.gui;

public final class LobbyEditorHolder extends BaseMenuHolder {

    private final String lobbyId;

    public LobbyEditorHolder(String lobbyId) {
        this.lobbyId = lobbyId;
    }

    public String lobbyId() {
        return lobbyId;
    }
}

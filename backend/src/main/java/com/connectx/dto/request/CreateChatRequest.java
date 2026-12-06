package com.connectx.dto.request;

import com.connectx.enums.ChatType;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class CreateChatRequest {

    @Size(max = 100, message = "Chat name must not exceed 100 characters")
    private String chatName;

    @NotNull(message = "Chat type is required")
    private ChatType chatType;

    @NotEmpty(message = "At least one participant ID is required")
    private List<Long> participantIds;

    public String getChatName() {
        return chatName;
    }

    public void setChatName(String chatName) {
        this.chatName = chatName;
    }

    public ChatType getChatType() {
        return chatType;
    }

    public void setChatType(ChatType chatType) {
        this.chatType = chatType;
    }

    public List<Long> getParticipantIds() {
        return participantIds;
    }

    public void setParticipantIds(List<Long> participantIds) {
        this.participantIds = participantIds;
    }
}

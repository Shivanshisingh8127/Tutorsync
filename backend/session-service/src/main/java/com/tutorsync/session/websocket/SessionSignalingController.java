package com.tutorsync.session.websocket;

import lombok.Data;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import java.time.Instant;

/**
 * STOMP WebSocket controller for WebRTC signaling (SDP/ICE) and live classroom chat.
 */
@Controller
public class SessionSignalingController {

    @MessageMapping("/sessions/{roomCode}/signal")
    @SendTo("/topic/sessions/{roomCode}/signal")
    public SignalMessage relaySignal(@DestinationVariable String roomCode, SignalMessage message) {
        message.setTimestamp(Instant.now());
        return message;
    }

    @MessageMapping("/sessions/{roomCode}/chat")
    @SendTo("/topic/sessions/{roomCode}/chat")
    public ChatMessage relayChat(@DestinationVariable String roomCode, ChatMessage message) {
        message.setTimestamp(Instant.now());
        return message;
    }

    @Data
    public static class SignalMessage {
        private String type; // OFFER, ANSWER, ICE_CANDIDATE, JOIN, LEAVE
        private String senderId;
        private Object payload;
        private Instant timestamp;
    }

    @Data
    public static class ChatMessage {
        private String senderId;
        private String senderName;
        private String content;
        private Instant timestamp;
    }
}

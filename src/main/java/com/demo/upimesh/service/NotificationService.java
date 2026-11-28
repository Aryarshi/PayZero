package com.demo.upimesh.service;

import com.demo.upimesh.model.Transaction;
import com.demo.upimesh.model.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Pushes real-time settlement events to WebSocket subscribers.
 *
 * Dashboard and Android app subscribe to /topic/updates.
 * When a transaction settles, both get notified instantly.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Autowired private SimpMessagingTemplate ws;
    @Autowired private UserRepository users;

    /**
     * Broadcast a settlement event to all WebSocket subscribers.
     */
    public void notifySettlement(Transaction tx) {
        Map<String, Object> event = Map.of(
                "type", "SETTLEMENT",
                "transactionId", tx.getId(),
                "senderVpa", tx.getSenderVpa(),
                "receiverVpa", tx.getReceiverVpa(),
                "amount", tx.getAmount(),
                "status", tx.getStatus().name(),
                "hopCount", tx.getHopCount(),
                "bridgeNodeId", tx.getBridgeNodeId(),
                "settledAt", tx.getSettledAt().toEpochMilli()
        );

        ws.convertAndSend("/topic/updates", event);
        log.info("WS notified: {} ₹{} from {} to {} [{}]",
                tx.getStatus(), tx.getAmount(),
                tx.getSenderVpa(), tx.getReceiverVpa(), tx.getBridgeNodeId());
    }

    /**
     * Notify a specific user's private channel (for the Android app).
     * Client subscribes to /topic/user/{vpa}
     */
    public void notifyUser(String vpa, Map<String, Object> payload) {
        String channel = "/topic/user/" + vpa.replace("@", "_at_");
        ws.convertAndSend(channel, payload);
    }
}

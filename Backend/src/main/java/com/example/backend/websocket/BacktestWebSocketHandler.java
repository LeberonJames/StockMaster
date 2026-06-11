package com.example.backend.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class BacktestWebSocketHandler extends TextWebSocketHandler {

    private static final Map<String, WebSocketSession> SESSION_MAP = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String userId = getQueryParam(session, "user_id");

        if (userId != null && !userId.trim().isEmpty()) {
            SESSION_MAP.put(userId, session);
            System.out.println("WebSocket 已连接，user_id=" + userId);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String userId = getQueryParam(session, "user_id");

        if (userId != null) {
            SESSION_MAP.remove(userId);
            System.out.println("WebSocket 已断开，user_id=" + userId);
        }
    }

    /**
     * 统一发送事件
     * type: progress / log / error
     */
    public void sendEvent(String userId, Integer strategyId, String type, Integer progress, String message) {
        if (userId == null) {
            return;
        }

        WebSocketSession session = SESSION_MAP.get(userId);

        if (session == null || !session.isOpen()) {
            return;
        }

        String json = String.format(
                "{\"type\":\"%s\",\"strategy_id\":%d,\"progress\":%d,\"message\":\"%s\"}",
                escapeJson(type),
                strategyId == null ? 0 : strategyId,
                progress == null ? 0 : progress,
                escapeJson(message)
        );

        try {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(json));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 发送进度消息
     */
    public void sendProgress(String userId, Integer strategyId, Integer progress, String message) {
        sendEvent(userId, strategyId, "progress", progress, message);
    }

    /**
     * 发送普通日志
     */
    public void sendLog(String userId, Integer strategyId, String message) {
        sendEvent(userId, strategyId, "log", null, message);
    }

    /**
     * 发送错误日志
     */
    public void sendError(String userId, Integer strategyId, String message) {
        sendEvent(userId, strategyId, "error", null, message);
    }

    private String getQueryParam(WebSocketSession session, String key) {
        URI uri = session.getUri();

        if (uri == null || uri.getQuery() == null) {
            return null;
        }

        String[] params = uri.getQuery().split("&");

        for (String param : params) {
            String[] pair = param.split("=");

            if (pair.length == 2 && pair[0].equals(key)) {
                return pair[1];
            }
        }

        return null;
    }

    private String escapeJson(String text) {
        if (text == null) {
            return "";
        }

        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
    }
}

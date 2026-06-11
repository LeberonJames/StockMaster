package com.example.backend.config;

import com.example.backend.websocket.BacktestWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final BacktestWebSocketHandler backtestWebSocketHandler;

    public WebSocketConfig(BacktestWebSocketHandler backtestWebSocketHandler) {
        this.backtestWebSocketHandler = backtestWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(backtestWebSocketHandler, "/ws/backtest")
                .setAllowedOriginPatterns("*");
    }
}
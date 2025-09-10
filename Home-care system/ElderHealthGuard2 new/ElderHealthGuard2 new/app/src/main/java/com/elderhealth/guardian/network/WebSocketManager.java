package com.elderhealth.guardian.network;

import android.util.Log;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.net.URISyntaxException;

public class WebSocketManager {
    private static final String TAG = "WebSocketManager";
    private static WebSocketManager instance;
    private WebSocketClient webSocketClient;
    private WebSocketListener listener;

    public interface WebSocketListener {
        void onOpen();
        void onMessage(String message);
        void onClose(int code, String reason);
        void onError(Exception ex);
    }

    private WebSocketManager() {}

    public static WebSocketManager getInstance() {
        if (instance == null) {
            synchronized (WebSocketManager.class) {
                if (instance == null) {
                    instance = new WebSocketManager();
                }
            }
        }
        return instance;
    }

    public void connect(WebSocketListener listener) {
        this.listener = listener;

        try {
            URI uri = new URI(ApiConfig.WS_URL);
            webSocketClient = new WebSocketClient(uri) {
                @Override
                public void onOpen(ServerHandshake handshakedata) {
                    Log.d(TAG, "WebSocket connected");
                    if (WebSocketManager.this.listener != null) {
                        WebSocketManager.this.listener.onOpen();
                    }
                }

                @Override
                public void onMessage(String message) {
                    Log.d(TAG, "WebSocket message: " + message);
                    if (WebSocketManager.this.listener != null) {
                        WebSocketManager.this.listener.onMessage(message);
                    }
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    Log.d(TAG, "WebSocket closed: " + reason);
                    if (WebSocketManager.this.listener != null) {
                        WebSocketManager.this.listener.onClose(code, reason);
                    }
                }

                @Override
                public void onError(Exception ex) {
                    Log.e(TAG, "WebSocket error", ex);
                    if (WebSocketManager.this.listener != null) {
                        WebSocketManager.this.listener.onError(ex);
                    }
                }
            };

            webSocketClient.connect();
        } catch (URISyntaxException e) {
            Log.e(TAG, "Invalid WebSocket URL", e);
        }
    }

    public void send(String message) {
        if (webSocketClient != null && webSocketClient.isOpen()) {
            webSocketClient.send(message);
        }
    }

    public void disconnect() {
        if (webSocketClient != null) {
            webSocketClient.close();
        }
    }

    public boolean isConnected() {
        return webSocketClient != null && webSocketClient.isOpen();
    }
}
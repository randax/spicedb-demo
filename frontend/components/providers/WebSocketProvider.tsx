"use client";

import { createContext, useContext, useEffect, useRef, useState, useCallback, type ReactNode } from "react";
import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";
import type { WebSocketConnectionState } from "@/types/websocket";

interface WebSocketContextType extends WebSocketConnectionState {
  subscribe: (destination: string, callback: (message: unknown) => void) => () => void;
}

const WebSocketContext = createContext<WebSocketContextType>({
  connected: false,
  reconnecting: false,
  error: null,
  subscribe: () => () => {},
});

export function WebSocketProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<WebSocketConnectionState>({
    connected: false,
    reconnecting: false,
    error: null,
  });
  const clientRef = useRef<Client | null>(null);

  useEffect(() => {
    const wsUrl = process.env.NEXT_PUBLIC_WS_URL || "http://localhost:8080/ws";

    const client = new Client({
      webSocketFactory: () => new SockJS(wsUrl) as unknown as WebSocket,
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        setState({ connected: true, reconnecting: false, error: null });
      },
      onStompError: (frame) => {
        setState({ connected: false, reconnecting: true, error: frame.headers["message"] || "Connection error" });
      },
      onWebSocketClose: () => {
        setState((prev) => ({ ...prev, connected: false, reconnecting: true }));
      },
    });

    clientRef.current = client;
    client.activate();

    return () => {
      client.deactivate();
      clientRef.current = null;
    };
  }, []);

  const subscribe = useCallback((destination: string, callback: (message: unknown) => void) => {
    const client = clientRef.current;
    if (!client?.connected) return () => {};

    const subscription = client.subscribe(destination, (message) => {
      try {
        const data = JSON.parse(message.body);
        callback(data);
      } catch {
        // Ignore parse errors
      }
    });

    return () => subscription.unsubscribe();
  }, []);

  return (
    <WebSocketContext.Provider value={{ ...state, subscribe }}>
      {children}
    </WebSocketContext.Provider>
  );
}

export function useWebSocketContext() {
  return useContext(WebSocketContext);
}

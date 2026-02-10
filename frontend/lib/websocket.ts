"use client";

import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";
import { useState, useEffect, useCallback, useRef } from "react";
import type { WebSocketEvent, WebSocketConnectionState, UserNotification } from "@/types/websocket";

const WS_URL = process.env.NEXT_PUBLIC_WS_URL || "http://localhost:8080/ws";

export function createStompClient(onConnect?: () => void, onError?: (error: string) => void): Client {
  const client = new Client({
    webSocketFactory: () => new SockJS(WS_URL) as unknown as WebSocket,
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      onConnect?.();
    },
    onStompError: (frame) => {
      onError?.(frame.headers["message"] || "WebSocket error");
    },
    onWebSocketClose: () => {
      onError?.("WebSocket connection closed");
    },
  });

  return client;
}

export function useWebSocket() {
  const [state, setState] = useState<WebSocketConnectionState>({
    connected: false,
    reconnecting: false,
    error: null,
  });
  const clientRef = useRef<Client | null>(null);

  useEffect(() => {
    const client = createStompClient(
      () => setState({ connected: true, reconnecting: false, error: null }),
      (error) => setState({ connected: false, reconnecting: true, error })
    );

    clientRef.current = client;
    client.activate();

    return () => {
      client.deactivate();
      clientRef.current = null;
    };
  }, []);

  const subscribe = useCallback(
    (destination: string, callback: (event: WebSocketEvent) => void) => {
      const client = clientRef.current;
      if (!client?.connected) return () => {};

      const subscription = client.subscribe(destination, (message) => {
        try {
          const event = JSON.parse(message.body) as WebSocketEvent;
          callback(event);
        } catch {
          // Ignore parse errors
        }
      });

      return () => subscription.unsubscribe();
    },
    []
  );

  return { ...state, subscribe, client: clientRef.current };
}

export function usePRUpdates(repositoryId: string | null) {
  const { connected, subscribe } = useWebSocket();
  const [events, setEvents] = useState<WebSocketEvent[]>([]);

  useEffect(() => {
    if (!connected || !repositoryId) return;

    const unsubscribe = subscribe(
      `/topic/repository/${repositoryId}/prs`,
      (event) => {
        setEvents((prev) => [event, ...prev].slice(0, 20));
      }
    );

    return unsubscribe;
  }, [connected, repositoryId, subscribe]);

  return events;
}

export function useNotifications(userId: string | null) {
  const { connected, subscribe } = useWebSocket();
  const [notifications, setNotifications] = useState<UserNotification[]>([]);

  useEffect(() => {
    if (!connected || !userId) return;

    const unsubscribe = subscribe(
      `/queue/user/${userId}/notifications`,
      (event) => {
        const notification = event.payload as unknown as UserNotification;
        setNotifications((prev) => [notification, ...prev].slice(0, 50));
      }
    );

    return unsubscribe;
  }, [connected, userId, subscribe]);

  return notifications;
}

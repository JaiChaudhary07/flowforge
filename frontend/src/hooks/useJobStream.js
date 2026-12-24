import { Client } from "@stomp/stompjs";
import { useEffect, useState } from "react";

function getWsUrl() {
  if (import.meta.env.VITE_WS_URL) {
    return import.meta.env.VITE_WS_URL;
  }
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  return `${protocol}//${window.location.host}/ws`;
}

export function useJobStream(onEvent, enabled = true) {
  const [connected, setConnected] = useState(false);

  useEffect(() => {
    if (!enabled) return;

    const client = new Client({
      brokerURL: getWsUrl(),
      reconnectDelay: 3000,
      onConnect: () => {
        setConnected(true);
        client.subscribe("/topic/jobs", (message) => {
          try {
            onEvent(JSON.parse(message.body));
          } catch {
            // ignore malformed messages
          }
        });
      },
      onDisconnect: () => setConnected(false),
      onWebSocketClose: () => setConnected(false),
    });

    client.activate();
    return () => {
      client.deactivate();
    };
  }, [enabled, onEvent]);

  return { connected };
}

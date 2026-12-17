import { Client } from '@stomp/stompjs';
import { useEffect, useRef, useState } from 'react';
import SockJS from 'sockjs-client';


export function useTopic<T>(topic: string | null, onMessage: (message: T) => void): boolean {
  const handler = useRef(onMessage);
  handler.current = onMessage;
  const [connected, setConnected] = useState(false);

  useEffect(() => {
    if (!topic) return;
    const client = new Client({
      webSocketFactory: () => new SockJS('/ws') as WebSocket, // SockJS: запасной транспорт, если WebSocket недоступен
      reconnectDelay: 3000,
      onConnect: () => {
        setConnected(true);
        client.subscribe(topic, (m) => handler.current(JSON.parse(m.body) as T));
      },
      onWebSocketClose: () => setConnected(false),
    });
    client.activate();
    return () => {
      setConnected(false);
      void client.deactivate();
    };
  }, [topic]);

  return connected;
}

export interface UpdateEvent { type: string; tournamentId: number | null; matchId: number | null }

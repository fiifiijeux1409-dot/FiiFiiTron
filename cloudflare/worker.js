
import { DurableObject } from "cloudflare:workers";

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (url.pathname === "/") {
      return new Response(
        "FiiFiiTron GAME LINK WEB - ONLINE",
        {
          headers: {
            "Content-Type": "text/plain; charset=utf-8"
          }
        }
      );
    }

    if (url.pathname === "/api/create") {
      const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

      const randomBytes = crypto.getRandomValues(
        new Uint8Array(8)
      );

      const code = Array.from(
        randomBytes,
        byte => alphabet[byte % alphabet.length]
      ).join("");

      const wsUrl = new URL(`/room/${code}`, url);
      wsUrl.protocol = url.protocol === "https:" ? "wss:" : "ws:";

      return Response.json({
        success: true,
        roomCode: code,
        websocketUrl: wsUrl.toString(),
        maxPlayers: 2
      });
    }

    const match = url.pathname.match(/^\/room\/([A-Z0-9]{8})$/);

    if (match) {
      if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
        return new Response("WebSocket requis", { status: 426 });
      }

      const id = env.ROOMS.idFromName(match[1]);
      const room = env.ROOMS.get(id);

      return room.fetch(request);
    }

    return new Response("FiiFiiTron - Adresse inconnue", {
      status: 404
    });
  }
};

export class GameRoom extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
  }

  async fetch(request) {
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
      return new Response("WebSocket requis", { status: 426 });
    }

    const existing = this.ctx.getWebSockets();

    if (existing.length >= 2) {
      return new Response("Salle complète", { status: 409 });
    }

    const player = existing.length + 1;

    const pair = new WebSocketPair();
    const client = pair[0];
    const server = pair[1];

    this.ctx.acceptWebSocket(server);
    server.serializeAttachment({ player });

    server.send(JSON.stringify({
      type: "CONNECTED",
      player,
      maxPlayers: 2
    }));

    for (const socket of existing) {
      socket.send(JSON.stringify({
        type: "PLAYER_JOINED",
        player
      }));
    }

    return new Response(null, {
      status: 101,
      webSocket: client
    });
  }

  webSocketMessage(sender, message) {
    for (const socket of this.ctx.getWebSockets()) {
      if (socket !== sender) {
        try {
          socket.send(message);
        } catch (_) {
          // Connexion déjà fermée
        }
      }
    }
  }

  webSocketClose(sender, code, reason) {
    for (const socket of this.ctx.getWebSockets()) {
      if (socket !== sender) {
        try {
          socket.send(JSON.stringify({
            type: "PLAYER_DISCONNECTED"
          }));
        } catch (_) {}
      }
    }
  }

  webSocketError(sender) {
    try {
      sender.close(1011, "Erreur de connexion");
    } catch (_) {}
  }
}

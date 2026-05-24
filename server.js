const { WebSocketServer } = require('ws');

const PORT = process.env.PORT || 8080;
const wss = new WebSocketServer({ port: PORT });

console.log(`[TeamRadar Relay] Running on port ${PORT}`);

wss.on('connection', function connection(ws) {
  console.log(`[+] Client connected (total: ${wss.clients.size})`);

  ws.on('message', function message(data) {
    try {
      const packet = JSON.parse(data.toString());
      const teamHash = packet.teamHash;
      if (!teamHash) return;

      ws.teamHash = teamHash;

      // Broadcast to all OTHER clients with the same teamHash
      wss.clients.forEach(function each(client) {
        if (client !== ws && client.readyState === 1 && client.teamHash === teamHash) {
          client.send(data.toString());
        }
      });
    } catch (e) {
      // Ignore invalid messages
    }
  });

  ws.on('close', () => {
    console.log(`[-] Client disconnected (total: ${wss.clients.size})`);
  });

  ws.on('error', () => {});
});

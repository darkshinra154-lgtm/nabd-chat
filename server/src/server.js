import http from 'node:http';
import crypto from 'node:crypto';
import express from 'express';
import { WebSocketServer } from 'ws';
import { createAiProvider, shouldTriggerGroupAi } from './providers/aiProvider.js';
import { createSmsProvider } from './providers/smsProvider.js';

const PORT = Number(process.env.PORT || 8080);
const aiProvider = createAiProvider(process.env);
const smsProvider = createSmsProvider(process.env);

const app = express();
app.use(express.json({ limit: '1mb' }));

// Simple sliding-window rate limiter per IP
const rateBuckets = new Map();
app.use((req, res, next) => {
  const key = req.ip || 'unknown';
  const now = Date.now();
  const bucket = (rateBuckets.get(key) || []).filter((t) => now - t < 60_000);
  if (bucket.length >= 120) {
    return res.status(429).json({ error: 'Too many requests' });
  }
  bucket.push(now);
  rateBuckets.set(key, bucket);
  next();
});

const requireBearer = (req, res, next) => {
  const auth = req.headers.authorization || '';
  if (!auth.startsWith('Bearer ') || auth.length < 16) {
    return res.status(401).json({ error: 'Missing or invalid Bearer token' });
  }
  next();
};

app.get('/health', (_req, res) => {
  res.json({
    service: 'nabdh-server',
    status: 'ok',
    aiProvider: aiProvider.name,
    aiConfigured: aiProvider.configured,
    smsProvider: smsProvider.name,
    smsConfigured: smsProvider.configured,
    timestamp: new Date().toISOString()
  });
});

app.post('/v1/auth/otp/request', requireBearer, async (req, res) => {
  try {
    const { phoneE164 } = req.body || {};
    const code = String(crypto.randomInt(100000, 999999));
    const result = await smsProvider.sendOtp({ phoneE164, code });
    res.json(result);
  } catch (err) {
    res.status(400).json({ error: err.message });
  }
});

app.post('/v1/ai/group-trigger', requireBearer, async (req, res) => {
  const { message, existingReplies = [], language = 'ar' } = req.body || {};
  if (!shouldTriggerGroupAi(message, existingReplies)) {
    return res.json({ triggered: false, reason: 'Ignored (no mention, AI loop, or duplicate)' });
  }
  const reply = await aiProvider.generateReply({ prompt: message.text, language });
  res.json({
    triggered: true,
    aiTriggerMessageId: message.id,
    deterministicReplyId: `ai_reply_${message.id}`,
    ...reply
  });
});

app.get('/v1/owner/metrics', requireBearer, (_req, res) => {
  res.json({
    note: 'Connect DATABASE_URL PostgreSQL instance to stream live aggregate metrics.',
    usersCount: 0,
    groupsCount: 0,
    channelsCount: 0,
    openReports: 0,
    aiEnabled: true
  });
});

const server = http.createServer(app);
const wss = new WebSocketServer({ server, path: '/ws' });

wss.on('connection', (socket) => {
  socket.send(JSON.stringify({ type: 'welcome', service: 'nabdh-ws' }));
  socket.on('message', (raw) => {
    try {
      const msg = JSON.parse(String(raw));
      if (msg.type === 'ping') {
        socket.send(JSON.stringify({ type: 'pong', ts: Date.now() }));
      }
    } catch {
      socket.send(JSON.stringify({ type: 'error', error: 'Invalid JSON payload' }));
    }
  });
});

if (process.argv[1] && process.argv[1].endsWith('server.js')) {
  server.listen(PORT, () => {
    console.log(`Nabdh reference server listening on http://localhost:${PORT}`);
  });
}

export { app, server };

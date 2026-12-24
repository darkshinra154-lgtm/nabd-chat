export function shouldTriggerGroupAi(message, existingReplies = []) {
  if (!message || message.senderType === 'AI' || message.senderType === 'SYSTEM') return false;
  if (!message.text || !message.text.trim()) return false;
  if (existingReplies.some((r) => r.aiTriggerMessageId === message.id)) return false;
  const mentions = Array.isArray(message.mentions) ? message.mentions : [];
  if (mentions.includes('ai:nabdh')) return true;
  if (/@(?:AI|Nabdh\s*AI|نبض|مساعد\s*نبض)/i.test(message.text)) return true;
  return Boolean(message.replyTarget && message.replyTarget.senderType === 'AI');
}

export function createAiProvider(env = process.env) {
  const provider = env.AI_PROVIDER || 'gemini';
  const apiKey = env.AI_API_KEY || '';
  const model = env.AI_MODEL || 'gemini-2.5-flash';

  return {
    name: provider,
    configured: Boolean(apiKey),
    async generateReply({ prompt, language = 'ar' }) {
      if (!apiKey) {
        return {
          status: 'REQUIRES_CREDENTIALS',
          text:
            language === 'ar'
              ? 'مزود الذكاء الاصطناعي على الخادم غير مُعد بعد (أضف AI_API_KEY في ملف البيئة).'
              : 'Server AI provider is not configured (set AI_API_KEY in environment).'
        };
      }
      if (provider === 'meta_compatible' && env.AI_META_BASE_URL) {
        const res = await fetch(`${env.AI_META_BASE_URL.replace(/\/$/, '')}/chat/completions`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${apiKey}`
          },
          body: JSON.stringify({
            model,
            messages: [{ role: 'user', content: prompt }]
          })
        });
        const data = await res.json();
        return { status: 'OK', text: data?.choices?.[0]?.message?.content ?? '' };
      }
      const res = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] })
        }
      );
      const data = await res.json();
      return {
        status: 'OK',
        text: data?.candidates?.[0]?.content?.parts?.[0]?.text ?? ''
      };
    }
  };
}

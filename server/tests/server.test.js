import test from 'node:test';
import assert from 'node:assert/strict';
import { shouldTriggerGroupAi } from '../src/providers/aiProvider.js';
import { createSmsProvider } from '../src/providers/smsProvider.js';

test('shouldTriggerGroupAi triggers on @AI and prevents loops & duplicates', () => {
  assert.equal(
    shouldTriggerGroupAi({ id: 'm1', senderType: 'USER', text: '@AI ساعدني' }),
    true
  );
  assert.equal(
    shouldTriggerGroupAi({ id: 'm2', senderType: 'USER', text: 'مرحبا للجميع' }),
    false
  );
  assert.equal(
    shouldTriggerGroupAi({ id: 'm3', senderType: 'AI', text: '@AI loop' }),
    false
  );
  assert.equal(
    shouldTriggerGroupAi(
      { id: 'm4', senderType: 'USER', text: '@AI duplicate' },
      [{ aiTriggerMessageId: 'm4' }]
    ),
    false
  );
});

test('createSmsProvider validates E.164 and reports missing credentials honestly', async () => {
  const sms = createSmsProvider({ SMS_PROVIDER: 'mock_dev' });
  await assert.rejects(() => sms.sendOtp({ phoneE164: 'invalid', code: '123456' }));
  const res = await sms.sendOtp({ phoneE164: '+201001234567', code: '123456' });
  assert.equal(res.delivered, false);
  assert.equal(res.status, 'REQUIRES_PRODUCTION_CREDENTIALS');
});

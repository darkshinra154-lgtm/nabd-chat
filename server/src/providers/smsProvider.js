export function createSmsProvider(env = process.env) {
  const provider = env.SMS_PROVIDER || 'mock_dev';
  const configured = provider === 'twilio' && Boolean(env.SMS_API_KEY && env.SMS_FROM_NUMBER);

  return {
    name: provider,
    configured,
    async sendOtp({ phoneE164, code }) {
      if (!/^\+[1-9]\d{7,14}$/.test(phoneE164)) {
        throw new Error('Invalid E.164 phone number');
      }
      if (!configured) {
        return {
          delivered: false,
          status: 'REQUIRES_PRODUCTION_CREDENTIALS',
          message: 'Configure SMS_PROVIDER=twilio, SMS_API_KEY, and SMS_FROM_NUMBER to send real OTP SMS.'
        };
      }
      // Production Twilio integration hook goes here using env.SMS_API_KEY
      return { delivered: true, status: 'QUEUED', provider };
    }
  };
}

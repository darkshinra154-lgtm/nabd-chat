# نبض (Nabdh) — منظومة مراسلة ذكية مستوحاة من WhatsApp

## البنية العامة للمستودع

- **`:app` (تطبيق Android الرئيسي — يعمل مباشرة في المعاينة)**: Kotlin + Jetpack Compose + Material 3 + Arabic RTL / English LTR + Firebase Auth (Google Sign-In / Credential Manager) + Firebase Firestore (`ai-studio-android-nabdh-b7f8ac4e-e54f-40da-b798-e20e022c6d7a`) + Firebase AI Logic (`Firebase.ai`) + Room offline cache/outbox + DataStore.
- **`server/`**: خادم Node.js ESM مرجعي (Express + WebSocket `ws` + مخطط PostgreSQL + عقود OpenAPI + محولات AI/SMS + اختبارات وحدة).
- **`owner-android/`**: هيكل تطبيق مالك/إدارة مستقل (`com.aistudio.nabdh.owner`) مرتبط بعقود الخادم `server/`.
- **`web/`**: صفحات ويب عربية/إنجليزية متجاوبة لروابط الدعوات، مكالمات الضيوف، والفعاليات.
- **`docs/WHATSAPP_FEATURE_PARITY.md`**: مصفوفة الصدق الهندسي لتكافؤ الميزات.

## الأمان والخصوصية

1. لا توجد أي مفاتيح API ثابتة أو حسابات مجهولة (`signInAnonymously`) داخل `:app`.
2. جميع عمليات القراءة والكتابة محمية بقواعد `firestore.rules` (Zero-Trust / Default-Deny) والمختبرة في `firestore.test.js`.
3. عند استدعاء `@AI` داخل المجموعة، تُرسل الرسالة المستدعاة وسياقها المباشر فقط (وليس سجل المجموعة بالكامل)، مع معرّف رد حتمي يمنع التكرار والردود الدائرية.
4. مشاركة الصور تستخدم **Android Photo Picker** بدون صلاحيات تخزين واسعة.

## المتغيرات البيئية والخدمات الاختيارية للخادم المستقل (`server/.env.example`)

- `DATABASE_URL`: رابط PostgreSQL لإدارة السيرفر المستقل.
- `JWT_SECRET`: سر توقيع جلسات لوحة المالك والخادم.
- `SMS_PROVIDER` / `SMS_API_KEY`: لإرسال OTP حقيقي عبر SMS.
- `AI_PROVIDER` (`gemini` | `meta_compatible`) / `AI_API_KEY`: لتبديل مزود الذكاء الاصطناعي على الخادم.
- `LIVEKIT_URL` / `LIVEKIT_API_KEY` / `LIVEKIT_API_SECRET`: لبث الصوت والفيديو الفعلي عبر WebRTC.

## الاختبارات

- اختبارات قواعد Firestore:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- اختبارات وحدة Android (بما فيها `AiMentionEngine` والتحقق من `E.164`):
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- اختبارات الخادم المرجعي:
  ```bash
  node --test server/tests/server.test.js
  ```

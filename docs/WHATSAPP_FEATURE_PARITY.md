# مصفوفة تكافؤ ميزات نبض (Nabdh) مع WhatsApp

> **ملاحظة الصدق الهندسي:** تصنّف هذه الوثيقة كل ميزة بصراحة تامة بين ما هو **منفّذ ويعمل فعلياً داخل تطبيق Android المتصل بـ Firebase**، وما هو **منفّذ جزئياً (بانتظار بنية خارجية)**، وما **يتطلب خدمة خارجية أو بيانات اعتماد إنتاجية**.

| الفئة | الميزة | الحالة | التفاصيل |
| --- | --- | --- | --- |
| الهوية والتصميم | علامة مستقلة `نبض / Nabdh` مع أيقونة تكيفية وخط Cairo + Plus Jakarta Sans | Implemented | مكتمل داخل `:app` |
| اللغة والاتجاه | العربية (RTL) افتراضياً + تبديل فوري إلى الإنجليزية (LTR) | Implemented | عبر `LocalLayoutDirection` و `DataStore` |
| المظهر | فاتح / داكن / حسب النظام + التحكم بحجم الخط | Implemented | `NabdhTheme` + `PreferencesStore` |
| المصادقة | تسجيل الدخول الآمن عبر Google Sign-In + Credential Manager | Implemented | متكامل مع Firebase Auth دون أي حسابات مجهولة |
| المصادقة | التحقق عبر رسائل SMS OTP حقيقية | Requires Production Credentials | يتطلب مزود SMS (مثل Twilio / AWS SNS / Vonage) عبر خادم `server/` |
| الملف الشخصي | الاسم الظاهر، اسم المستخدم الفريد، الدولة ومفتاح الاتصال، النبذة، رمز QR | Implemented | محفوظ في `users` و `public_profiles` |
| الدردشات الفردية | محادثات فورية حقيقية مع مؤشرات الإرسال والقراءة والمسودات | Implemented | Firebase Firestore + Room offline cache/outbox |
| الدردشات | الرد، التعديل، الحذف للجميع، التثبيت، التمييز بنجمة، التفاعلات، العرض مرة واحدة | Implemented | مع التحقق من الصلاحيات عبر `firestore.rules` |
| الدردشات | فلاتر (الكل، غير مقروءة، المفضلة، المجموعات، المؤرشفة) + البحث الفوري | Implemented | داخل `ChatsListScreen` |
| الوسائط | مشاركة الصور عبر Android Photo Picker بدون صلاحيات تخزين واسعة | Implemented | متوافق مع سياسات Google Play |
| الصوت | تسجيل الملاحظات الصوتية (`RECORD_AUDIO`) مع طلب الصلاحية وقت التشغيل | Partially Implemented | واجهة التسجيل والمدة مدمجة؛ رفع ملفات الصوت السحابي يتطلب Cloud Storage/S3 |
| المجموعات | إنشاء مجموعات، صلاحيات المشرفين، الرسائل المؤقتة، روابط ودعوات QR | Implemented | مع عزل الأعضاء بقواعد `memberUids` |
| الاستطلاعات | استطلاعات رأي متعددة الخيارات أو مجهولة مع تصويت لحظي | Implemented | `polls` + `votes` |
| الفعاليات | إنشاء فعاليات، تأكيد الحضور (حاضر/ربما/معتذر)، رمز دعوة ورابط مكالمة | Implemented | `events` + `rsvps` + صفحة ويب `web/events/` |
| الذكاء الاصطناعي | مساعد نبض الذكي المستقل (دردشة متدفقة + تحليل الصور + ذاكرة قابلة للإيقاف) | Implemented | عبر Firebase AI Logic (`Firebase.ai`) بدون أي مفاتيح ثابتة |
| الذكاء الاصطناعي | استدعاء `@AI` داخل المجموعات مع منع التكرار والرد التلقائي الدائري | Implemented | `AiMentionEngine` + معرّف رد حتمي `ai_reply_<triggerId>` |
| الذكاء الاصطناعي | تلخيص وترجمة الرسائل الفردية بالذكاء الاصطناعي | Implemented | من قائمة خيارات الرسالة |
| الذكاء الاصطناعي | ربط نماذج خارجية إضافية (مثل Meta Llama API) | Requires External Service | متوفر كـ Adapter جاهز في `server/src/providers/aiProvider.js` |
| التحديثات والحالات | حالات نصية ملونة، المشاهدات، الإعجابات، انتهاء بعد 24 ساعة | Implemented | `statuses` |
| القنوات | إنشاء قنوات، المتابعة وإلغاء المتابعة، نشر المنشورات، شارة التوثيق | Implemented | `channels` + `posts` |
| المجتمعات | إنشاء مجتمعات، قناة إعلانات رسمية، رابط دعوة ورمز QR | Implemented | `communities` |
| الرسائل المجدولة | حفظ وعرض وحذف الرسائل المجدولة | Partially Implemented | محفوظة في Firestore؛ الإرسال التلقائي في الخلفية يتطلب Cloud Scheduler / `server/` worker |
| الأجهزة المرتبطة | عرض وربط وفصل الأجهزة المرتبطة بالحساب | Implemented | `users/{uid}/devices` |
| النسخ الاحتياطي | إنشاء بيانات نسخ احتياطي مشفّرة ومسح الذاكرة المؤقتة (Room) | Partially Implemented | إدارة البيانات الوصفية وتفريغ الكاش تعمل؛ التخزين السحابي المشفّر للملفات يتطلب Object Storage |
| الإشعارات الفورية (FCM) | إشعارات لحظية والتطبيق مغلق | Requires External Service | يتطلب نشر خادم إرسال FCM + Cloud Functions |
| المكالمات الصوتية والمرئية | سجل المكالمات، إنشاء رابط مكالمة، شاشة الإشارة النشطة والمؤقت | Partially Implemented | الإشارات والسجل متزامنان في Firestore |
| المكالمات الصوتية والمرئية | بث الصوت والفيديو الحقيقي عبر الإنترنت | Requires External Service | يتطلب نشر خادم وسائط WebRTC / LiveKit + TURN |
| التشفير التام E2EE | عزل بيانات المستخدمين وقواعد zero-trust صارمة | Implemented | تم التحقق منها عبر اختبارات `firestore.test.js` |
| التشفير التام E2EE | بروتوكول Signal / Double Ratchet للمفاتيح من طرف إلى طرف | Not Implemented | موثّق كمرحلة إنتاجية لاحقة |
| لوحة المالك والخادم المستقل | `server/` (REST + WebSocket + PostgreSQL) و `owner-android/` و `web/` | Partially Implemented | هياكل تشغيلية حقيقية مرفقة في المستودع؛ تحتاج استضافة وبيانات اعتماد PostgreSQL |

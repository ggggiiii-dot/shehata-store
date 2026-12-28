# تعديلات هذه الجولة (فوق matjar-fixed.zip)

## 1. جدول الإصدارات (migration 0007)
- جدول `app_versions` يحفظ كل نسخة مرفوعة، وحالته: pending / approved / rejected.
- **التحديث لم يعد يلمس صف التطبيق**: يُسجَّل في `app_versions`، فيظل التطبيق ظاهرًا في المتجر
  بنسخته المنشورة حتى يوافق الأدمن. (كان بيختفي قبل كده.)
- `approve_app_version(version_id)`: تنسخ بيانات النسخة إلى صف التطبيق، وترفض الطلبات المعلّقة
  الأخرى لنفس التطبيق، ثم يبدأ خط النشر على GitHub.
- `reject_app_version(version_id, reason)`: رفض بسبب مكتوب، والتطبيق يبقى على نسخته.
- `finalize_app_version(app_id, version_code)`: بعد نجاح النشر، تحذف صفوف الإصدارات الأقدم.
- خط النشر بقى يحذف أيضًا **إصدارات GitHub القديمة** لنفس التطبيق (`gh release delete --cleanup-tag`).
- مُشغّل `protect_app_version_row` يمنع المطوّر من رفع نسخة لتطبيق ليس له، أو رقم إصدار أقل من المنشور،
  أو تعديل نسخة بعد رفعها.
- تطبيق الإدارة: قسم «طلبات تحديث معلّقة» مع موافقة/رفض.

## 2. إخفاء البيانات الشخصية افتراضيًا
- عمود `profiles.show_personal_data` (افتراضيًا `false`).
- العرض `public_developers` يعيد `age` و`gender` و`address` بقيمة NULL إلا إذا فعّل المطوّر المفتاح.
  البريد ووسائل التواصل تظهر دائمًا.
- مفتاح في «تعديل بياناتي»: «إظهار بياناتي الشخصية للزوار».

## 3. الربط بـSupabase (publishable key)
- `gradle.properties` في المشروعين: `supabaseUrl` و`supabaseAnonKey` = مفتاح `sb_publishable_...`.
- لا تغيير مطلوب في الكود: `AuthHeaderInterceptor` يرسل `apikey` دائمًا، و`Authorization: Bearer`
  فقط عند وجود جلسة (توكن الدخول). هذا هو السلوك الصحيح مع publishable key.
- `AppConfig` بقى له `isConfigured`، ولو العنوان فارغ يستخدم عنوانًا غير صالح شكليًا حتى يفتح
  التطبيق ويعرض رسالة عربية بدل أن يتوقف عند الإقلاع.

## 4. التحقق الحقيقي على المشروع (لا مجرد قراءة كود)
شُغّل على المشروع الفعلي `oxxvjdzmumqcqybdehut`:
- `GET /rest/v1/public_apps` و`public_developers` بـ`apikey` فقط → 200 ومصفوفة فارغة.
- `GET /rest/v1/profiles` بـ`apikey` فقط → 401 و`42501 permission denied` (RLS/Grants شغالة).
- `POST /rest/v1/rpc/username_available` → 200 و`true`.
- `POST /rest/v1/rpc/admin_stats` بلا حساب أدمن → 401 و`forbidden`.
- `POST /auth/v1/signup` بجسم فارغ → 200 مع access_token و`is_anonymous: true`.

## 5. البناء
- `store-app` و`admin-app`: `assembleDebug` ناجح على هذه الشجرة (SDK 35، JDK 17، Gradle 8.9).
- `store-app` `assembleRelease` ناجح أيضًا بمفتاح تجريبي (436 كيلوبايت، بلا تحذيرات R8).
- `admin-app` `assembleRelease` لم يكتمل في بيئة البناء (نواة واحدة، سقف مدة الأمر دقيقتان،
  وخطوة R8 وحدها تحتاج أكثر من ذلك). يعاد على جهاز عادي.

## 6. سبب الرفض يوصل للمطوّر (جولة ثانية)
- الأدمن لا يستطيع تأكيد الرفض قبل كتابة سبب: `AdminPendingAppsScreen.kt` سطر 214 (رفض إصدار)
  وسطر 246 (رفض تطبيق) — `enabled = reason.isNotBlank()`.
- السبب يُخزَّن في `apps.rejection_reason` (0001 سطر 68) و`app_versions.rejection_reason`
  (0007 سطر 29) عبر `reject_app_version` (0007 سطر 153) و`AppRepository.setStatus` (سطر 273).
- المطوّر يرى السبب في تطبيقه:
  - `MyAppsScreen.kt` سطر 66 لتطبيق مرفوض.
  - `AppStatsScreen.kt` سطر 127 داخل `VersionRow` (سطر 109) لكل إصدار مرفوض،
    والبيانات تأتي من `AppStatsViewModel.loadVersions` (سطر 56) عبر `versionsFor(appId)`.
  - النص في `feature-store/.../strings.xml`: `app_version_rejected_reason`.

## 7. لا placeholders
- `githubOwner=ggggiiii-dot`، `githubRepo=shehata-store`، `storeHost=ggggiiii-dot.github.io`
  في المشروعين. `AppConfig` يبني منهما: `https://ggggiiii-dot.github.io/shehata-store/...`
  (لذلك `storeHost` نطاق فقط، والمستودع يُضاف من `githubRepo`).

## 8. مفتاح التوقيع
- مفتاح جديد: `store-release.jks` (RSA 4096، صالح 10000 يوم، alias `shehata-store`).
  ملف المفتاح وكلمة سره خارج الأرشيف، في `/downloads/store-release.jks`
  و`/downloads/store-keystore-credentials.txt`.
- نسخة release لتطبيق المتجر موقّعة بهذا المفتاح (بصمة SHA-256 تبدأ بـ`fd2337ba`).
- مفتاح F-Droid لفهرس الريبو يجب أن يكون **مفتاحًا آخر** (حسب CHANGES.md) ولا يُستخدم نفسه.

## 9. حالة البناء النهائية
- store-app: debug ناجح، release ناجح وموقّع بالمفتاح الجديد.
- admin-app: debug ناجح. release لم يكتمل في بيئة البناء (نواة واحدة، سقف الأمر دقيقتين،
  وR8 يحتاج أكثر). أُضيفت خطوة بناء release في `.github/workflows/build-apks.yml` تعمل
  على GitHub Runner (ذاكرة وذاكرة معالجة أكبر)، وتقرأ المفتاح من Secrets.

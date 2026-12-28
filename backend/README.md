# الخلفية (Supabase)

## الترتيب الإلزامي

شغّل الملفات في **SQL Editor** واحدًا بعد الآخر:

1. `migrations/0001_schema.sql` — الجداول والفهارس والقيود.
2. `migrations/0002_functions.sql` — الدوال والمُشغّلات (عدّاد التنزيلات، متوسط التقييم، الإشعارات، حماية الحالة).
3. `migrations/0003_rls.sql` — سياسات أمان الصفوف على كل الجداول.
4. `migrations/0004_views.sql` — العروض العامة التي يقرأ منها الزائر.
5. `migrations/0005_storage.sql` — مخازن الملفات وسياساتها.

## بعد التشغيل

- فعّل **Anonymous sign-ins** من إعدادات Authentication (يحتاجه الزائر للتقييم والمتابعة).
- أنشئ حسابك، ثم `update public.profiles set role = 'admin' where username = '...';`
- انشر دالة النشر:
  ```bash
  supabase functions deploy publish-app
  supabase secrets set GITHUB_OWNER=... GITHUB_REPO=... GITHUB_TOKEN=...
  ```

## الجداول باختصار

| الجدول | الغرض |
|---|---|
| `profiles` | بيانات المطوّر (بلا كلمة مرور) |
| `apps` | التطبيقات بكل حالاتها |
| `app_screenshots` | لقطات الشاشة |
| `reviews` | التقييمات 1..10 (تقييم واحد لكل مستخدم لكل تطبيق) |
| `app_downloads` | سجل التنزيلات (يزيد عدّاد التطبيق) |
| `page_followers` | متابعة الصفحات (أساس الإشعارات) |
| `page_blocks` | المحظورون من صفحة مطوّر |
| `reports` | الإبلاغات عن الصفحات |
| `invitations` | دعوات الصفحة |
| `notifications` | إشعارات التحديثات (تُقرأ بالاستقصاء) |
| `store_installs` | أجهزة ثبّتت المتجر |
| `admin_audit_log` | سجل أعمال الإدارة |

## ملاحظات أمنية

- كلمة المرور في `auth.users` فقط.
- `service_role` لا يظهر في أي تطبيق؛ مكانه GitHub Secrets ودالة Edge.
- الأدمن يُحدَّد بدالة `is_admin()` داخل قاعدة البيانات، لا بمفتاح في التطبيق.

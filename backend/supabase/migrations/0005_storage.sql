-- ============================================================================
-- مخازن الملفات (Supabase Storage) وسياساتها.
-- icons / screenshots / avatars: عامة للقراءة (الصور تُعرض في صفحة التطبيق).
-- apk-staging: خاص، لا يقرأه إلا الأدمن عبر دالة النشر، ويُحذف بعد النقل إلى GitHub.
-- ============================================================================

insert into storage.buckets (id, name, public, file_size_limit)
values
    ('icons', 'icons', true, 2097152),
    ('screenshots', 'screenshots', true, 5242880),
    ('avatars', 'avatars', true, 2097152),
    ('apk-staging', 'apk-staging', false, 209715200)
on conflict (id) do update
    set public = excluded.public,
        file_size_limit = excluded.file_size_limit;

-- ===================== قراءة عامة للصور =====================
drop policy if exists "public images read" on storage.objects;
create policy "public images read" on storage.objects
    for select to anon, authenticated
    using (bucket_id in ('icons', 'screenshots', 'avatars'));

-- ===================== رفع الصور: كل مستخدم في مجلد يحمل معرّفه =====================
drop policy if exists "images insert own folder" on storage.objects;
create policy "images insert own folder" on storage.objects
    for insert to authenticated
    with check (
        bucket_id in ('icons', 'screenshots', 'avatars')
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "images update own folder" on storage.objects;
create policy "images update own folder" on storage.objects
    for update to authenticated
    using (
        bucket_id in ('icons', 'screenshots', 'avatars')
        and (storage.foldername(name))[1] = auth.uid()::text
    )
    with check (
        bucket_id in ('icons', 'screenshots', 'avatars')
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "images delete own folder" on storage.objects;
create policy "images delete own folder" on storage.objects
    for delete to authenticated
    using (
        bucket_id in ('icons', 'screenshots', 'avatars')
        and (storage.foldername(name))[1] = auth.uid()::text
    );

-- ===================== مخزن الـAPK المؤقت =====================
-- الرفع فقط لصاحب المجلد، والقراءة للأدمن (لو أراد فحص الملف يدويًا).
drop policy if exists "apk staging insert own folder" on storage.objects;
create policy "apk staging insert own folder" on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'apk-staging'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "apk staging admin read" on storage.objects;
create policy "apk staging admin read" on storage.objects
    for select to authenticated
    using (bucket_id = 'apk-staging' and public.is_admin(auth.uid()));

-- ملاحظة: حذف الملف من apk-staging بعد النشر تقوم به GitHub Actions
-- بمفتاح service_role (خارج RLS)، لأن التطبيق لا يملك صلاحية الحذف.

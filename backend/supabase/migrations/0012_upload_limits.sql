-- شغّل هذا الملف بعد 0011
-- 1) منع أي حساب مجهول من إنشاء صف تطبيق (المجهول يقيّم ويبلّغ ويتابع فقط)
-- 2) حدود استخدام يومية لمخزن القطع: عدد القطع والحجم الكلي وعدد محاولات الرفع

create or replace function public.is_anonymous_request() returns boolean
language sql stable
as $$
    select coalesce((auth.jwt() ->> 'is_anonymous')::boolean, false);
$$;

comment on function public.is_anonymous_request() is
    'صحيح لو الطلب الحالي جاي من حساب مجهول (anonymous sign-in).';

drop policy if exists apps_insert_own on public.apps;
create policy apps_insert_own on public.apps for insert to authenticated
    with check (
        developer_id = auth.uid()
        and status = 'pending'
        and not public.is_anonymous_request()
        and public.is_active_developer(auth.uid())
    );

drop policy if exists app_versions_insert on public.app_versions;
create policy app_versions_insert on public.app_versions for insert to authenticated
    with check (
        developer_id = auth.uid()
        and not public.is_anonymous_request()
        and exists (
            select 1 from public.apps a
            where a.id = app_versions.app_id and a.developer_id = auth.uid()
        )
    );

-- حصة الرفع: 500 ميجا و60 قطعة و5 محاولات رفع في آخر 24 ساعة لكل مستخدم
create or replace function public.upload_quota_ok(p_user uuid) returns boolean
language sql stable security definer set search_path = public, storage
as $$
    select coalesce(sum((o.metadata ->> 'size')::bigint), 0) <= 524288000
       and count(*) <= 60
       and count(distinct split_part(o.name, '/', 2)) <= 5
    from storage.objects o
    where o.bucket_id = 'apk-chunks'
      and o.created_at > now() - interval '24 hours'
      and split_part(o.name, '/', 1) = p_user::text;
$$;

grant execute on function public.upload_quota_ok(uuid) to authenticated;

drop policy if exists apk_chunks_insert on storage.objects;
create policy apk_chunks_insert on storage.objects for insert to authenticated
    with check (
        bucket_id = 'apk-chunks'
        and (storage.foldername(name))[1] = auth.uid()::text
        and public.is_active_developer(auth.uid())
        and public.upload_quota_ok(auth.uid())
    );

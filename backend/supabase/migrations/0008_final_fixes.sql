-- شغّل هذا الملف بعد 0001..0007

-- 1) حذف الإصدارات كان متاحًا لأي زائر
revoke execute on function public.finalize_app_version(uuid, bigint) from public, anon;
grant execute on function public.finalize_app_version(uuid, bigint) to authenticated, service_role;

-- 2) سياسات كانت تقرأ جداول لا يراها المستخدم: الحظر لا يعمل، والإبلاغ يفشل دائمًا
create or replace function public.is_blocked(p_developer uuid) returns boolean
language sql stable security definer set search_path = public as $$
    select exists (select 1 from page_blocks where developer_id = p_developer and blocked_user_id = auth.uid());
$$;

create or replace function public.is_active_developer(p_developer uuid) returns boolean
language sql stable security definer set search_path = public as $$
    select exists (select 1 from profiles where id = p_developer and status = 'active');
$$;

drop policy if exists reviews_insert on public.reviews;
create policy reviews_insert on public.reviews for insert to authenticated
    with check (
        user_id = auth.uid()
        and exists (select 1 from public.apps a
                    where a.id = app_id and a.status = 'approved' and not public.is_blocked(a.developer_id))
    );

drop policy if exists followers_insert on public.page_followers;
create policy followers_insert on public.page_followers for insert to authenticated
    with check (user_id = auth.uid() and not public.is_blocked(developer_id));

drop policy if exists reports_insert on public.reports;
create policy reports_insert on public.reports for insert to authenticated
    with check (reporter_id = auth.uid() and public.is_active_developer(developer_id));

drop policy if exists reports_select_own on public.reports;
create policy reports_select_own on public.reports for select to authenticated
    using (reporter_id = auth.uid());

-- 3) الزائر يرى النسخة المنشورة فعلًا إلى أن ينجح خط النشر
alter table public.apps
    add column if not exists live_version_code bigint,
    add column if not exists live_version_name text,
    add column if not exists live_sha256 text,
    add column if not exists live_size_bytes bigint,
    add column if not exists live_changelog text;

update public.apps
set live_version_code = version_code, live_version_name = version_name, live_sha256 = apk_sha256,
    live_size_bytes = apk_size_bytes, live_changelog = changelog
where apk_url <> '' and live_version_code is null;

create or replace function public.sync_live_version() returns trigger
language plpgsql set search_path = public as $$
begin
    if tg_op = 'UPDATE' then
        -- خط النشر وحده يغيّر published_at
        if new.published_at is distinct from old.published_at and new.apk_url <> '' then
            new.live_version_code := new.version_code;
            new.live_version_name := new.version_name;
            new.live_sha256 := new.apk_sha256;
            new.live_size_bytes := new.apk_size_bytes;
            new.live_changelog := new.changelog;
        else
            new.live_version_code := old.live_version_code;
            new.live_version_name := old.live_version_name;
            new.live_sha256 := old.live_sha256;
            new.live_size_bytes := old.live_size_bytes;
            new.live_changelog := old.live_changelog;
        end if;
    else
        new.live_version_code := null;
        new.live_version_name := null;
        new.live_sha256 := null;
        new.live_size_bytes := null;
        new.live_changelog := null;
    end if;
    return new;
end $$;

-- الأعمدة الجديدة لا تُحتسب تعديلًا من المطوّر
create or replace function public.protect_app_row() returns trigger
language plpgsql security definer set search_path = public as $$
declare skip text[] := array['updated_at','status','rejection_reason',
    'live_version_code','live_version_name','live_sha256','live_size_bytes','live_changelog'];
begin
    if auth.uid() is null or public.is_admin(auth.uid()) or pg_trigger_depth() > 1 then
        return new;
    end if;
    if not exists (select 1 from profiles where id = auth.uid() and status = 'active') then
        raise exception 'account not active' using errcode = '42501';
    end if;
    if new.package_name !~ '^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$'
       or (new.apk_path <> '' and (new.apk_path not like new.developer_id::text || '/%' or new.apk_path like '%..%')) then
        raise exception 'invalid package or path' using errcode = '23514';
    end if;
    if tg_op = 'INSERT' then
        new.status := 'pending'; new.apk_url := ''; new.published_at := null;
        new.download_count := 0; new.rating_avg := 0; new.rating_count := 0;
        new.current_version_id := null;
    else
        new.developer_id := old.developer_id; new.apk_url := old.apk_url;
        new.published_at := old.published_at; new.created_at := old.created_at;
        new.download_count := old.download_count;
        new.rating_avg := old.rating_avg; new.rating_count := old.rating_count;
        if (to_jsonb(new) - skip) is distinct from (to_jsonb(old) - skip) then
            new.status := 'pending';
        end if;
    end if;
    return new;
end $$;

drop trigger if exists apps_sync_live on public.apps;
create trigger apps_sync_live before insert or update on public.apps
    for each row execute function public.sync_live_version();

drop view if exists public.public_apps;
create view public.public_apps with (security_invoker = false) as
select a.id, a.developer_id, a.package_name, a.store_name_ar, a.store_name_en,
    a.short_description, a.long_description, a.icon_url, a.category, a.age_min, a.age_max,
    a.permissions, a.privacy_policy_url, a.website_url, a.tags,
    coalesce(a.live_version_code, a.version_code) as version_code,
    coalesce(a.live_version_name, a.version_name) as version_name,
    a.apk_url,
    coalesce(a.live_sha256, a.apk_sha256) as apk_sha256,
    coalesce(a.live_size_bytes, a.apk_size_bytes) as apk_size_bytes,
    coalesce(a.live_changelog, a.changelog) as changelog,
    a.status, a.download_count, a.rating_avg, a.rating_count,
    a.published_at, a.created_at, a.updated_at
from public.apps a
join public.profiles p on p.id = a.developer_id
where a.status = 'approved' and p.status = 'active' and a.apk_url <> '';
grant select on public.public_apps to anon, authenticated;

-- الإشعار بعد النشر الفعلي، لا عند الموافقة
create or replace function public.notify_app_update() returns trigger
language plpgsql security definer set search_path = public as $$
declare v_page text;
begin
    if new.status = 'approved' and new.live_version_code is distinct from old.live_version_code then
        select coalesce(nullif(page_name, ''), full_name_ar) into v_page
        from profiles where id = new.developer_id;
        insert into notifications (developer_id, app_id, title, body)
        values (new.developer_id, new.id, 'تحديث متاح: ' || new.store_name_ar,
            'في تحديث متاح للتطبيق ' || new.store_name_ar || ' من صفحة ' || coalesce(v_page, 'المطوّر'));
    end if;
    return new;
end $$;

create or replace function public.approve_app_version(p_version_id uuid) returns void
language plpgsql security definer set search_path = public as $$
declare v public.app_versions;
begin
    if not public.is_admin(auth.uid()) then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    select * into v from app_versions where id = p_version_id for update;
    if v.id is null then raise exception 'version not found' using errcode = 'P0002'; end if;
    if v.status <> 'pending' then raise exception 'version is not pending' using errcode = '23514'; end if;

    update app_versions set status = 'approved', reviewed_at = now(), rejection_reason = '' where id = v.id;
    update app_versions set status = 'rejected', reviewed_at = now(),
        rejection_reason = 'استُبدل بإصدار أحدث وافق عليه الأدمن'
    where app_id = v.app_id and status = 'pending' and id <> v.id;
    update apps set version_code = v.version_code, version_name = v.version_name, apk_path = v.apk_path,
        apk_sha256 = v.apk_sha256, apk_size_bytes = v.apk_size_bytes, changelog = v.changelog,
        status = 'approved', rejection_reason = '', current_version_id = v.id
    where id = v.app_id;
end $$;

create or replace function public.unapprove_app_version(p_version_id uuid) returns void
language plpgsql security definer set search_path = public as $$
declare v public.app_versions;
begin
    if not public.is_admin(auth.uid()) then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    update app_versions set status = 'pending', reviewed_at = null
    where id = p_version_id and status = 'approved' returning * into v;
    if v.id is null then return; end if;
    update apps set version_code = live_version_code, version_name = live_version_name,
        apk_sha256 = live_sha256, apk_size_bytes = live_size_bytes, changelog = live_changelog,
        apk_path = '', current_version_id = null
    where id = v.app_id and live_version_code is not null and live_version_code < v.version_code;
end $$;
revoke execute on function public.unapprove_app_version(uuid) from public, anon;
grant execute on function public.unapprove_app_version(uuid) to authenticated;

-- 4) GitHub يرفض ملفات أكبر من 100 ميجابايت على gh-pages
update storage.buckets set file_size_limit = 99614720 where id = 'apk-staging';

-- 5) الأدمن لم تكن له سياسة تعديل على apps، فالموافقة والرفض والإخفاء لا تغيّر شيئًا
drop policy if exists apps_update_admin on public.apps;
create policy apps_update_admin on public.apps for update to authenticated
    using (public.is_admin(auth.uid())) with check (public.is_admin(auth.uid()));

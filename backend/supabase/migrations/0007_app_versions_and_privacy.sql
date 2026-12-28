-- ============================================================================
-- 0007: جدول الإصدارات + إخفاء البيانات الشخصية عن الزوار
-- يُشغَّل بعد 0001..0006.
-- الهدف: التطبيق المنشور يفضل ظاهر في المتجر بنسخته المنشورة، وأي تحديث ينتظر
-- في جدول app_versions حتى يوافق الأدمن. بعد الموافقة تُنقل بيانات الإصدار إلى
-- صف التطبيق (apps) ويُحذف الإصدار القديم بعد نجاح النشر.
-- ============================================================================

-- ===================== 1) مفتاح الخصوصية =====================
alter table public.profiles
    add column if not exists show_personal_data boolean not null default false;

comment on column public.profiles.show_personal_data is
    'false = العنوان والسن والنوع مخفية عن الزوار (الافتراضي). true = تظهر كما سجّلها المطوّر.';

-- ===================== 2) جدول الإصدارات =====================
create table if not exists public.app_versions (
    id uuid primary key default gen_random_uuid(),
    app_id uuid not null references public.apps (id) on delete cascade,
    developer_id uuid not null references public.profiles (id) on delete cascade,
    version_code bigint not null check (version_code > 0),
    version_name text not null,
    apk_path text not null default '',
    apk_url text not null default '',
    apk_sha256 text not null default '',
    apk_size_bytes bigint not null default 0,
    changelog text not null default '',
    status text not null default 'pending' check (status in ('pending', 'approved', 'rejected')),
    rejection_reason text not null default '',
    created_at timestamptz not null default now(),
    reviewed_at timestamptz,
    unique (app_id, version_code)
);

create index if not exists app_versions_app_idx on public.app_versions (app_id, version_code desc);
create index if not exists app_versions_status_idx on public.app_versions (status);

-- نسخة التطبيق المنشورة حاليًا
alter table public.apps
    add column if not exists current_version_id uuid references public.app_versions (id) on delete set null;

-- نُسجّل كل تطبيق موجود كإصدار منشور (ترحيل مرة واحدة)
insert into public.app_versions
    (app_id, developer_id, version_code, version_name, apk_path, apk_url, apk_sha256,
     apk_size_bytes, changelog, status, reviewed_at)
select a.id, a.developer_id, a.version_code, a.version_name, a.apk_path, a.apk_url,
       a.apk_sha256, a.apk_size_bytes, a.changelog, 'approved', now()
from public.apps a
where a.status = 'approved'
on conflict (app_id, version_code) do nothing;

-- نربط كل تطبيق بإصداره المنشور الحالي
update public.apps a
set current_version_id = v.id
from public.app_versions v
where v.app_id = a.id
  and v.version_code = a.version_code
  and a.current_version_id is null;

-- ===================== 3) حماية صفوف الإصدارات =====================
create or replace function public.protect_app_version_row()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_current bigint;
begin
    if auth.uid() is null or public.is_admin(auth.uid()) or pg_trigger_depth() > 1 then
        return new;
    end if;

    if not exists (select 1 from public.profiles p where p.id = auth.uid() and p.status = 'active') then
        raise exception 'account not active' using errcode = '42501';
    end if;

    if tg_op = 'INSERT' then
        -- لا يرفع إلا لصالح تطبيقه هو
        if not exists (
            select 1 from public.apps a
            where a.id = new.app_id and a.developer_id = auth.uid()
        ) then
            raise exception 'not your app' using errcode = '42501';
        end if;
        select version_code into v_current from public.apps where id = new.app_id;
        if new.version_code <= coalesce(v_current, 0) then
            raise exception 'version must be greater than published version' using errcode = '23514';
        end if;
        new.status := 'pending';
        new.developer_id := auth.uid();
        new.rejection_reason := '';
        new.reviewed_at := null;
        return new;
    end if;

    raise exception 'versions are immutable' using errcode = '42501';
end;
$$;

drop trigger if exists app_versions_protect on public.app_versions;
create trigger app_versions_protect
    before insert or update on public.app_versions
    for each row execute function public.protect_app_version_row();

-- ===================== 4) قرارات الأدمن =====================
-- الموافقة: تُنسخ بيانات الإصدار إلى صف التطبيق، فيظهر للمستخدمين فورًا بعد النشر.
create or replace function public.approve_app_version(p_version_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v public.app_versions;
begin
    if not public.is_admin(auth.uid()) then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    select * into v from public.app_versions where id = p_version_id for update;
    if v.id is null then
        raise exception 'version not found' using errcode = 'P0002';
    end if;
    if v.status <> 'pending' then
        raise exception 'version is not pending' using errcode = '23514';
    end if;

    update public.app_versions
    set status = 'approved', reviewed_at = now(), rejection_reason = ''
    where id = v.id;

    -- أي طلب آخر معلّق لنفس التطبيق يُرفض تلقائيًا (استُبدل بإصدار أحدث)
    update public.app_versions
    set status = 'rejected', reviewed_at = now(), rejection_reason = 'استُبدل بإصدار أحدث وافق عليه الأدمن'
    where app_id = v.app_id and status = 'pending' and id <> v.id;

    update public.apps
    set version_code = v.version_code,
        version_name = v.version_name,
        apk_path = v.apk_path,
        apk_sha256 = v.apk_sha256,
        apk_size_bytes = v.apk_size_bytes,
        changelog = v.changelog,
        status = 'approved',
        rejection_reason = '',
        published_at = now(),
        current_version_id = v.id
    where id = v.app_id;
end;
$$;

create or replace function public.reject_app_version(p_version_id uuid, p_reason text)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_admin(auth.uid()) then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    update public.app_versions
    set status = 'rejected', reviewed_at = now(), rejection_reason = coalesce(p_reason, '')
    where id = p_version_id and status = 'pending';

    if not found then
        raise exception 'version is not pending' using errcode = '23514';
    end if;
end;
$$;

-- بعد نجاح النشر: حذف الإصدارات الأقدم (صفوفها). الملفات تُحذف من GitHub Releases في خط النشر.
create or replace function public.finalize_app_version(p_app_id uuid, p_version_code bigint)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if auth.uid() is not null and not public.is_admin(auth.uid()) then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    delete from public.app_versions
    where app_id = p_app_id and version_code < p_version_code;

    -- ملف الـAPK المؤقت لم يعد له لزوم
    update public.apps set apk_path = '' where id = p_app_id;
end;
$$;

grant execute on function public.approve_app_version(uuid) to authenticated;
grant execute on function public.reject_app_version(uuid, text) to authenticated;
grant execute on function public.finalize_app_version(uuid, bigint) to authenticated;

-- ===================== 5) العروض العامة بعد إخفاء البيانات =====================
create or replace view public.public_developers
with (security_invoker = false)
as
select
    p.id,
    p.page_name,
    p.page_slug,
    p.full_name_ar,
    p.full_name_en,
    p.username,
    -- العنوان والسن والنوع تظهر فقط إذا وافق المطوّر صراحةً
    case when p.show_personal_data then p.age end as age,
    case when p.show_personal_data then p.gender end as gender,
    case when p.show_personal_data then p.address end as address,
    p.contact_email,
    p.whatsapp,
    p.telegram,
    p.contact_phone,
    p.website,
    p.programming_language,
    p.app_types,
    p.avatar_url,
    (select count(*) from public.apps a
        where a.developer_id = p.id and a.status = 'approved') as apps_count,
    (select count(*) from public.page_followers f
        where f.developer_id = p.id) as followers_count,
    p.created_at
from public.profiles p
where p.status = 'active'
  and p.role <> 'admin';

grant select on public.public_developers to anon, authenticated;

-- ===================== 6) RLS لجدول الإصدارات =====================
alter table public.app_versions enable row level security;

drop policy if exists app_versions_select on public.app_versions;
create policy app_versions_select on public.app_versions
    for select to authenticated
    using (developer_id = auth.uid() or public.is_admin(auth.uid()));

drop policy if exists app_versions_insert on public.app_versions;
create policy app_versions_insert on public.app_versions
    for insert to authenticated
    with check (
        developer_id = auth.uid()
        and exists (select 1 from public.apps a where a.id = app_id and a.developer_id = auth.uid())
    );

drop policy if exists app_versions_delete_admin on public.app_versions;
create policy app_versions_delete_admin on public.app_versions
    for delete to authenticated
    using (public.is_admin(auth.uid()));

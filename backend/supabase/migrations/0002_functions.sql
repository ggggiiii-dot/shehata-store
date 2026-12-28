-- ============================================================================
-- الدوال والمُشغّلات (functions & triggers)
-- كل دالة security definer تكتب search_path = public صراحةً (حماية من هجمات search_path).
-- ============================================================================

-- ===================== مساعدات =====================

-- هل المستخدم أدمن؟ تُستخدم داخل سياسات RLS، لذلك security definer لتجاوز RLS نفسها.
create or replace function public.is_admin(p_user uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.profiles
        where id = p_user and role = 'admin'
    );
$$;

-- هل اسم المستخدم متاح؟ تفحص الجدول كله، وليس العرض العام.
create or replace function public.username_available(p_username text)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select not exists (
        select 1 from public.profiles where lower(username) = lower(p_username)
    );
$$;

-- ===================== تحديث updated_at تلقائيًا =====================
create or replace function public.touch_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

drop trigger if exists profiles_touch on public.profiles;
create trigger profiles_touch
    before update on public.profiles
    for each row execute function public.touch_updated_at();

drop trigger if exists apps_touch on public.apps;
create trigger apps_touch
    before update on public.apps
    for each row execute function public.touch_updated_at();

-- ===================== حماية حقول الإدارة في الملف الشخصي =====================
-- المطوّر لا يستطيع ترقية نفسه إلى أدمن ولا رفع الحظر عن نفسه.
create or replace function public.protect_profile_fields()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_admin(auth.uid()) then
        if new.role is distinct from old.role or new.status is distinct from old.status then
            raise exception 'not allowed to change role or status'
                using errcode = '42501';
        end if;
    end if;
    return new;
end;
$$;

drop trigger if exists profiles_protect on public.profiles;
create trigger profiles_protect
    before update on public.profiles
    for each row execute function public.protect_profile_fields();

-- ===================== عدّاد التنزيلات =====================
create or replace function public.increment_download_count()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    update public.apps
    set download_count = download_count + 1
    where id = new.app_id;
    return new;
end;
$$;

drop trigger if exists downloads_count on public.app_downloads;
create trigger downloads_count
    after insert on public.app_downloads
    for each row execute function public.increment_download_count();

-- ===================== متوسط التقييم وعدّاده =====================
create or replace function public.recalc_app_rating(p_app uuid)
returns void
language sql
security definer
set search_path = public
as $$
    update public.apps
    set rating_avg = coalesce(
            (select round(avg(rating)::numeric, 2) from public.reviews where app_id = p_app),
            0
        ),
        rating_count = (select count(*) from public.reviews where app_id = p_app)
    where id = p_app;
$$;

create or replace function public.reviews_rating_trigger()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    perform public.recalc_app_rating(coalesce(new.app_id, old.app_id));
    return null;
end;
$$;

drop trigger if exists reviews_rating on public.reviews;
create trigger reviews_rating
    after insert or update or delete on public.reviews
    for each row execute function public.reviews_rating_trigger();

-- ===================== إشعار التحديث =====================
-- ينشئ إشعارًا واحدًا عند الموافقة على تطبيق جديد أو عند نشر نسخة أعلى.
-- يُقرأ بالاستقصاء الدوري من التطبيق، ثم يُعرض كإشعار نظام.
create or replace function public.notify_app_update()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_page text;
begin
    if new.status = 'approved'
        and (old.status is distinct from 'approved' or new.version_code > old.version_code)
    then
        select coalesce(nullif(page_name, ''), full_name_ar)
        into v_page
        from public.profiles
        where id = new.developer_id;

        insert into public.notifications (developer_id, app_id, title, body)
        values (
            new.developer_id,
            new.id,
            'تحديث متاح: ' || new.store_name_ar,
            'في تحديث متاح للتطبيق ' || new.store_name_ar || ' من صفحة ' || coalesce(v_page, 'المطوّر')
        );
    end if;
    return new;
end;
$$;

drop trigger if exists apps_notify on public.apps;
create trigger apps_notify
    after update on public.apps
    for each row execute function public.notify_app_update();

-- ===================== إنشاء دعوة =====================
-- الكود يُولَّد في قاعدة البيانات لضمان عدم التكرار.
create or replace function public.create_invitation(
    p_developer_id uuid,
    p_max_uses int default 1,
    p_expires_in_days int default 30
)
returns setof public.invitations
language plpgsql
security definer
set search_path = public
as $$
declare
    v_code text;
begin
    if auth.uid() is null or auth.uid() <> p_developer_id then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    v_code := upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 10));

    return query
    insert into public.invitations (developer_id, code, max_uses, expires_at)
    values (
        p_developer_id,
        v_code,
        greatest(1, least(p_max_uses, 1000)),
        now() + make_interval(days => greatest(1, p_expires_in_days))
    )
    returning *;
end;
$$;

-- ===================== أرقام المتجر للأدمن =====================
create or replace function public.admin_stats()
returns jsonb
language plpgsql
stable
security definer
set search_path = public
as $$
declare
    v_result jsonb;
begin
    if not public.is_admin(auth.uid()) then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    select jsonb_build_object(
        'developers_count', (select count(*) from public.profiles where role <> 'admin'),
        'apps_count', (select count(*) from public.apps),
        'pending_apps_count', (select count(*) from public.apps where status = 'pending'),
        'downloads_total', (select coalesce(sum(download_count), 0) from public.apps),
        'reviews_count', (select count(*) from public.reviews),
        'open_reports_count', (select count(*) from public.reports where status = 'open'),
        'installs_count', (select count(*) from public.store_installs)
    ) into v_result;

    return v_result;
end;
$$;

-- ===================== الصلاحيات =====================
grant execute on function public.username_available(text) to anon, authenticated;
grant execute on function public.create_invitation(uuid, int, int) to authenticated;
grant execute on function public.admin_stats() to authenticated;

-- ===================== حماية حالة التطبيق =====================
-- المطوّر لا يستطيع نشر تطبيقه بنفسه: تغيير الحالة إلى approved أو hidden للأدمن فقط.
-- (التطبيق يرسل status = 'pending' عند الرفع أو التحديث، وهذا مسموح.)
create or replace function public.protect_app_status()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_admin(auth.uid()) then
        if new.status is distinct from old.status and new.status <> 'pending' then
            raise exception 'only an admin can change app status'
                using errcode = '42501';
        end if;
    end if;
    return new;
end;
$$;

drop trigger if exists apps_protect_status on public.apps;
create trigger apps_protect_status
    before update on public.apps
    for each row execute function public.protect_app_status();

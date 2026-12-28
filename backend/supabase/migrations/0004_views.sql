-- ============================================================================
-- العروض العامة (views) التي يقرأ منها الزائر بلا تسجيل دخول.
-- هذه العروض مملوكة لـ postgres (security_invoker = false) فتتجاوز RLS،
-- لذلك لا تحتوي إلا أعمدة مسموحة، ولا تُرجع إلا الصفحات النشطة والتطبيقات المنشورة.
-- كلمة المرور ليست في الجدول أصلًا، فلا يمكن أن تتسرب من هنا.
-- ============================================================================

-- ===================== صفحات المطورين العامة =====================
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
    p.age,
    p.gender,
    p.address,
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

comment on view public.public_developers is
    'بيانات المطوّرين المسموح عرضها للزوار. لا تُضاف إليها أي أعمدة خاصة.';

-- ===================== التطبيقات المنشورة =====================
create or replace view public.public_apps
with (security_invoker = false)
as
select
    a.id,
    a.developer_id,
    a.package_name,
    a.store_name_ar,
    a.store_name_en,
    a.short_description,
    a.long_description,
    a.icon_url,
    a.category,
    a.age_min,
    a.age_max,
    a.permissions,
    a.privacy_policy_url,
    a.website_url,
    a.tags,
    a.version_code,
    a.version_name,
    a.apk_url,
    a.apk_sha256,
    a.apk_size_bytes,
    a.changelog,
    a.status,
    a.rejection_reason,
    a.download_count,
    a.rating_avg,
    a.rating_count,
    a.published_at,
    a.created_at,
    a.updated_at
from public.apps a
join public.profiles p on p.id = a.developer_id
where a.status = 'approved'
  and p.status = 'active';

-- ===================== إحصائيات كل صفحة =====================
create or replace view public.public_developer_stats
with (security_invoker = false)
as
select
    p.id as developer_id,
    (select count(*) from public.page_followers f where f.developer_id = p.id) as followers_count,
    (select count(*) from public.apps a where a.developer_id = p.id) as apps_count,
    (select coalesce(sum(a.download_count), 0) from public.apps a where a.developer_id = p.id) as downloads_total,
    (select count(*) from public.reviews r
        join public.apps a on a.id = r.app_id
        where a.developer_id = p.id) as reviews_count,
    (select coalesce(round(avg(r.rating)::numeric, 2), 0) from public.reviews r
        join public.apps a on a.id = r.app_id
        where a.developer_id = p.id) as rating_avg
from public.profiles p
where p.role <> 'admin';

-- ===================== الصلاحيات =====================
grant select on public.public_developers to anon, authenticated;
grant select on public.public_apps to anon, authenticated;
grant select on public.public_developer_stats to anon, authenticated;

-- الجداول الأصلية لا تُقرأ إلا عبر سياسات RLS وحدها.
revoke all on public.profiles from anon;

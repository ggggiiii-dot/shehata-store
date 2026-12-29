-- شغّل هذا الملف بعد 0009

-- لو كانت نسخة قديمة من 0008 هي المشغّلة: سبب الرفض لا يظهر للزوار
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

-- ملف الإصدار لازم يكون في مجلد صاحبه
drop policy if exists app_versions_own_path on public.app_versions;
create policy app_versions_own_path on public.app_versions as restrictive for insert to authenticated
    with check (apk_path like auth.uid()::text || '/%' and apk_path not like '%..%');

-- الزائر المجهول لا ينشئ صفحة مطوّر
drop policy if exists profiles_not_anonymous on public.profiles;
create policy profiles_not_anonymous on public.profiles as restrictive for insert to authenticated
    with check (coalesce((auth.jwt() ->> 'is_anonymous')::boolean, false) = false);

-- اسما حزمة المتجر محجوزان للمشرف
create or replace function public.reserve_store_packages() returns trigger
language plpgsql security definer set search_path = public as $$
begin
    if lower(new.package_name) in ('com.mohamedshehata.store', 'com.mohamedshehata.storeadmin')
       and auth.uid() is not null and not public.is_admin(auth.uid()) then
        raise exception 'reserved package name' using errcode = '23505';
    end if;
    return new;
end $$;
drop trigger if exists apps_reserved_package on public.apps;
create trigger apps_reserved_package before insert or update of package_name on public.apps
    for each row execute function public.reserve_store_packages();

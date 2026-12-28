-- شغّل هذا الملف بعد 0001..0005
create or replace function public.protect_app_row() returns trigger
language plpgsql security definer set search_path = public as $$
declare skip text[] := array['updated_at','status','rejection_reason'];
begin
    -- الخادم والأدمن وتحديثات العدّادات الداخلية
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
    else
        new.developer_id := old.developer_id; new.apk_url := old.apk_url;
        new.published_at := old.published_at; new.created_at := old.created_at;
        new.download_count := old.download_count;
        new.rating_avg := old.rating_avg; new.rating_count := old.rating_count;
        -- أي تعديل في المحتوى يعيد التطبيق للمراجعة
        if (to_jsonb(new) - skip) is distinct from (to_jsonb(old) - skip) then
            new.status := 'pending';
        end if;
    end if;
    return new;
end $$;
drop trigger if exists apps_protect_row on public.apps;
create trigger apps_protect_row before insert or update on public.apps
    for each row execute function public.protect_app_row();

-- يسمح بتعيين أول أدمن من SQL Editor
create or replace function public.protect_profile_fields() returns trigger
language plpgsql security definer set search_path = public as $$
begin
    if auth.uid() is not null and not public.is_admin(auth.uid())
       and (new.role is distinct from old.role or new.status is distinct from old.status) then
        raise exception 'not allowed to change role or status' using errcode = '42501';
    end if;
    return new;
end $$;

-- كل مستخدم يُحسب تنزيلًا واحدًا لكل تطبيق
create or replace function public.increment_download_count() returns trigger
language plpgsql security definer set search_path = public as $$
begin
    if not exists (select 1 from app_downloads where app_id = new.app_id and user_id = new.user_id and id <> new.id) then
        update apps set download_count = download_count + 1 where id = new.app_id;
    end if;
    return new;
end $$;

-- إعادة رفع نفس ملف APK (upsert) تحتاج قراءة وتعديل لصاحب المجلد
drop policy if exists "apk staging select own" on storage.objects;
create policy "apk staging select own" on storage.objects for select to authenticated
    using (bucket_id = 'apk-staging' and (storage.foldername(name))[1] = auth.uid()::text);
drop policy if exists "apk staging update own" on storage.objects;
create policy "apk staging update own" on storage.objects for update to authenticated
    using (bucket_id = 'apk-staging' and (storage.foldername(name))[1] = auth.uid()::text)
    with check (bucket_id = 'apk-staging' and (storage.foldername(name))[1] = auth.uid()::text);

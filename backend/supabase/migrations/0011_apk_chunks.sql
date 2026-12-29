-- شغّل هذا الملف بعد 0010

insert into storage.buckets (id, name, public, file_size_limit)
values ('apk-chunks', 'apk-chunks', false, 41943040)
on conflict (id) do update set public = false, file_size_limit = 41943040;

-- كل مطوّر فعّال يرفع في مجلده فقط
drop policy if exists apk_chunks_insert on storage.objects;
create policy apk_chunks_insert on storage.objects for insert to authenticated
    with check (bucket_id = 'apk-chunks' and (storage.foldername(name))[1] = auth.uid()::text
        and public.is_active_developer(auth.uid()));

drop policy if exists apk_chunks_update on storage.objects;
create policy apk_chunks_update on storage.objects for update to authenticated
    using (bucket_id = 'apk-chunks' and (storage.foldername(name))[1] = auth.uid()::text
        and public.is_active_developer(auth.uid()));

drop policy if exists apk_chunks_select on storage.objects;
create policy apk_chunks_select on storage.objects for select to authenticated
    using (bucket_id = 'apk-chunks'
        and ((storage.foldername(name))[1] = auth.uid()::text or public.is_admin(auth.uid())));

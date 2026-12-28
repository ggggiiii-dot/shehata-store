-- شغّل هذا الملف بعد 0008

update storage.buckets set file_size_limit = 2146435072 where id = 'apk-staging';

-- 1) استخدام كود الدعوة: مرة لكل مستخدم
create table if not exists public.invitation_redemptions (
    invitation_id uuid not null references public.invitations (id) on delete cascade,
    user_id uuid not null references auth.users (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (invitation_id, user_id)
);
alter table public.invitation_redemptions enable row level security;

create or replace function public.redeem_invitation(p_code text) returns text
language plpgsql security definer set search_path = public as $$
declare v public.invitations;
begin
    if auth.uid() is null then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    select * into v from invitations where code = upper(p_code) for update;
    if v.id is null or not is_active_developer(v.developer_id) or is_blocked(v.developer_id) then
        return 'invalid';
    end if;
    if v.developer_id = auth.uid() then return 'own'; end if;
    if exists (select 1 from invitation_redemptions where invitation_id = v.id and user_id = auth.uid()) then
        return 'already';
    end if;
    if v.uses >= v.max_uses or v.expires_at < now() then return 'invalid'; end if;
    insert into invitation_redemptions (invitation_id, user_id) values (v.id, auth.uid());
    update invitations set uses = uses + 1 where id = v.id;
    insert into page_followers (developer_id, user_id) values (v.developer_id, auth.uid())
    on conflict do nothing;
    return 'ok';
end $$;
revoke execute on function public.redeem_invitation(text) from public, anon;
grant execute on function public.redeem_invitation(text) to authenticated;

-- 2) الحظر يلغي المتابعة
create or replace function public.unfollow_blocked() returns trigger
language plpgsql security definer set search_path = public as $$
begin
    delete from page_followers where developer_id = new.developer_id and user_id = new.blocked_user_id;
    return new;
end $$;
drop trigger if exists blocks_unfollow on public.page_blocks;
create trigger blocks_unfollow after insert on public.page_blocks
    for each row execute function public.unfollow_blocked();

-- 3) تطبيقات محذوفة تُنظَّف إصداراتها من GitHub
create table if not exists public.removed_apps (
    package_name text primary key,
    removed_at timestamptz not null default now()
);
alter table public.removed_apps enable row level security;

create or replace function public.remember_removed_app() returns trigger
language plpgsql security definer set search_path = public as $$
begin
    insert into removed_apps (package_name) values (old.package_name) on conflict do nothing;
    return old;
end $$;
drop trigger if exists apps_removed on public.apps;
create trigger apps_removed after delete on public.apps
    for each row execute function public.remember_removed_app();

-- 4) اسم الحزمة لمطوّر واحد، وإلا حذف نشرُ أحدهما إصدارات الآخر
create or replace function public.protect_package_owner() returns trigger
language plpgsql security definer set search_path = public as $$
begin
    if exists (select 1 from apps where lower(package_name) = lower(new.package_name)
               and developer_id <> new.developer_id) then
        raise exception 'package name belongs to another developer' using errcode = '23505';
    end if;
    return new;
end $$;
drop trigger if exists apps_package_owner on public.apps;
create trigger apps_package_owner before insert or update of package_name on public.apps
    for each row execute function public.protect_package_owner();

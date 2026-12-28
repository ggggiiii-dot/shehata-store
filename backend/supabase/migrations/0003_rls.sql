-- ============================================================================
-- سياسات أمان الصفوف (RLS)
-- القاعدة: كل جدول محمي، ولا يرى أحد صفًا لا يملكه، إلا ما هو منشور للعامة.
-- الأدمن فقط يوافق ويرفض ويحظر — عبر is_admin() وليس عبر مفتاح في التطبيق.
-- ============================================================================

alter table public.profiles enable row level security;
alter table public.apps enable row level security;
alter table public.app_screenshots enable row level security;
alter table public.reviews enable row level security;
alter table public.app_downloads enable row level security;
alter table public.page_followers enable row level security;
alter table public.page_blocks enable row level security;
alter table public.reports enable row level security;
alter table public.invitations enable row level security;
alter table public.notifications enable row level security;
alter table public.store_installs enable row level security;
alter table public.admin_audit_log enable row level security;

-- ===================== profiles =====================
drop policy if exists profiles_select_own on public.profiles;
create policy profiles_select_own on public.profiles
    for select to authenticated
    using (id = auth.uid() or public.is_admin(auth.uid()));

drop policy if exists profiles_insert_self on public.profiles;
create policy profiles_insert_self on public.profiles
    for insert to authenticated
    with check (id = auth.uid() and role = 'developer' and status = 'active');

drop policy if exists profiles_update_own on public.profiles;
create policy profiles_update_own on public.profiles
    for update to authenticated
    using (id = auth.uid())
    with check (id = auth.uid());

drop policy if exists profiles_admin_all on public.profiles;
create policy profiles_admin_all on public.profiles
    for all to authenticated
    using (public.is_admin(auth.uid()))
    with check (public.is_admin(auth.uid()));

-- ===================== apps =====================
drop policy if exists apps_select_public on public.apps;
create policy apps_select_public on public.apps
    for select to anon, authenticated
    using (
        status = 'approved'
        or developer_id = auth.uid()
        or public.is_admin(auth.uid())
    );

drop policy if exists apps_insert_own on public.apps;
create policy apps_insert_own on public.apps
    for insert to authenticated
    with check (developer_id = auth.uid() and status = 'pending');

drop policy if exists apps_update_own on public.apps;
create policy apps_update_own on public.apps
    for update to authenticated
    using (developer_id = auth.uid())
    with check (developer_id = auth.uid());

drop policy if exists apps_delete_own on public.apps;
create policy apps_delete_own on public.apps
    for delete to authenticated
    using (developer_id = auth.uid() or public.is_admin(auth.uid()));

-- ===================== app_screenshots =====================
drop policy if exists screenshots_select on public.app_screenshots;
create policy screenshots_select on public.app_screenshots
    for select to anon, authenticated
    using (true);

drop policy if exists screenshots_write_owner on public.app_screenshots;
create policy screenshots_write_owner on public.app_screenshots
    for all to authenticated
    using (
        exists (select 1 from public.apps a where a.id = app_id and a.developer_id = auth.uid())
        or public.is_admin(auth.uid())
    )
    with check (
        exists (select 1 from public.apps a where a.id = app_id and a.developer_id = auth.uid())
        or public.is_admin(auth.uid())
    );

-- ===================== reviews =====================
drop policy if exists reviews_select on public.reviews;
create policy reviews_select on public.reviews
    for select to anon, authenticated
    using (true);

-- شرط الكتابة: صاحب الجلسة، وتطبيق منشور، وصفحته لم تحظر هذا المستخدم.
drop policy if exists reviews_insert on public.reviews;
create policy reviews_insert on public.reviews
    for insert to authenticated
    with check (
        user_id = auth.uid()
        and exists (
            select 1 from public.apps a
            where a.id = app_id and a.status = 'approved'
        )
        and not exists (
            select 1
            from public.apps a
            join public.page_blocks b on b.developer_id = a.developer_id
            where a.id = app_id and b.blocked_user_id = auth.uid()
        )
    );

drop policy if exists reviews_delete on public.reviews;
create policy reviews_delete on public.reviews
    for delete to authenticated
    using (user_id = auth.uid() or public.is_admin(auth.uid()));

-- ===================== app_downloads =====================
drop policy if exists downloads_insert on public.app_downloads;
create policy downloads_insert on public.app_downloads
    for insert to authenticated
    with check (
        user_id = auth.uid()
        and exists (select 1 from public.apps a where a.id = app_id and a.status = 'approved')
    );

drop policy if exists downloads_select on public.app_downloads;
create policy downloads_select on public.app_downloads
    for select to authenticated
    using (
        public.is_admin(auth.uid())
        or exists (select 1 from public.apps a where a.id = app_id and a.developer_id = auth.uid())
    );

-- ===================== page_followers =====================
drop policy if exists followers_select on public.page_followers;
create policy followers_select on public.page_followers
    for select to authenticated
    using (user_id = auth.uid() or public.is_admin(auth.uid()));

drop policy if exists followers_insert on public.page_followers;
create policy followers_insert on public.page_followers
    for insert to authenticated
    with check (
        user_id = auth.uid()
        and not exists (
            select 1 from public.page_blocks b
            where b.developer_id = page_followers.developer_id
              and b.blocked_user_id = auth.uid()
        )
    );

drop policy if exists followers_delete on public.page_followers;
create policy followers_delete on public.page_followers
    for delete to authenticated
    using (user_id = auth.uid() or public.is_admin(auth.uid()));

-- ===================== page_blocks =====================
drop policy if exists blocks_select on public.page_blocks;
create policy blocks_select on public.page_blocks
    for select to authenticated
    using (developer_id = auth.uid() or public.is_admin(auth.uid()));

drop policy if exists blocks_insert on public.page_blocks;
create policy blocks_insert on public.page_blocks
    for insert to authenticated
    with check (developer_id = auth.uid());

drop policy if exists blocks_delete on public.page_blocks;
create policy blocks_delete on public.page_blocks
    for delete to authenticated
    using (developer_id = auth.uid() or public.is_admin(auth.uid()));

-- ===================== reports =====================
drop policy if exists reports_insert on public.reports;
create policy reports_insert on public.reports
    for insert to authenticated
    with check (
        reporter_id = auth.uid()
        and exists (select 1 from public.profiles p where p.id = developer_id and p.status = 'active')
    );

drop policy if exists reports_admin on public.reports;
create policy reports_admin on public.reports
    for all to authenticated
    using (public.is_admin(auth.uid()))
    with check (public.is_admin(auth.uid()));

-- ===================== invitations =====================
drop policy if exists invitations_owner on public.invitations;
create policy invitations_owner on public.invitations
    for all to authenticated
    using (developer_id = auth.uid() or public.is_admin(auth.uid()))
    with check (developer_id = auth.uid() or public.is_admin(auth.uid()));

-- ===================== notifications =====================
-- المستخدم يرى إشعارات الصفحات التي يتابعها فقط.
drop policy if exists notifications_select on public.notifications;
create policy notifications_select on public.notifications
    for select to authenticated
    using (
        public.is_admin(auth.uid())
        or exists (
            select 1 from public.page_followers f
            where f.developer_id = notifications.developer_id
              and f.user_id = auth.uid()
        )
    );

drop policy if exists notifications_admin_insert on public.notifications;
create policy notifications_admin_insert on public.notifications
    for insert to authenticated
    with check (public.is_admin(auth.uid()));

-- ===================== store_installs =====================
drop policy if exists installs_own on public.store_installs;
create policy installs_own on public.store_installs
    for all to authenticated
    using (user_id = auth.uid())
    with check (user_id = auth.uid());

drop policy if exists installs_admin_read on public.store_installs;
create policy installs_admin_read on public.store_installs
    for select to authenticated
    using (public.is_admin(auth.uid()));

-- ===================== admin_audit_log =====================
drop policy if exists audit_admin on public.admin_audit_log;
create policy audit_admin on public.admin_audit_log
    for all to authenticated
    using (public.is_admin(auth.uid()))
    with check (public.is_admin(auth.uid()));

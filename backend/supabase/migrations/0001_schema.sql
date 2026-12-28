-- ============================================================================
-- مخطط قاعدة البيانات لمتجر التطبيقات
-- يُشغَّل في Supabase SQL Editor بالترتيب: 0001 ثم 0002 ثم 0003 ثم 0004.
-- كل الأسماء بالإنجليزية (أسماء الجداول والأعمدة)، والنصوص المعروضة بالعربية.
-- ============================================================================

create extension if not exists pgcrypto;

-- ===================== الملف الشخصي للمطوّر =====================
create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    full_name_ar text not null check (char_length(full_name_ar) between 2 and 100),
    full_name_en text not null check (char_length(full_name_en) between 2 and 100),
    username text not null unique check (username ~ '^[a-z0-9_]{3,24}$'),
    phone text not null,
    address text not null,
    gender text not null check (gender in ('male', 'female')),
    age int not null check (age between 1 and 120),
    programming_language text not null,
    app_types text[] not null default '{}',
    contact_email text not null,
    whatsapp text not null default '',
    telegram text not null default '',
    contact_phone text not null default '',
    website text not null default '',
    extra_notes text not null default '',
    page_name text not null,
    page_slug text not null unique,
    avatar_url text not null default '',
    role text not null default 'developer' check (role in ('developer', 'admin')),
    status text not null default 'active' check (status in ('active', 'banned', 'suspended')),
    ai_declaration text not null check (ai_declaration in ('full_programmer', 'ai_assisted')),
    terms_accepted_at timestamptz not null default now(),
    privacy_accepted_at timestamptz not null default now(),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

comment on table public.profiles is 'بيانات المطوّرين. كلمة المرور لا تُحفظ هنا أبدًا؛ مكانها auth.users.';

-- ===================== التطبيقات =====================
create table if not exists public.apps (
    id uuid primary key default gen_random_uuid(),
    developer_id uuid not null references public.profiles (id) on delete cascade,
    package_name text not null,
    store_name_ar text not null,
    store_name_en text not null,
    short_description text not null check (char_length(short_description) <= 200),
    long_description text not null,
    icon_url text not null default '',
    category text not null,
    age_min int not null default 0 check (age_min between 0 and 120),
    age_max int not null default 120 check (age_max between 0 and 120),
    permissions text[] not null default '{}',
    privacy_policy_url text not null default '',
    website_url text not null default '',
    tags text[] not null default '{}',
    version_code bigint not null check (version_code > 0),
    version_name text not null,
    -- مسار الملف في مخزن Supabase المؤقت (apk-staging) قبل نقله إلى GitHub Release
    apk_path text not null default '',
    -- الرابط المباشر على GitHub Release بعد النشر
    apk_url text not null default '',
    apk_sha256 text not null default '',
    apk_size_bytes bigint not null default 0,
    changelog text not null default '',
    status text not null default 'pending' check (status in ('pending', 'approved', 'rejected', 'hidden')),
    rejection_reason text not null default '',
    download_count bigint not null default 0,
    rating_avg numeric(3, 2) not null default 0,
    rating_count int not null default 0,
    published_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    -- منع تطبيقين بنفس اسم الحزمة من نفس المطوّر (شرط التحديث)
    unique (developer_id, package_name),
    check (age_max >= age_min)
);

create index if not exists apps_developer_idx on public.apps (developer_id);
create index if not exists apps_status_idx on public.apps (status);

-- ===================== لقطات الشاشة =====================
create table if not exists public.app_screenshots (
    id uuid primary key default gen_random_uuid(),
    app_id uuid not null references public.apps (id) on delete cascade,
    url text not null,
    position int not null default 0,
    created_at timestamptz not null default now()
);

create index if not exists screenshots_app_idx on public.app_screenshots (app_id, position);

-- ===================== التقييمات =====================
create table if not exists public.reviews (
    id uuid primary key default gen_random_uuid(),
    app_id uuid not null references public.apps (id) on delete cascade,
    user_id uuid not null references auth.users (id) on delete cascade,
    rating int not null check (rating between 1 and 10),
    notes text not null default '' check (char_length(notes) <= 2000),
    created_at timestamptz not null default now(),
    -- تقييم واحد لكل مستخدم لكل تطبيق
    unique (app_id, user_id)
);

create index if not exists reviews_app_idx on public.reviews (app_id);

-- ===================== التنزيلات =====================
create table if not exists public.app_downloads (
    id bigint generated always as identity primary key,
    app_id uuid not null references public.apps (id) on delete cascade,
    user_id uuid not null references auth.users (id) on delete cascade,
    created_at timestamptz not null default now()
);

create index if not exists downloads_app_idx on public.app_downloads (app_id);

-- ===================== متابعة الصفحات =====================
create table if not exists public.page_followers (
    developer_id uuid not null references public.profiles (id) on delete cascade,
    user_id uuid not null references auth.users (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (developer_id, user_id)
);

-- ===================== حظر المستخدمين من صفحة =====================
create table if not exists public.page_blocks (
    id uuid primary key default gen_random_uuid(),
    developer_id uuid not null references public.profiles (id) on delete cascade,
    blocked_user_id uuid not null,
    label text not null default '',
    created_at timestamptz not null default now(),
    unique (developer_id, blocked_user_id),
    check (developer_id <> blocked_user_id)
);

-- ===================== الإبلاغات =====================
create table if not exists public.reports (
    id uuid primary key default gen_random_uuid(),
    developer_id uuid not null references public.profiles (id) on delete cascade,
    reporter_id uuid not null references auth.users (id) on delete cascade,
    reason text not null,
    details text not null default '',
    status text not null default 'open' check (status in ('open', 'reviewed', 'dismissed')),
    created_at timestamptz not null default now(),
    unique (developer_id, reporter_id, reason)
);

create index if not exists reports_status_idx on public.reports (status);

-- ===================== الدعوات =====================
create table if not exists public.invitations (
    id uuid primary key default gen_random_uuid(),
    developer_id uuid not null references public.profiles (id) on delete cascade,
    code text not null unique,
    max_uses int not null default 1 check (max_uses between 1 and 1000),
    uses int not null default 0,
    expires_at timestamptz,
    created_at timestamptz not null default now()
);

-- ===================== الإشعارات =====================
create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    developer_id uuid not null references public.profiles (id) on delete cascade,
    app_id uuid references public.apps (id) on delete set null,
    title text not null,
    body text not null,
    created_at timestamptz not null default now()
);

create index if not exists notifications_developer_idx on public.notifications (developer_id, created_at desc);

-- ===================== أجهزة ثبّتت المتجر =====================
create table if not exists public.store_installs (
    user_id uuid primary key references auth.users (id) on delete cascade,
    app_version text not null default '',
    device_model text not null default '',
    sdk_int int not null default 0,
    updated_at timestamptz not null default now()
);

-- ===================== سجل أعمال الإدارة =====================
create table if not exists public.admin_audit_log (
    id bigint generated always as identity primary key,
    admin_id uuid references auth.users (id) on delete set null,
    action text not null,
    target_id text not null default '',
    details jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

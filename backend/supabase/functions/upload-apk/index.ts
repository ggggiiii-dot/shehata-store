// دالة Edge Function: تستقبل ملف APK من تطبيق المتجر (مطوّر مسجّل الدخول)،
// ترفعه كـasset على GitHub Releases بمفتاح GITHUB_TOKEN المحفوظ في أسرار الدالة،
// وترجّع الرابط المباشر والحجم والبصمة. لا يُخزَّن أي APK في Supabase.
//
// متغيرات البيئة: GITHUB_OWNER, GITHUB_REPO, GITHUB_TOKEN (صلاحية Contents: write)
// ومتغيرات Supabase التلقائية: SUPABASE_URL, SUPABASE_ANON_KEY
//
// الطلب: POST /functions/v1/upload-apk?package=<pkg>&version_code=<n>&version_name=<v>
//        Authorization: Bearer <access_token الخاص بالمطوّر>
//        Content-Type: application/vnd.android.package-archive
//        الجسم: بايتات الـAPK كما هي.

import { createClient } from "npm:@supabase/supabase-js@2";

// أقصى حجم مقبول. الدالة على الخطة المجانية تُقطع بعد 150 ثانية،
// وهذا السقف مقيس فعليًا (انظر README) ويُرفض ما فوقه برسالة عربية واضحة.
const MAX_APK_BYTES = 45 * 1024 * 1024;

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-package-name, x-version-code, x-version-name",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function respond(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function hex(buffer: ArrayBuffer): string {
  return Array.from(new Uint8Array(buffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function github(path: string, token: string, init: RequestInit = {}) {
  return await fetch(`https://api.github.com${path}`, {
    ...init,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: "application/vnd.github+json",
      "X-GitHub-Api-Version": "2022-11-28",
      ...(init.headers as Record<string, string> | undefined),
    },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return respond({ status: "error", code: "method_not_allowed" }, 405);

  const authHeader = req.headers.get("Authorization") ?? "";
  if (!authHeader.startsWith("Bearer ")) {
    return respond({ status: "error", code: "missing_session", message: "الجلسة غير صالحة. سجّل الدخول من جديد." }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;
  const asUser = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: userData, error: userError } = await asUser.auth.getUser();
  if (userError || !userData.user) {
    return respond({ status: "error", code: "invalid_session", message: "الجلسة انتهت. سجّل الدخول من جديد." }, 401);
  }

  const url = new URL(req.url);
  const pkg = (url.searchParams.get("package") ?? "").trim();
  const versionCode = (url.searchParams.get("version_code") ?? "").trim();
  const versionName = (url.searchParams.get("version_name") ?? "").trim();
  if (!pkg || !/^\d+$/.test(versionCode)) {
    return respond({ status: "error", code: "bad_request", message: "اسم الحزمة ورقم الإصدار مطلوبان." }, 400);
  }

  const declared = Number(req.headers.get("content-length") ?? "0");
  if (declared > MAX_APK_BYTES) {
    return respond({
      status: "error",
      code: "too_large",
      max_mb: Math.floor(MAX_APK_BYTES / (1024 * 1024)),
      message: `الملف أكبر من الحد المسموح، الحد ${Math.floor(MAX_APK_BYTES / (1024 * 1024))} ميجا.`,
    }, 413);
  }

  const owner = Deno.env.get("GITHUB_OWNER");
  const repo = Deno.env.get("GITHUB_REPO");
  const token = Deno.env.get("GITHUB_TOKEN");
  if (!owner || !repo || !token) {
    return respond({ status: "error", code: "server_not_configured", message: "إعداد الخادم ناقص. أبلغ مسؤول المتجر." }, 500);
  }

  let bytes: Uint8Array;
  try {
    bytes = new Uint8Array(await req.arrayBuffer());
  } catch {
    return respond({ status: "error", code: "bad_body", message: "تعذّر قراءة الملف المرفوع." }, 400);
  }
  if (bytes.byteLength === 0) {
    return respond({ status: "error", code: "empty_body", message: "الملف فارغ." }, 400);
  }
  if (bytes.byteLength > MAX_APK_BYTES) {
    return respond({
      status: "error",
      code: "too_large",
      max_mb: Math.floor(MAX_APK_BYTES / (1024 * 1024)),
      message: `الملف أكبر من الحد المسموح، الحد ${Math.floor(MAX_APK_BYTES / (1024 * 1024))} ميجا.`,
    }, 413);
  }

  const digest = hex(await crypto.subtle.digest("SHA-256", bytes));

  const tag = `staging-${pkg}-v${versionCode}`;
  const assetName = `${pkg}_${versionCode}.apk`;

  // 1) release مؤقت للتجميع (prerelease حتى لا يظهر كإصدار نهائي)
  let releaseId: number | null = null;
  let uploadUrl: string | null = null;
  const existing = await github(`/repos/${owner}/${repo}/releases/tags/${tag}`, token);
  if (existing.ok) {
    const release = await existing.json();
    releaseId = release.id;
    uploadUrl = String(release.upload_url).replace("{?name,label}", "");
  } else {
    const created = await github(`/repos/${owner}/${repo}/releases`, token, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        tag_name: tag,
        name: `${pkg} ${versionName || versionCode}`,
        body: "ملف مؤقت يرفعه تطبيق المتجر قبل المراجعة.",
        prerelease: true,
      }),
    });
    if (!created.ok) {
      const detail = await created.text();
      return respond({
        status: "error",
        code: created.status === 401 || created.status === 403 ? "github_auth" : "github_release_failed",
        message: "تعذّر تجهيز مكان الرفع على GitHub. أبلغ مسؤول المتجر.",
        detail: detail.slice(0, 200),
      }, 502);
    }
    const release = await created.json();
    releaseId = release.id;
    uploadUrl = String(release.upload_url).replace("{?name,label}", "");
  }

  // 2) لو الـasset موجود من محاولة سابقة، يُحذف ثم يُرفع من جديد
  const assets = await github(`/repos/${owner}/${repo}/releases/${releaseId}/assets`, token);
  if (assets.ok) {
    const list = await assets.json();
    for (const asset of list) {
      if (asset.name === assetName) {
        await github(`/repos/${owner}/${repo}/releases/assets/${asset.id}`, token, { method: "DELETE" });
      }
    }
  }

  // 3) الرفع الفعلي (بايتات خام، بلا base64)
  const upload = await fetch(`${uploadUrl}?name=${encodeURIComponent(assetName)}`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: "application/vnd.github+json",
      "Content-Type": "application/octet-stream",
    },
    body: bytes,
  });
  if (!upload.ok) {
    const detail = await upload.text();
    return respond({
      status: "error",
      code: upload.status === 401 || upload.status === 403 ? "github_auth" : "github_upload_failed",
      message: "تعذّر رفع الملف إلى GitHub. أعد المحاولة، ولو تكرر أبلغ مسؤول المتجر.",
      detail: detail.slice(0, 200),
    }, 502);
  }
  const asset = await upload.json();

  return respond({
    status: "ok",
    url: asset.browser_download_url,
    size: bytes.byteLength,
    sha256: digest,
    release_tag: tag,
    asset_id: asset.id,
  });
});

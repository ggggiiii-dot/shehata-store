// دالة Edge Function: تُستدعى بعد أن يرفع التطبيق كل قطع الـAPK إلى bucket apk-chunks.
// تتحقق من الجلسة، تتأكد أن القطع كلها موجودة وعددها مطابق، ثم ترسل repository_dispatch
// لخط النشر الذي يجمع القطع، يتحقق من sha256، وينشئ الـrelease.
// لا يمر ملف الـAPK من هنا: لا مهلة 150 ثانية ولا حد حجم على الرفع.

import { createClient } from "npm:@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function respond(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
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
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

  const asUser = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: userData, error: userError } = await asUser.auth.getUser();
  if (userError || !userData.user) {
    return respond({ status: "error", code: "invalid_session", message: "الجلسة انتهت. سجّل الدخول من جديد." }, 401);
  }
  const userId = userData.user.id;

  let payload: Record<string, unknown>;
  try {
    payload = await req.json();
  } catch {
    return respond({ status: "error", code: "bad_body", message: "بيانات الطلب غير صالحة." }, 400);
  }

  const uploadId = String(payload.upload_id ?? "").trim();
  const packageName = String(payload.package_name ?? "").trim();
  const versionCode = String(payload.version_code ?? "").trim();
  const versionName = String(payload.version_name ?? "").trim();
  const sha256 = String(payload.sha256 ?? "").trim().toLowerCase();
  const chunkCount = Number(payload.chunk_count ?? 0);
  const sizeBytes = Number(payload.size_bytes ?? 0);

  if (!uploadId || !packageName || !/^\d+$/.test(versionCode)) {
    return respond({ status: "error", code: "bad_request", message: "بيانات الرفع ناقصة: معرّف الرفع واسم الحزمة ورقم الإصدار مطلوبة." }, 400);
  }
  if (!/^[a-f0-9]{64}$/.test(sha256)) {
    return respond({ status: "error", code: "bad_sha", message: "بصمة الملف (sha256) غير صالحة." }, 400);
  }
  if (!Number.isInteger(chunkCount) || chunkCount < 1 || chunkCount > 200) {
    return respond({ status: "error", code: "bad_chunk_count", message: "عدد القطع غير صالح." }, 400);
  }

  const admin = createClient(supabaseUrl, serviceKey);
  const prefix = `${userId}/${uploadId}`;
  const { data: files, error: listError } = await admin.storage.from("apk-chunks").list(prefix, { limit: 500 });
  if (listError) {
    return respond({ status: "error", code: "list_failed", message: "تعذّر التحقق من القطع المرفوعة. أعد المحاولة." }, 502);
  }
  const names = new Set((files ?? []).map((f) => f.name));
  const missing: string[] = [];
  for (let i = 1; i <= chunkCount; i++) {
    const name = `part-${String(i).padStart(4, "0")}`;
    if (!names.has(name)) missing.push(name);
  }
  if (missing.length > 0) {
    return respond({
      status: "error",
      code: "missing_chunks",
      message: `ناقص ${missing.length} قطعة من أصل ${chunkCount}. أعد رفع الملف.`,
      missing,
    }, 409);
  }

  const owner = Deno.env.get("GITHUB_OWNER");
  const repo = Deno.env.get("GITHUB_REPO");
  const token = Deno.env.get("GITHUB_TOKEN");
  if (!owner || !repo || !token) {
    return respond({ status: "error", code: "server_not_configured", message: "إعداد الخادم ناقص. أبلغ مسؤول المتجر." }, 500);
  }

  const dispatch = await fetch(`https://api.github.com/repos/${owner}/${repo}/dispatches`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: "application/vnd.github+json",
      "X-GitHub-Api-Version": "2022-11-28",
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      event_type: "publish-chunked",
      client_payload: {
        upload_id: uploadId,
        developer_id: userId,
        package_name: packageName,
        version_code: versionCode,
        version_name: versionName,
        sha256,
        chunk_count: chunkCount,
        size_bytes: sizeBytes,
      },
    }),
  });
  if (!dispatch.ok) {
    const detail = await dispatch.text();
    return respond({
      status: "error",
      code: dispatch.status === 401 || dispatch.status === 403 ? "github_auth" : "dispatch_failed",
      message: "تعذّر بدء خط النشر على GitHub. أعد المحاولة، ولو تكرر أبلغ مسؤول المتجر.",
      detail: detail.slice(0, 200),
    }, 502);
  }

  return respond({
    status: "ok",
    upload_id: uploadId,
    chunk_count: chunkCount,
    url: `https://github.com/${owner}/${repo}/releases/download/${packageName}-v${versionCode}/${packageName}_${versionCode}.apk`,
  });
});

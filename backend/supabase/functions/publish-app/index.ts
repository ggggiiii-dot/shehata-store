// دالة Edge Function: تُستدعى من تطبيق الإدارة بعد الموافقة على تطبيق.
// تتحقق أن المستخدم أدمن، ثم ترسل repository_dispatch إلى GitHub
// لتبدأ خط النشر (رفع الـAPK إلى Release، بناء فهرس F-Droid، توقيعه، نشر Pages).
//
// متغيرات البيئة المطلوبة (تُضبط بـ supabase secrets set):
//   GITHUB_OWNER, GITHUB_REPO, GITHUB_TOKEN (صلاحية actions:write على المستودع)
// ومتغيرات Supabase تُضاف تلقائيًا: SUPABASE_URL, SUPABASE_ANON_KEY, SUPABASE_SERVICE_ROLE_KEY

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
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return respond({ status: "error", message: "method not allowed" }, 405);
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  if (!authHeader) {
    return respond({ status: "error", message: "missing authorization" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

  // عميل بهوية المستخدم: للتأكد من صاحب الطلب فقط.
  const asUser = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: userData, error: userError } = await asUser.auth.getUser();
  if (userError || !userData.user) {
    return respond({ status: "error", message: "invalid session" }, 401);
  }

  // عميل بمفتاح الخدمة: يقرأ الدور ويتجاوز RLS، ولا يُرسل إلى التطبيق أبدًا.
  const admin = createClient(supabaseUrl, serviceKey);

  const { data: profile } = await admin
    .from("profiles")
    .select("role")
    .eq("id", userData.user.id)
    .single();
  if (profile?.role !== "admin") {
    return respond({ status: "error", message: "not an admin" }, 403);
  }

  let appId = "";
  try {
    const payload = await req.json();
    if (payload?.rebuild === true) {
      const owner = Deno.env.get("GITHUB_OWNER");
      const repo = Deno.env.get("GITHUB_REPO");
      const token = Deno.env.get("GITHUB_TOKEN");
      const res = await fetch(`https://api.github.com/repos/${owner}/${repo}/dispatches`, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${token}`,
          Accept: "application/vnd.github+json",
          "Content-Type": "application/json",
        },
        body: JSON.stringify({ event_type: "rebuild-index" }),
      });
      return res.ok
        ? respond({ status: "ok", message: "rebuild started" })
        : respond({ status: "error", message: `github dispatch failed: ${res.status}` }, 502);
    }
    appId = String(payload?.app_id ?? "");
  } catch {
    return respond({ status: "error", message: "invalid body" }, 400);
  }
  if (!appId) {
    return respond({ status: "error", message: "app_id is required" }, 400);
  }

  const { data: app, error: appError } = await admin
    .from("apps")
    .select("id,status,package_name,version_code,apk_path")
    .eq("id", appId)
    .single();
  if (appError || !app) {
    return respond({ status: "error", message: "app not found" }, 404);
  }
  if (app.status !== "approved") {
    return respond({ status: "error", message: "app is not approved" }, 400);
  }
  if (!app.apk_path) {
    return respond({ status: "error", message: "app has no staged apk" }, 400);
  }

  const owner = Deno.env.get("GITHUB_OWNER");
  const repo = Deno.env.get("GITHUB_REPO");
  const token = Deno.env.get("GITHUB_TOKEN");
  if (!owner || !repo || !token) {
    return respond({ status: "error", message: "github secrets are missing" }, 500);
  }

  const githubResponse = await fetch(
    `https://api.github.com/repos/${owner}/${repo}/dispatches`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${token}`,
        Accept: "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        event_type: "publish-app",
        client_payload: { app_id: appId },
      }),
    },
  );

  await admin.from("admin_audit_log").insert({
    admin_id: userData.user.id,
    action: "request_publish",
    target_id: appId,
    details: { github_status: githubResponse.status },
  });

  if (!githubResponse.ok) {
    const text = await githubResponse.text();
    return respond(
      { status: "error", message: `github dispatch failed: ${githubResponse.status} ${text}` },
      502,
    );
  }

  return respond({ status: "ok", message: "بدأ خط النشر على GitHub Actions" });
});

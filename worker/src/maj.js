// Mises a jour : le Worker lit la derniere Release (depot prive) et la transmet.
const API = "https://api.github.com/repos/kidasniger/NigerStudy/releases";
const json = (o, status = 200) => new Response(JSON.stringify(o), {
  status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" } });
const entetes = (env, accept) => ({ Authorization: "Bearer " + env.RELEASES_TOKEN, Accept: accept,
  "User-Agent": "niger-study-worker", "X-GitHub-Api-Version": "2022-11-28" });

async function derniere(env, deps) {
  if (!env.RELEASES_TOKEN) return { status: 503 };
  const r = await deps.fetchFn(API + "/latest", { headers: entetes(env, "application/vnd.github+json") });
  if (!r.ok) return { status: r.status === 404 ? 404 : 502 };
  const release = await r.json();
  const apk = (release.assets || []).find((a) => a.name.toLowerCase().endsWith(".apk"));
  return apk ? { release, apk } : { status: 404 };
}

export async function handleMaj(request, env, deps) {
  const { release, apk, status } = await derniere(env, deps);
  if (status) return json({ error: "indisponible" }, status);
  return json({ tag_name: release.tag_name, name: release.name, body: release.body,
    published_at: release.published_at, html_url: "",
    assets: [{ name: apk.name, size: apk.size, content_type: apk.content_type,
      browser_download_url: new URL(request.url).origin + "/maj/apk" }] });
}

export async function handleMajApk(env, deps) {
  const { apk, status } = await derniere(env, deps);
  if (status) return json({ error: "indisponible" }, status);
  // Redirection suivie a la main : la cle n'est jamais envoyee a l'adresse de stockage.
  let r = await deps.fetchFn(API + "/assets/" + apk.id, {
    headers: entetes(env, "application/octet-stream"), redirect: "manual" });
  const suite = r.headers.get("location");
  if (r.status >= 300 && r.status < 400 && suite) r = await deps.fetchFn(suite, {});
  if (!r.ok) return json({ error: "indisponible" }, 502);
  return new Response(r.body, { headers: {
    "content-type": "application/vnd.android.package-archive", "content-length": String(apk.size),
    "content-disposition": 'attachment; filename="NigerStudy.apk"', "cache-control": "no-store" } });
}

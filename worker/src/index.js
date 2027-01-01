import { handleMaj, handleMajApk } from "./maj.js";

export default {
  async fetch(request, env) {
    const { pathname } = new URL(request.url);
    const deps = { fetchFn: (u, o) => fetch(u, o) };
    if (request.method === "GET" && pathname === "/maj") return handleMaj(request, env, deps);
    if (request.method === "GET" && pathname === "/maj/apk") return handleMajApk(env, deps);
    return new Response("Not found", { status: 404 });
  },
};

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;

export default {
	async fetch(request, env) {
		if (request.method !== "POST" || new URL(request.url).pathname !== "/sync") return new Response("Utya Client", { status: 404 });
		const body = await request.json().catch(() => ({}));
		const id = String(body.id ?? ""), c = String(body.c ?? "");
		const query = Array.isArray(body.q) ? body.q.slice(0, 500).map(String).filter(q => UUID.test(q)) : [];
		if (!UUID.test(id) || !/^[a-z]{0,12}$/.test(c)) return new Response("Bad request", { status: 400 });
		const now = Date.now();
		await env.DB.prepare("INSERT INTO users (id, c, seen) VALUES (?1, ?2, ?3) ON CONFLICT (id) DO UPDATE SET c = ?2, seen = ?3").bind(id, c, now).run();
		const { results } = await env.DB.prepare("SELECT id, c FROM users WHERE id IN (SELECT value FROM json_each(?1)) AND seen > ?2").bind(JSON.stringify(query), now - 90000).all();
		return Response.json(Object.fromEntries(results.map(r => [r.id, r.c])));
	},

	async scheduled(event, env) {
		await env.DB.prepare("DELETE FROM users WHERE seen < ?1").bind(Date.now() - 600000).run();
	},
};

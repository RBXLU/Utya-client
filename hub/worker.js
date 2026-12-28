import { DurableObject } from "cloudflare:workers";

const DAY = 864e5, FREE = 14 * DAY, MEMBERS = 50, MARKS = 10, HISTORY = 50;
const LIMITS = { say: [6, 6], create: [3, 60], invite: [10, 60], mark: [10, 10], song: [20, 60], songs: [20, 60], list: [20, 30] };
const SCHEMA = `
	CREATE TABLE IF NOT EXISTS account (nick TEXT PRIMARY KEY, name TEXT, key TEXT, uuid TEXT, team INTEGER, since INTEGER, seen INTEGER);
	CREATE INDEX IF NOT EXISTS account_team ON account (team, since);
	CREATE TABLE IF NOT EXISTS team (id INTEGER PRIMARY KEY AUTOINCREMENT, nick TEXT UNIQUE, name TEXT, open INTEGER, owner TEXT);
	CREATE TABLE IF NOT EXISTS invite (team INTEGER, nick TEXT, name TEXT, state TEXT, at INTEGER, PRIMARY KEY (team, nick));
	CREATE INDEX IF NOT EXISTS invite_nick ON invite (nick);
	CREATE TABLE IF NOT EXISTS chat (id INTEGER PRIMARY KEY AUTOINCREMENT, team INTEGER, name TEXT, text TEXT, at INTEGER);
	CREATE INDEX IF NOT EXISTS chat_team ON chat (team, id);
	CREATE TABLE IF NOT EXISTS mark (id INTEGER PRIMARY KEY AUTOINCREMENT, team INTEGER, nick TEXT, name TEXT, kind INTEGER, x INTEGER, y INTEGER, z INTEGER, world TEXT, dim TEXT, at INTEGER);
	CREATE INDEX IF NOT EXISTS mark_team ON mark (team, nick);
`;

const clean = (text, max) => [...String(text ?? "").replace(/[\p{C}§]/gu, " ").replace(/\s+/g, " ").trim()].slice(0, max).join("");
const int = (value, max) => Math.max(-max, Math.min(max, Math.trunc(value) || 0));
const hash = async (type, text) => [...new Uint8Array(await crypto.subtle.digest(type, new TextEncoder().encode(text)))].map(b => b.toString(16).padStart(2, "0")).join("");

function send(ws, message) {
	try {
		ws.send(JSON.stringify(message));
	} catch {}
}

export class Hub extends DurableObject {
	constructor(ctx, env) {
		super(ctx, env);
		this.sql = ctx.storage.sql;
		this.sql.exec(SCHEMA);
		this.online = new Map();
		for (const ws of ctx.getWebSockets()) {
			const a = ws.deserializeAttachment();
			if (a?.nick) this.online.set(a.nick, { ...a, ws, used: {} });
		}
		ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
		ctx.blockConcurrencyWhile(async () => await ctx.storage.getAlarm() ?? ctx.storage.setAlarm(Date.now() + DAY));
	}

	rows(query, ...args) {
		return this.sql.exec(query, ...args).toArray();
	}

	row(query, ...args) {
		return this.rows(query, ...args)[0];
	}

	fetch(request) {
		const [client, ws] = Object.values(new WebSocketPair());
		this.ctx.acceptWebSocket(ws);
		ws.serializeAttachment({ ip: request.headers.get("CF-Connecting-IP") });
		return new Response(null, { status: 101, webSocket: client });
	}

	async webSocketMessage(ws, data) {
		let m;
		try {
			m = data.length < 12000 && JSON.parse(data);
		} catch {}
		if (!m?.t) return ws.close(1008);
		const a = ws.deserializeAttachment(), me = this.online.get(a?.nick);
		if (a?.ip !== undefined) return m.t === "hello" ? this.hello(ws, a, m) : m.t === "proof" && a.id ? this.proof(ws, a, m) : undefined;
		if (me?.ws !== ws || !ACTIONS.includes(m.t)) return;
		const [max, seconds] = LIMITS[m.t] ?? [20, 10], now = Date.now(), used = me.used[m.t];
		if (!(used?.until > now)) me.used[m.t] = { n: 1, until: now + seconds * 1000 };
		else if (++used.n > max) return send(ws, { t: "err", e: "slow" });
		const e = this[m.t](me, m);
		if (e) send(ws, { t: "err", e });
	}

	webSocketClose(ws) {
		const nick = ws.deserializeAttachment()?.nick, me = this.online.get(nick);
		if (me?.ws !== ws) return;
		this.online.delete(nick);
		if (me.team) this.push(me.team);
	}

	webSocketError(ws) {
		this.webSocketClose(ws);
	}

	async hello(ws, a, m) {
		const name = String(m.name), nick = name.toLowerCase(), key = await hash("SHA-256", String(m.key));
		if (!/^[!-~]{1,16}$/.test(name) || String(m.key).length < 32) return ws.close(1008);
		if (this.row("SELECT key FROM account WHERE nick = ?", nick)?.key === key) return this.enter(ws, nick, name);
		const id = crypto.randomUUID();
		ws.serializeAttachment({ ...a, name, key, id });
		send(ws, { t: "prove", id });
	}

	async proof(ws, { ip, name, key, id }, m) {
		ws.serializeAttachment({ ip });
		const nick = name.toLowerCase(), found = m.ok ? await fetch(`${this.env.SESSION}?username=${encodeURIComponent(name)}&serverId=${await hash("SHA-1", "utya" + id)}`).catch(() => {}) : null;
		const profile = found?.status === 200 ? await found.json() : null, uuid = profile?.name.toLowerCase() === nick ? profile.id : null;
		const old = this.row("SELECT uuid, seen FROM account WHERE nick = ?", nick), left = old && !old.uuid ? old.seen + FREE - Date.now() : 0;
		if (!uuid && old && (old.uuid || left > 0)) {
			send(ws, { t: "taken", days: Math.ceil(left / DAY) });
			return ws.close(4000);
		}
		if (!old && !(await this.env.LIMIT.limit({ key: "new " + ip, delta: 7 })).success) return ws.close(1013);
		if (old && !(uuid && old.uuid === uuid)) this.quit(nick);
		this.sql.exec("INSERT INTO account (nick, name, key, uuid, seen) VALUES (?1, ?2, ?3, ?4, ?5) ON CONFLICT (nick) DO UPDATE SET key = ?3, uuid = ?4, seen = ?5", nick, name, key, uuid, Date.now());
		this.enter(ws, nick, name);
	}

	enter(ws, nick, name) {
		const old = this.online.get(nick), now = Date.now();
		this.sql.exec("UPDATE account SET name = ?, seen = ? WHERE nick = ? AND (name != ? OR seen < ?)", name, now, nick, name, now - DAY / 24);
		const { team } = this.row("SELECT team FROM account WHERE nick = ?", nick), me = { nick, name, team, ws, used: {} };
		this.online.set(nick, me);
		this.save(me);
		if (old) {
			old.ws.serializeAttachment(null);
			old.ws.close(4000);
		}
		send(ws, { t: "me", name });
		this.invites(nick);
		if (team) {
			this.history(me);
			this.push(team);
		}
	}

	save({ nick, name, team, song, ws }) {
		ws.serializeAttachment({ nick, name, team, song });
	}

	history(me) {
		send(me.ws, { t: "chat", list: this.rows("SELECT name AS n, text AS m, at FROM (SELECT * FROM chat WHERE team = ? ORDER BY id DESC LIMIT ?) ORDER BY id", me.team, HISTORY) });
	}

	invites(nick) {
		const me = this.online.get(nick);
		if (me) send(me.ws, { t: "invites", list: this.rows("SELECT t.id, t.name, a.name AS owner FROM invite i JOIN team t ON t.id = i.team JOIN account a ON a.nick = t.owner WHERE i.nick = ? AND i.state = 'wait' ORDER BY i.at DESC", nick) });
	}

	push(id) {
		const { name, open, owner } = this.row("SELECT * FROM team WHERE id = ?", id);
		const members = this.rows("SELECT nick, name FROM account WHERE team = ? ORDER BY since", id).map(a => ({ n: a.name, on: this.online.has(a.nick), owner: a.nick === owner }));
		const invited = this.rows("SELECT name FROM invite WHERE team = ? AND state = 'wait' ORDER BY at", id).map(i => i.name);
		const marks = this.rows("SELECT m.id, m.name, a.name AS author, kind, x, y, z, world, dim FROM mark m JOIN account a ON a.nick = m.nick WHERE m.team = ? ORDER BY m.id", id);
		this.cast(id, { t: "team", team: { id, name, open: !!open, members, invited, marks } });
	}

	cast(id, message) {
		for (const me of this.online.values()) if (me.team === id) send(me.ws, message);
	}

	settle(me, id) {
		this.sql.exec("UPDATE account SET team = ?, since = ? WHERE nick = ?", id, Date.now(), me.nick);
		this.sql.exec("DELETE FROM invite WHERE team = ? AND nick = ?", id, me.nick);
		me.team = id;
		this.save(me);
		this.invites(me.nick);
		this.history(me);
		this.push(id);
	}

	quit(nick) {
		const { team } = this.row("SELECT team FROM account WHERE nick = ?", nick) ?? {}, me = this.online.get(nick);
		if (!team) return;
		this.sql.exec("UPDATE account SET team = NULL WHERE nick = ?", nick);
		this.sql.exec("DELETE FROM mark WHERE team = ? AND nick = ?", team, nick);
		if (me) {
			me.team = null;
			this.save(me);
			send(me.ws, { t: "team", team: null });
		}
		const next = this.row("SELECT nick FROM account WHERE team = ? ORDER BY since", team);
		if (next) {
			this.sql.exec("UPDATE team SET owner = ? WHERE id = ? AND owner = ?", next.nick, team, nick);
			return this.push(team);
		}
		const invited = this.rows("SELECT nick FROM invite WHERE team = ?", team);
		for (const part of ["team WHERE id", "invite WHERE team", "chat WHERE team", "mark WHERE team"]) this.sql.exec(`DELETE FROM ${part} = ?`, team);
		for (const i of invited) this.invites(i.nick);
	}

	owned(me) {
		return this.row("SELECT * FROM team WHERE id = ? AND owner = ?", me.team, me.nick);
	}

	create(me, m) {
		const name = clean(m.name, 24), nick = name.toLowerCase();
		if (me.team) return "busy";
		if ([...name].length < 2) return "short";
		if (this.row("SELECT 1 FROM team WHERE nick = ?", nick)) return "exists";
		this.settle(me, this.row("INSERT INTO team (nick, name, open, owner) VALUES (?, ?, ?, ?) RETURNING id", nick, name, m.open ? 1 : 0, me.nick).id);
	}

	invite(me, m) {
		const name = String(m.name), nick = name.toLowerCase(), old = this.row("SELECT state, at FROM invite WHERE team = ? AND nick = ?", me.team, nick);
		if (!this.owned(me)) return "owner";
		if (!/^[!-~]{1,16}$/.test(name) || nick === me.nick) return "nick";
		if (this.row("SELECT 1 FROM account WHERE nick = ? AND team = ?", nick, me.team)) return "member";
		if (old?.state === "no" && old.at > Date.now() - DAY) return "declined";
		if (this.row("SELECT COUNT(*) AS n FROM invite WHERE team = ? AND state = 'wait'", me.team).n >= MEMBERS) return "full";
		this.sql.exec("INSERT OR REPLACE INTO invite (team, nick, name, state, at) VALUES (?, ?, ?, 'wait', ?)", me.team, nick, name, Date.now());
		this.invites(nick);
		this.push(me.team);
	}

	cancel(me, m) {
		if (!this.owned(me)) return "owner";
		const nick = String(m.name).toLowerCase();
		this.sql.exec("DELETE FROM invite WHERE team = ? AND nick = ? AND state = 'wait'", me.team, nick);
		this.invites(nick);
		this.push(me.team);
	}

	decline(me, m) {
		const id = int(m.id, 2 ** 50);
		this.sql.exec("UPDATE invite SET state = 'no', at = ? WHERE team = ? AND nick = ? AND state = 'wait'", Date.now(), id, me.nick);
		this.invites(me.nick);
		if (this.row("SELECT 1 FROM team WHERE id = ?", id)) this.push(id);
	}

	join(me, m) {
		const id = int(m.id, 2 ** 50), team = this.row("SELECT open FROM team WHERE id = ?", id), invite = this.row("SELECT state, at FROM invite WHERE team = ? AND nick = ?", id, me.nick);
		if (me.team) return "busy";
		if (!team || !team.open && invite?.state !== "wait") return "gone";
		if (invite?.state === "kick" && invite.at > Date.now() - DAY) return "kicked";
		if (this.row("SELECT COUNT(*) AS n FROM account WHERE team = ?", id).n >= MEMBERS) return "full";
		this.settle(me, id);
	}

	leave(me) {
		this.quit(me.nick);
	}

	kick(me, m) {
		const nick = String(m.name).toLowerCase(), who = this.row("SELECT name FROM account WHERE nick = ? AND team = ?", nick, me.team);
		if (!this.owned(me) || nick === me.nick || !who) return "owner";
		this.sql.exec("INSERT OR REPLACE INTO invite (team, nick, name, state, at) VALUES (?, ?, ?, 'kick', ?)", me.team, nick, who.name, Date.now());
		this.quit(nick);
		if (this.online.has(nick)) send(this.online.get(nick).ws, { t: "err", e: "kicked" });
	}

	open(me, m) {
		if (!this.owned(me)) return "owner";
		this.sql.exec("UPDATE team SET open = ? WHERE id = ?", m.open ? 1 : 0, me.team);
		this.push(me.team);
	}

	list(me, m) {
		const on = {};
		for (const { team } of this.online.values()) on[team] = (on[team] ?? 0) + 1;
		const list = this.rows("SELECT t.id, t.name, COUNT(*) AS n FROM team t JOIN account a ON a.team = t.id WHERE t.open = 1 AND instr(t.nick, ?) GROUP BY t.id", clean(m.q, 24).toLowerCase());
		send(me.ws, { t: "list", list: list.map(t => ({ ...t, on: on[t.id] ?? 0 })).sort((a, b) => b.on - a.on || b.n - a.n).slice(0, 50) });
	}

	say(me, m) {
		const text = clean(m.text, 200), at = Date.now();
		if (!me.team || !text) return;
		const { id } = this.row("INSERT INTO chat (team, name, text, at) VALUES (?, ?, ?, ?) RETURNING id", me.team, me.name, text, at);
		if (id % 10 === 0) this.sql.exec("DELETE FROM chat WHERE team = ?1 AND id <= (SELECT id FROM chat WHERE team = ?1 ORDER BY id DESC LIMIT 1 OFFSET ?2)", me.team, HISTORY);
		this.cast(me.team, { t: "say", n: me.name, m: text, at });
	}

	mark(me, m) {
		if (!me.team) return;
		this.sql.exec("INSERT INTO mark (team, nick, name, kind, x, y, z, world, dim, at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
			me.team, me.nick, clean(m.name, 24), int(m.kind, 99), int(m.x, 3e7), int(m.y, 1e4), int(m.z, 3e7), clean(m.world, 16), clean(m.dim, 64), Date.now());
		this.sql.exec("DELETE FROM mark WHERE id IN (SELECT id FROM mark WHERE team = ? AND nick = ? ORDER BY id DESC LIMIT -1 OFFSET ?)", me.team, me.nick, MARKS);
		this.push(me.team);
	}

	unmark(me, m) {
		if (!me.team) return;
		this.sql.exec("DELETE FROM mark WHERE id = ? AND team = ? AND (nick = ? OR ?)", int(m.id, 2 ** 50), me.team, me.nick, this.owned(me) ? 1 : 0);
		this.push(me.team);
	}

	song(me, m) {
		const title = clean(m.title, 100), art = /^[A-Za-z0-9+/]{9216}$/.test(m.art) ? m.art : "";
		me.song = title ? { v: 1 + Math.floor(Math.random() * 1e9), title, artist: clean(m.artist, 100), art, team: !!m.team, length: int(m.length, 1e9), at: Date.now() - int(m.position, 1e9) } : undefined;
		this.save(me);
	}

	songs(me, m) {
		const out = {};
		for (const [name, v] of Object.entries(m.q ?? {}).slice(0, 40)) {
			const who = this.online.get(name.toLowerCase()), song = who?.song && (!who.song.team || me.team && who.team === me.team) ? who.song : null;
			if ((song?.v ?? 0) !== v) out[name] = song && { v: song.v, title: song.title, artist: song.artist, art: song.art, length: song.length, position: Date.now() - song.at };
		}
		if (Object.keys(out).length) send(me.ws, { t: "songs", songs: out });
	}

	async alarm() {
		const now = Date.now();
		this.sql.exec("DELETE FROM invite WHERE at < ?", now - FREE);
		this.sql.exec("DELETE FROM mark WHERE at < ?", now - 30 * DAY);
		for (const { nick } of this.rows("SELECT nick FROM account WHERE seen < ?", now - 60 * DAY)) {
			if (this.online.has(nick)) continue;
			this.quit(nick);
			this.sql.exec("DELETE FROM account WHERE nick = ?", nick);
		}
		await this.ctx.storage.setAlarm(now + DAY);
	}
}

const ACTIONS = ["create", "invite", "cancel", "decline", "join", "leave", "kick", "open", "list", "say", "mark", "unmark", "song", "songs"];

export default {
	async fetch(request, env) {
		if (request.headers.get("Upgrade") !== "websocket") return new Response("Utya Hub", { status: 426 });
		if (!(await env.LIMIT.limit({ key: request.headers.get("CF-Connecting-IP") ?? "" })).success) return new Response("Too many connections", { status: 429 });
		return env.HUB.getByName("main").fetch(request);
	},
};

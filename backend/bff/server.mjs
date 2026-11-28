import https from "node:https";
import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";

const ROOT = path.dirname(fileURLToPath(import.meta.url));
const STATE_DIR = process.env.STATE_DIR || path.join(ROOT, "..", "state");
const TLS_DIR = process.env.TLS_DIR || path.join(ROOT, "..", "tls");
const PORT = Number(process.env.PORT || 3201);
const REPO_URL = process.env.REPO_URL || "http://127.0.0.1:3200";
const TOKEN_FILE = path.join(STATE_DIR, "app-token.txt");
const SESSION_FILE = path.join(STATE_DIR, "qq-session.txt");

fs.mkdirSync(STATE_DIR, { recursive: true });

function readTrim(file) {
  try {
    return fs.readFileSync(file, "utf8").trim();
  } catch {
    return "";
  }
}

const APP_TOKEN = process.env.ZQMP_TOKEN || readTrim(TOKEN_FILE);
if (!APP_TOKEN || APP_TOKEN.length < 32) {
  console.error("缺少应用 token：先运行 init.mjs 生成，或设置 ZQMP_TOKEN（至少 32 字符）。");
  process.exit(1);
}

let qqSession = readTrim(SESSION_FILE);

const GET_WHITELIST = new Set([
  "/user/detail",
  "/user/vip",
  "/user/liked-songs",
  "/user/playlist",
  "/user/playlist-detail",
  "/user/daily-songs",
  "/user/guess-you-like",
  "/recommend/playlists",
  "/search",
  "/song/similar",
]);

function log(line) {
  console.log(`[${new Date().toISOString()}] ${line}`);
}

function safeEqual(a, b) {
  const ba = Buffer.from(String(a));
  const bb = Buffer.from(String(b));
  if (ba.length !== bb.length) return false;
  return crypto.timingSafeEqual(ba, bb);
}

async function repoFetch(method, pathname, query, body, withSession) {
  const url = new URL(pathname, REPO_URL);
  for (const [k, v] of Object.entries(query || {})) {
    if (v !== undefined && v !== null && v !== "") url.searchParams.set(k, String(v));
  }
  const headers = { accept: "application/json" };
  if (withSession && qqSession) headers["x-qq-session"] = qqSession;
  if (body !== undefined) headers["content-type"] = "application/json";
  const res = await fetch(url, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await res.text();
  let json;
  try {
    json = JSON.parse(text);
  } catch {
    json = { code: res.status, message: "上游返回非 JSON" };
  }
  return { status: res.status, json };
}

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (c) => {
      raw += c;
      if (raw.length > 1024 * 1024) {
        reject(new Error("body too large"));
        req.destroy();
      }
    });
    req.on("end", () => {
      try {
        resolve(raw ? JSON.parse(raw) : {});
      } catch {
        reject(new Error("bad json"));
      }
    });
    req.on("error", reject);
  });
}

function tokenOfCookieString(cookie) {
  for (const entry of String(cookie || "").split(";")) {
    const i = entry.indexOf("=");
    if (i > 0 && entry.slice(0, i).trim() === "qqmusic_session") {
      return entry.slice(i + 1).trim();
    }
  }
  return "";
}

async function handle(req, res) {
  const url = new URL(req.url, "https://zqmp.local");
  const route = `${req.method} ${url.pathname}`;

  if (route === "GET /api/health") {
    sendJson(res, 200, { ok: true, service: "zqmp-bff", loggedIn: Boolean(qqSession) });
    return;
  }

  const supplied = req.headers["x-zqmp-token"];
  if (!safeEqual(supplied || "", APP_TOKEN)) {
    log(`${route} 401`);
    sendJson(res, 401, { ok: false, error: "unauthorized" });
    return;
  }

  try {
    const body = req.method === "POST" ? await readBody(req) : {};

    if (route === "POST /api/login/channels") {
      const r = await repoFetch("GET", "/login/channels", {}, undefined, false);
      log(`${route} ${r.status}`);
      sendJson(res, r.status, r.json);
      return;
    }

    if (route === "POST /api/login/qr") {
      const channel = String(body.channel || "qqmusic");
      const key = await repoFetch("GET", "/login/qr/key", { channel }, undefined, false);
      const unikey = key.json?.data?.unikey || key.json?.unikey;
      if (!unikey) {
        sendJson(res, 502, { ok: false, error: "qr key failed", upstream: key.json });
        return;
      }
      const create = await repoFetch("GET", "/login/qr/create", { key: unikey }, undefined, false);
      const image = create.json?.data?.qrimg || create.json?.data?.image || create.json?.data?.base64;
      log(`${route} ${create.status} channel=${channel}`);
      sendJson(res, create.status, { ok: create.status === 200, key: unikey, image, upstream: create.json });
      return;
    }

    if (route === "POST /api/login/qr/check") {
      const r = await repoFetch("GET", "/login/qr/check", { key: body.key }, undefined, false);
      const code = r.json?.code;
      if (code === 803) {
        const token = tokenOfCookieString(r.json?.cookie) || tokenOfCookieString(r.json?.data?.cookie);
        if (token) {
          qqSession = token;
          fs.writeFileSync(SESSION_FILE, token, "utf8");
        }
      }
      log(`${route} ${r.status} code=${code}`);
      sendJson(res, r.status, { ok: true, code, message: r.json?.message, loggedIn: code === 803 });
      return;
    }

    if (route === "POST /api/login/qr/cancel") {
      const r = await repoFetch("GET", "/login/qr/cancel", { key: body.key }, undefined, false);
      log(`${route} ${r.status}`);
      sendJson(res, r.status, r.json);
      return;
    }

    if (route === "POST /api/login/status") {
      const r = await repoFetch("GET", "/login/status", {}, undefined, true);
      const profile = r.json?.data?.profile || null;
      log(`${route} ${r.status} loggedIn=${Boolean(profile)}`);
      sendJson(res, 200, { ok: true, loggedIn: Boolean(profile), profile });
      return;
    }

    if (route === "POST /api/logout") {
      const r = await repoFetch("GET", "/logout", {}, undefined, true);
      qqSession = "";
      fs.writeFileSync(SESSION_FILE, "", "utf8");
      log(`${route} ${r.status}`);
      sendJson(res, 200, { ok: true, upstream: r.json });
      return;
    }

    if (route === "POST /api/session/refresh") {
      const r = await repoFetch("POST", "/login/refresh", {}, {}, true);
      log(`${route} ${r.status}`);
      sendJson(res, r.status, r.json);
      return;
    }

    if (route === "POST /api/like") {
      const { id, mid, liked } = body;
      if (!Number.isInteger(id) || typeof mid !== "string" || typeof liked !== "boolean") {
        sendJson(res, 400, { ok: false, error: "id/mid/liked required" });
        return;
      }
      const r = await repoFetch("POST", "/user/song/like", {}, { song: { id, mid, type: 0 }, liked }, true);
      log(`${route} ${r.status} liked=${liked}`);
      sendJson(res, r.status, r.json);
      return;
    }

    if (route === "POST /api/vip") {
      const r = await repoFetch("GET", "/user/vip", {}, undefined, true);
      const vipLevel = ["super", "green", "free", "unknown"].includes(r.json?.vipLevel)
        ? r.json.vipLevel
        : "unknown";
      log(`${route} ${r.status} level=${vipLevel}`);
      sendJson(res, r.status, {
        code: r.status,
        isVip: r.json?.isVip === true,
        vipLevel,
      });
      return;
    }

    if (route === "POST /api/lyric") {
      const mid = String(body.mid || "");
      if (!/^[A-Za-z0-9]{14}$/.test(mid)) {
        sendJson(res, 400, { ok: false, error: "bad mid" });
        return;
      }
      const r = await repoFetch("GET", "/getLyric", { songmid: mid, isFormat: "1" }, undefined, false);
      const lyric = r.json?.response?.lyric || r.json?.data?.lyric || r.json?.lyric;
      const lines = Array.isArray(lyric?.lines)
        ? lyric.lines.flatMap((line) => {
            const time = Number(line?.time);
            const txt = String(line?.txt || "").trim();
            return Number.isFinite(time) && time >= 0 && txt ? [{ time: Math.round(time), txt }] : [];
          })
        : [];
      log(`${route} ${r.status} lines=${lines.length}`);
      sendJson(res, r.status === 200 ? r.status : 502, { ok: r.status === 200, lines });
      return;
    }

    if (route === "POST /api/play") {
      const mid = String(body.mid || "");
      const quality = String(body.quality || "320");
      if (!/^[A-Za-z0-9]{14}$/.test(mid)) {
        sendJson(res, 400, { ok: false, error: "bad mid" });
        return;
      }
      if (!["128", "320", "flac", "best"].includes(quality)) {
        sendJson(res, 400, { ok: false, error: "bad quality" });
        return;
      }
      const r = await repoFetch("GET", `/getMusicPlay/${mid}`, { quality }, undefined, true);
      const playUrl = r.json?.data?.playUrl;
      const playEntry = playUrl?.[mid] || Object.values(playUrl || {})[0] || {};
      const rawUrl = playEntry.url || r.json?.data?.url || r.json?.url || "";
      const urlPlay = rawUrl.startsWith("http://") ? `https://${rawUrl.slice(7)}` : rawUrl;
      const actual = playEntry.source?.quality || playEntry.quality || r.json?.data?.quality || r.json?.quality;
      log(`${route} ${r.status} quality=${quality} got=${Boolean(urlPlay)} https=${urlPlay.startsWith("https://")}`);
      sendJson(res, r.status, {
        ok: Boolean(urlPlay),
        url: urlPlay,
        quality: actual || quality,
        restriction: playEntry.restriction || r.json?.data?.restriction || r.json?.restriction || null,
        upstreamCode: r.json?.code,
      });
    }

    if (route === "POST /api/data") {
      const pathname = String(body.path || "");
      if (!GET_WHITELIST.has(pathname)) {
        sendJson(res, 403, { ok: false, error: "path not allowed" });
        return;
      }
      const query = body.query && typeof body.query === "object" ? body.query : {};
      const r = await repoFetch("GET", pathname, query, undefined, true);
      log(`${route} ${r.status} ${pathname}`);
      sendJson(res, r.status, r.json);
      return;
    }

    sendJson(res, 404, { ok: false, error: "not found" });
  } catch (error) {
    log(`${route} 500 ${error.message}`);
    if (res.headersSent) {
      res.destroy();
      return;
    }
    sendJson(res, 500, { ok: false, error: "bff error" });
  }
}

const keyFile = path.join(TLS_DIR, "server.key");
const crtFile = path.join(TLS_DIR, "server.crt");
if (fs.existsSync(keyFile) && fs.existsSync(crtFile)) {
  https
    .createServer({ key: fs.readFileSync(keyFile), cert: fs.readFileSync(crtFile) }, handle)
    .listen(PORT, () => log(`ZQMP BFF (HTTPS) listening on ${PORT}`));
} else {
  http.createServer(handle).listen(PORT, () => log(`ZQMP BFF (HTTP, 无 TLS 证书) listening on ${PORT}`));
}
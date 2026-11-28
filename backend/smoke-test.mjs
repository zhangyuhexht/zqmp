import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.dirname(fileURLToPath(import.meta.url));
const base = (process.env.ZQMP_URL || "https://127.0.0.1:3201").replace(/\/$/, "");
const token = fs.readFileSync(path.join(root, "state", "app-token.txt"), "utf8").trim();

async function post(route, body = {}, withToken = true) {
  const response = await fetch(base + route, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      ...(withToken ? { "x-zqmp-token": token } : {}),
    },
    body: JSON.stringify(body),
  });
  const text = await response.text();
  let json;
  try {
    json = JSON.parse(text);
  } catch {
    json = { raw: text };
  }
  return { status: response.status, json };
}

const health = await fetch(base + "/api/health");
assert.equal(health.status, 200, "health endpoint must be public");
assert.equal((await health.json()).service, "zqmp-bff");

const unauthorized = await post("/api/login/channels", {}, false);
assert.equal(unauthorized.status, 401, "missing token must be rejected");

const channels = await post("/api/login/channels");
assert.equal(channels.status, 200, "authenticated channels request must succeed");
assert.ok(channels.json.data.channels.includes("qqmusic"), "qqmusic channel must exist");

const search = await post("/api/data", {
  path: "/search",
  query: { keyword: "周杰伦", type: "song", page: 1, limit: 5 },
});
assert.equal(search.status, 200, "authenticated search proxy must succeed");
assert.ok(search.json.code === 0 || search.json.code === 200, "search upstream code must be successful");
assert.ok(Array.isArray(search.json.items) && search.json.items.length > 0, "search must return songs");

console.log("PASS health");
console.log("PASS unauthorized rejected");
console.log("PASS channels", channels.json.data.channels.join(","));
console.log("PASS search", search.json.items.length, "items");

const login = await post("/api/login/status");
if (login.json.loggedIn) {
  const daily = await post("/api/data", { path: "/user/daily-songs", query: {} });
  assert.equal(daily.status, 200, "authenticated daily request must succeed");
  const track = daily.json.songs?.[0];
  assert.ok(track?.mid, "daily recommendations must include a song mid");

  const vip = await post("/api/vip");
  assert.equal(vip.status, 200, "authenticated VIP request must succeed");
  assert.equal(vip.json.code, 200, "VIP response must use the upstream status code");
  assert.ok(["super", "green", "free", "unknown"].includes(vip.json.vipLevel), "VIP level must be normalized");

  const lyric = await post("/api/lyric", { mid: track.mid });
  assert.equal(lyric.status, 200, "authenticated lyric request must succeed");
  assert.equal(lyric.json.ok, true, "lyric response must be successful");
  assert.ok(Array.isArray(lyric.json.lines), "lyric response must include parsed lines");
  if (lyric.json.lines.length > 0) {
    assert.ok(Number.isFinite(lyric.json.lines[0].time), "lyric timestamps must be numbers");
    assert.equal(typeof lyric.json.lines[0].txt, "string", "lyric text must be strings");
  }
  console.log("PASS VIP", vip.json.vipLevel, "lyrics", lyric.json.lines.length, "lines");

  const play = await post("/api/play", { mid: track.mid, quality: "320" });
  assert.equal(play.status, 200, "authenticated playback request must succeed");
  assert.equal(play.json.ok, true, "playback response must include a URL");
  assert.ok(play.json.url.startsWith("https://"), "audio URL must use HTTPS");

  const audio = await fetch(play.json.url, { headers: { range: "bytes=0-0" } });
  assert.ok(audio.status === 200 || audio.status === 206, "audio CDN must be readable");
  assert.ok((audio.headers.get("content-type") || "").startsWith("audio/"), "audio CDN must return audio");
  await audio.body?.cancel();
  console.log("PASS playback", play.json.quality || "320", "HTTPS audio");
} else {
  console.log("SKIP playback (not logged in)");
}

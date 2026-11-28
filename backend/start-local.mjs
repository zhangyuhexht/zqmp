import { spawn } from "node:child_process";
import fs from "node:fs";
import network from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.dirname(fileURLToPath(import.meta.url));
const envFile = path.join(root, ".env");
if (!fs.existsSync(envFile)) {
  console.error("缺少 backend/.env，请先运行 node init.mjs 并配置会话密钥。");
  process.exit(1);
}
process.loadEnvFile(envFile);

const repoPort = Number(process.env.REPO1_PORT || 3200);
const bffPort = Number(process.env.BFF_PORT || 3201);
const stateDir = path.join(root, "state");
const tlsDir = path.join(root, "tls");
const sessionSecret = fs.readFileSync(path.join(stateDir, "repo-session-secret.txt"), "utf8").trim();
if (!sessionSecret) {
  console.error("state/repo-session-secret.txt 为空。");
  process.exit(1);
}

const children = [];
let stopping = false;

function start(name, args, env) {
  const child = spawn(process.execPath, args, {
    cwd: root,
    env: { ...process.env, ...env },
    stdio: ["ignore", "pipe", "pipe"],
  });
  children.push(child);
  for (const stream of [child.stdout, child.stderr]) {
    stream.on("data", (chunk) => {
      for (const line of String(chunk).trimEnd().split(/\r?\n/)) {
        console.log(`[${name}] ${line}`);
      }
    });
  }
  child.on("error", (error) => {
    console.error(`[${name}] 启动失败：${error.message}`);
    stop(1);
  });
  child.on("exit", (code, signal) => {
    if (!stopping) {
      console.error(`[${name}] 已退出（code=${code ?? "null"} signal=${signal ?? "null"}）。`);
      stop(code || 1);
    }
  });
}

function stop(code = 0) {
  if (stopping) return;
  stopping = true;
  for (const child of children) child.kill();
  setTimeout(() => process.exit(code), 300);
}

process.on("SIGINT", () => stop(0));
process.on("SIGTERM", () => stop(0));

start("repo1", ["repo1/local-server.mjs"], {
  PORT: String(repoPort),
  QQ_SESSION_SECRET: sessionSecret,
  QQ_AUTH_SESSION_PATH: path.join(stateDir, "qq-auth-session.json"),
  QQ_AUTH_STATE_PATH: path.join(stateDir, "qq-device.json"),
  QQ_PLAYBACK_FALLBACK_ENABLED: "1",
});

start("bff", ["bff/server.mjs"], {
  PORT: String(bffPort),
  REPO_URL: `http://127.0.0.1:${repoPort}`,
  STATE_DIR: stateDir,
  TLS_DIR: tlsDir,
});

const addresses = Object.values(network.networkInterfaces())
  .flat()
  .filter((item) => item?.family === "IPv4" && !item.internal && !item.address.startsWith("169.254."));
const lan = addresses.at(-1)?.address;
console.log(`ZQMP 本地服务已启动。`);
if (lan) console.log(`手机服务器地址：https://${lan}:${bffPort}`);
console.log(`访问令牌文件：${path.join(stateDir, "app-token.txt")}`);
console.log("保持此窗口运行；关闭窗口会停止服务。");

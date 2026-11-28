import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const ROOT = path.dirname(fileURLToPath(import.meta.url));
const STATE = path.join(ROOT, "state");
const TLS = path.join(ROOT, "tls");
fs.mkdirSync(STATE, { recursive: true });
fs.mkdirSync(TLS, { recursive: true });

const tokenFile = path.join(STATE, "app-token.txt");
if (!fs.existsSync(tokenFile) || fs.readFileSync(tokenFile, "utf8").trim().length < 32) {
  const token = crypto.randomBytes(32).toString("base64url");
  fs.writeFileSync(tokenFile, token + "\n", "utf8");
  console.log("已生成应用 token（填入 App 登录页）：");
  console.log(token);
} else {
  console.log("应用 token 已存在：", tokenFile);
}

const keyFile = path.join(TLS, "server.key");
const crtFile = path.join(TLS, "server.crt");
if (!fs.existsSync(keyFile) || !fs.existsSync(crtFile)) {
  try {
    execFileSync(
      "openssl",
      [
        "req", "-x509", "-newkey", "rsa:2048", "-nodes",
        "-keyout", keyFile, "-out", crtFile, "-days", "3650",
        "-subj", "/CN=zqmp.local",
        "-addext", "subjectAltName=DNS:zqmp.local,DNS:localhost,IP:127.0.0.1",
      ],
      { stdio: "inherit" }
    );
    console.log("已生成自签 TLS 证书（10 年）。App 通过 SPKI 固定信任它。");
  } catch {
    console.error("生成证书失败：请安装 openssl 后重跑，或手动执行：");
    console.error(
      `openssl req -x509 -newkey rsa:2048 -nodes -keyout ${keyFile} -out ${crtFile} -days 3650 -subj "/CN=zqmp.local" -addext "subjectAltName=DNS:zqmp.local,DNS:localhost,IP:127.0.0.1"`
    );
    process.exitCode = 1;
  }
} else {
  console.log("TLS 证书已存在：", crtFile);
}

const sessionSecretFile = path.join(STATE, "repo-session-secret.txt");
if (!fs.existsSync(sessionSecretFile)) {
  fs.writeFileSync(sessionSecretFile, crypto.randomBytes(32).toString("base64url") + "\n", "utf8");
  console.log("已生成 Repo 1 会话加密密钥：", sessionSecretFile);
}
console.log("完成。部署时把 state/ 与 tls/ 挂进容器并持久化。");
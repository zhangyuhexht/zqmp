process.env.NODE_ENV = "test";
process.env.AUTO_OPEN_EXPLORER = "false";

import http from "node:http";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const root = path.dirname(fileURLToPath(import.meta.url));
const entry = path.join(root, "node_modules", "@yakult-green-tea", "qq-music-api", "dist", "src", "app.js");
const module = await import(pathToFileURL(entry).href);
const app = module.default?.default || module.default;
const port = Number(process.env.PORT || 3200);

http.createServer(app.callback()).listen(port, "127.0.0.1", () => {
  console.log(`[repo1] listening on http://127.0.0.1:${port}`);
});

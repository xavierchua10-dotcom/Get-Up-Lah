// copies the web app (repo root) into www/ for the APK
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..'), out = path.join(__dirname, 'www');
fs.rmSync(out, { recursive: true, force: true });
fs.mkdirSync(out);
for (const f of ['index.html', 'manifest.webmanifest', 'firebase-config.js', 'icon-192.png', 'icon-512.png', 'games', 'fonts'])
  fs.cpSync(path.join(root, f), path.join(out, f), { recursive: true });

#!/usr/bin/env node
const fs = require('fs'), path = require('path'), crypto = require('crypto');

const PLAN = { HOUR: 3600e3, D3: 3 * 86400e3, WEEK: 7 * 86400e3, MONTH: 30 * 86400e3 };
const [plan = 'WEEK', count = '1', hwid = 'ANY'] = process.argv.slice(2);

if (!PLAN[plan]) { console.error('plan: HOUR | D3 | WEEK | MONTH'); process.exit(1); }
if (hwid !== 'ANY' && !/^[0-9a-f]{16,32}$/.test(hwid)) {
  console.error('hwid لازمها 16-32 hex أو ANY'); process.exit(1);
}

const priv = fs.readFileSync(path.join(__dirname, 'private.pem'));
const b64u = b => b.toString('base64').replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');

for (let i = 0; i < +count; i++) {
  const exp = Date.now() + PLAN[plan];
  const payload = Buffer.from(`${plan}|${exp}|${hwid}`);
  console.log(`CVIX1.${b64u(payload)}.${b64u(crypto.sign('sha256', payload, priv))}`);
}

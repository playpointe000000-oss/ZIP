const express = require('express');
const crypto = require('crypto');
const db = require('./db');
const app = express();
app.use(express.json({ limit: '4kb' }));

const SECRET = process.env.HMAC_SECRET || 'change-me';
const PLANS = { HOUR: 3600e3, D3: 3 * 86400e3, WEEK: 7 * 86400e3, MONTH: 30 * 86400e3 };
const sign = o => crypto.createHmac('sha256', SECRET).update(JSON.stringify(o)).digest('hex');
const b64 = o => Buffer.from(JSON.stringify(o)).toString('base64');

app.post('/activate', (req, res) => {
  const { key, hwid } = req.body || {};
  if (!key || !hwid) return res.status(400).json({ e: 'ARGS' });
  const row = db.prepare('SELECT * FROM keys WHERE code=?').get(key);
  if (!row) return res.status(404).json({ e: 'INVALID' });
  if (row.hwid && row.hwid !== hwid) return res.status(403).json({ e: 'HWID_MISMATCH' });
  const now = Date.now();
  if (row.expires_at && now > row.expires_at) return res.status(410).json({ e: 'EXPIRED' });
  const exp = row.used_at ? row.expires_at : now + (PLANS[row.plan] || PLANS.D3);
  db.prepare('UPDATE keys SET hwid=?, used_at=COALESCE(used_at,?), expires_at=? WHERE code=?')
    .run(hwid, now, exp, key);
  const p = { hwid, plan: row.plan, exp, iat: now };
  res.json({ token: b64(p), sig: sign(p) });
});

app.post('/verify', (req, res) => {
  const { token, sig, hwid } = req.body || {};
  if (!token || !sig) return res.status(400).json({ e: 'ARGS' });
  const p = JSON.parse(Buffer.from(token, 'base64'));
  if (sign(p) !== sig) return res.status(401).json({ e: 'TAMPERED' });
  if (hwid && p.hwid !== hwid) return res.status(403).json({ e: 'HWID' });
  if (Date.now() > p.exp) return res.status(410).json({ e: 'EXPIRED' });
  res.json({ ok: true, left: p.exp - Date.now() });
});

app.listen(process.env.PORT || 8080, () => console.log('cvix api up'));

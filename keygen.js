const db = require('./db');
const [plan = 'WEEK', count = '1', note = ''] = process.argv.slice(2);
if (!['HOUR', 'D3', 'WEEK', 'MONTH'].includes(plan)) {
  console.error('plan: HOUR | D3 | WEEK | MONTH'); process.exit(1);
}
const ins = db.prepare('INSERT INTO keys (code,plan,created_at,note) VALUES (?,?,?,?)');
for (let i = 0; i < +count; i++) {
  const code = 'CVIX-' + plan + '-' + require('crypto').randomBytes(6).toString('hex').toUpperCase();
  ins.run(code, plan, Date.now(), note);
  console.log(code);
}

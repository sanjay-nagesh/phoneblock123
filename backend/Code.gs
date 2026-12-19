/**
 * PactLock backend. Runs free on Google Apps Script (no server, no card).
 *
 * Script properties (Project Settings > Script properties):
 *   APP_KEY        shared secret, also typed into the phone app (setup() makes one)
 *   PARTNER_EMAIL  who approves unlocks and gets tamper alerts
 *   USER_NAME      name shown in emails, e.g. "Sanjay"
 *   SILENCE_HOURS  hours without a check-in before "phone went quiet" alert (default 6)
 *
 * Deploy > New deployment > Web app, Execute as: Me, Who has access: Anyone.
 * Then run setup() once from the editor to create the timer and APP_KEY.
 */

const PROPS = PropertiesService.getScriptProperties();

function cfg_(k, d) {
  const v = PROPS.getProperty(k);
  return v === null || v === '' ? d : v;
}
function who_() { return cfg_('USER_NAME', 'Your partner'); }
function now_() { return Date.now(); }

function doGet(e) {
  const p = (e && e.parameter) || {};
  const action = p.action || '';
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(10000);
    if (action === 'approve' || action === 'deny') return decide_(p.id, p.t, action, p.confirm === '1');
    if (!p.key || p.key !== cfg_('APP_KEY', '')) return json_({ ok: false, error: 'bad key' });
    switch (action) {
      case 'ping': return json_({ ok: true, partner: cfg_('PARTNER_EMAIL', '') !== '', partnerHint: mask_(cfg_('PARTNER_EMAIL', '')) });
      case 'request': return json_(createRequest_(p));
      case 'status': return json_(status_(p.id));
      case 'heartbeat': return json_(heartbeat_(p));
      case 'alert': return json_(alert_(p.kind));
      default: return json_({ ok: false, error: 'unknown action' });
    }
  } catch (err) {
    return json_({ ok: false, error: String((err && err.message) || err) });
  } finally {
    try { lock.releaseLock(); } catch (e2) {}
  }
}

// ---------- unlock / edit requests ----------

function createRequest_(p) {
  const type = p.type === 'edit' ? 'edit' : 'unlock';
  const minutes = Math.max(1, Math.min(240, parseInt(p.minutes, 10) || 15));
  const id = Utilities.getUuid().replace(/-/g, '').slice(0, 10);
  const token = Utilities.getUuid().replace(/-/g, '');
  const req = {
    id: id, token: token, type: type, minutes: minutes,
    reason: String(p.reason || '').slice(0, 300),
    app: String(p.app || '').slice(0, 80),
    status: 'pending', created: now_()
  };
  PROPS.setProperty('req_' + id, JSON.stringify(req));

  const base = ScriptApp.getService().getUrl();
  const link = function (a) { return base + '?action=' + a + '&id=' + id + '&t=' + token; };
  const html =
    '<p><b>' + esc_(who_()) + '</b> wants to ' + esc_(describe_(req)) + '.</p>' +
    (req.reason ? '<p>Reason: "' + esc_(req.reason) + '"</p>' : '<p>No reason given.</p>') +
    '<p><a href="' + link('approve') + '" style="background:#16a34a;color:#fff;padding:10px 18px;border-radius:6px;text-decoration:none">Approve</a>' +
    '&nbsp;&nbsp;<a href="' + link('deny') + '" style="background:#dc2626;color:#fff;padding:10px 18px;border-radius:6px;text-decoration:none">Deny</a></p>' +
    '<p style="color:#666;font-size:12px">Each link asks you to confirm once more.</p>';
  sendMail_('PactLock: ' + who_() + ' wants to ' + describe_(req), html);
  return { ok: true, id: id };
}

function describe_(req) {
  if (req.type === 'edit') return 'change their lock settings (' + req.minutes + ' min window)';
  return 'use ' + (req.app || 'a locked app') + ' for ' + req.minutes + ' min';
}

function status_(id) {
  const raw = id && PROPS.getProperty('req_' + id);
  if (!raw) return { ok: false, error: 'not found' };
  const r = JSON.parse(raw);
  return { ok: true, status: r.status, type: r.type, minutes: r.minutes };
}

function decide_(id, t, action, confirmed) {
  const raw = id && PROPS.getProperty('req_' + id);
  if (!raw) return page_('Request not found', '<p>It may have expired.</p>');
  const req = JSON.parse(raw);
  if (!t || t !== req.token) return page_('Invalid link', '');
  if (req.status !== 'pending') return page_('Already ' + req.status, '<p>Nothing changed.</p>');
  if (!confirmed) {
    // Second click stops email link scanners from approving by accident.
    const url = ScriptApp.getService().getUrl() + '?action=' + action + '&id=' + id + '&t=' + t + '&confirm=1';
    return page_(action === 'approve' ? 'Approve this?' : 'Deny this?',
      '<p>' + esc_(who_()) + ' wants to ' + esc_(describe_(req)) + '.</p>' +
      (req.reason ? '<p>Reason: "' + esc_(req.reason) + '"</p>' : '') +
      '<p><a target="_top" href="' + url + '" style="font-size:20px">Yes, ' + action + '</a></p>');
  }
  req.status = action === 'approve' ? 'approved' : 'denied';
  req.decided = now_();
  PROPS.setProperty('req_' + id, JSON.stringify(req));
  return page_(req.status === 'approved' ? 'Approved' : 'Denied',
    '<p>Their phone picks this up in a few seconds if the lock screen is open, otherwise within about 15 minutes.</p>');
}

// ---------- tamper detection ----------

function heartbeat_(p) {
  const prev = JSON.parse(PROPS.getProperty('state') || '{}');
  const cur = {
    beat: now_(),
    a11y: p.a11y === '1',
    admin: p.admin === '1',
    pact: p.pact === '1',
    locked: parseInt(p.locked, 10) || 0,
    silentAlerted: false
  };
  const notes = [];
  if (prev.silentAlerted) notes.push('The phone is checking in again.');
  if (!prev.pact && cur.pact) notes.push('Pact started with ' + cur.locked + ' app(s) locked. Edits now need your approval.');
  if (prev.pact && !cur.pact) notes.push('The pact was ended on the phone. If you did not approve an edit window just before this, it was reset (for example by clearing the app\'s data).');
  if (cur.pact) {
    if (!cur.a11y && prev.a11y !== false) notes.push('The lock (Accessibility service) was switched OFF. Locked apps open freely right now.');
    if (cur.a11y && prev.a11y === false) notes.push('The lock (Accessibility service) is back ON.');
    if (!cur.admin && prev.admin === true) notes.push('Uninstall protection was turned off.');
    if (prev.pact && cur.locked < (prev.locked || 0)) notes.push('Locked apps went from ' + prev.locked + ' to ' + cur.locked + '.');
  }
  PROPS.setProperty('state', JSON.stringify(cur));
  if (notes.length) sendMail_('PactLock alert: ' + who_(), '<p>' + notes.map(esc_).join('</p><p>') + '</p>');
  return { ok: true };
}

const ALERTS = {
  admin_disable_requested: 'is trying to turn off uninstall protection (usually the step before uninstalling PactLock).',
  admin_disabled: 'turned off uninstall protection. PactLock can now be uninstalled.'
};

function alert_(kind) {
  if (!ALERTS[kind]) return { ok: false, error: 'unknown alert' };
  const key = 'alert_' + kind;
  const last = parseInt(PROPS.getProperty(key) || '0', 10);
  if (now_() - last < 30 * 60 * 1000) return { ok: true, skipped: true };
  PROPS.setProperty(key, String(now_()));
  sendMail_('PactLock alert: ' + who_(), '<p>' + esc_(who_() + ' ' + ALERTS[kind]) + '</p>');
  return { ok: true };
}

/** Timer (every 30 min, made by setup()). Catches uninstalls, force stops and dead phones. */
function checkSilence() {
  const st = JSON.parse(PROPS.getProperty('state') || '{}');
  const hours = parseFloat(cfg_('SILENCE_HOURS', '6'));
  if (st.pact && !st.silentAlerted && st.beat && now_() - st.beat > hours * 3600 * 1000) {
    sendMail_('PactLock alert: ' + who_() + '\'s phone went quiet',
      '<p>No check-in for over ' + hours + ' hours. PactLock may have been uninstalled or force-stopped, or the phone is off or offline.</p>');
    st.silentAlerted = true;
    PROPS.setProperty('state', JSON.stringify(st));
  }
  const all = PROPS.getProperties();
  Object.keys(all).forEach(function (k) {
    if (k.indexOf('req_') !== 0) return;
    try {
      if (now_() - JSON.parse(all[k]).created > 7 * 86400 * 1000) PROPS.deleteProperty(k);
    } catch (e) { PROPS.deleteProperty(k); }
  });
}

/** Run once from the editor after pasting this file. */
function setup() {
  ScriptApp.getProjectTriggers().forEach(function (t) { ScriptApp.deleteTrigger(t); });
  ScriptApp.newTrigger('checkSilence').timeBased().everyMinutes(30).create();
  if (!cfg_('APP_KEY', '')) PROPS.setProperty('APP_KEY', Utilities.getUuid().replace(/-/g, ''));
  Logger.log('APP_KEY = ' + PROPS.getProperty('APP_KEY'));
  if (!cfg_('PARTNER_EMAIL', '')) Logger.log('Now set PARTNER_EMAIL in Project Settings > Script properties.');
}

// ---------- helpers ----------

function sendMail_(subject, html) {
  const to = cfg_('PARTNER_EMAIL', '');
  if (!to) throw new Error('PARTNER_EMAIL not set');
  const day = Utilities.formatDate(new Date(), 'UTC', 'yyyy-MM-dd');
  const count = PROPS.getProperty('mail_day') === day ? parseInt(PROPS.getProperty('mail_count') || '0', 10) : 0;
  if (count >= 60) throw new Error('daily email limit reached');
  MailApp.sendEmail({ to: to, subject: subject, htmlBody: html });
  PROPS.setProperties({ mail_day: day, mail_count: String(count + 1) });
}

function json_(o) {
  return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);
}

function page_(title, bodyHtml) {
  return HtmlService.createHtmlOutput(
    '<div style="font-family:sans-serif;max-width:480px;margin:40px auto;font-size:17px">' +
    '<h2>' + esc_(title) + '</h2>' + bodyHtml + '</div>'
  ).setTitle('PactLock').addMetaTag('viewport', 'width=device-width, initial-scale=1');
}

function mask_(email) {
  const at = email.indexOf('@');
  if (at < 1) return '';
  return email.charAt(0) + '\u2022\u2022\u2022' + email.slice(at);
}

function esc_(s) {
  return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

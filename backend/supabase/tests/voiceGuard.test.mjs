import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildEphemeralTtl,
  evaluateCloudAccess,
  parseQuotaLimits,
} from '../functions/speakx-voice/voiceGuard.mjs';

test('blocks anonymous guest accounts on all cloud Gemini actions', () => {
  const guest = { uid: 'anon-1', isGuest: true };
  for (const action of ['live_token', 'tts', 'start_session', 'live_turn']) {
    const res = evaluateCloudAccess(action, guest, false);
    assert.equal(res.allowed, false);
    assert.equal(res.status, 403);
    assert.equal(res.code, 'SIGN_IN_REQUIRED');
  }
  // Google-signed-in user is permitted
  const google = { uid: 'user-1', isGuest: false };
  assert.equal(evaluateCloudAccess('live_token', google, false).allowed, true);
  // Explicit allowGuests override works for testing only
  assert.equal(evaluateCloudAccess('live_token', guest, true).allowed, true);
  // Missing identity rejected with 401
  assert.equal(evaluateCloudAccess('live_token', null, false).status, 401);
});

test('parses quota limits safely with strict zero-abuse defaults', () => {
  const defaults = parseQuotaLimits({});
  assert.deepEqual(defaults, { live_token: 2, tts: 30, start_session: 5, live_turn: 20 });

  const custom = parseQuotaLimits({
    DAILY_LIVE_TOKEN_LIMIT: '5',
    DAILY_TTS_LIMIT: 'bad',
    DAILY_START_SESSION_LIMIT: '-1',
    DAILY_LIVE_TURN_LIMIT: '0',
  });
  assert.deepEqual(custom, { live_token: 5, tts: 30, start_session: 5, live_turn: 0 });
});

test('builds 10-minute session TTL and 2-minute connect window', () => {
  const base = 1_800_000_000_000;
  const ttl = buildEphemeralTtl(base);
  assert.equal(Date.parse(ttl.expireTime) - base, 10 * 60 * 1000);
  assert.equal(Date.parse(ttl.newSessionExpireTime) - base, 2 * 60 * 1000);
});

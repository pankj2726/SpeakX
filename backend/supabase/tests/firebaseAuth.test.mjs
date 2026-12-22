import test from 'node:test';
import assert from 'node:assert/strict';
import { createFirebaseVerifier } from '../functions/speakx-voice/firebaseAuth.mjs';

const pair = await crypto.subtle.generateKey({name:'RSASSA-PKCS1-v1_5', modulusLength:2048, publicExponent:new Uint8Array([1,0,1]), hash:'SHA-256'}, true, ['sign','verify']);
const jwk = {...await crypto.subtle.exportKey('jwk', pair.publicKey), kid:'test-key'};
const now = 1800000000000;
let calls = 0;
const verify = createFirebaseVerifier('project', async () => {
  calls++;
  return Response.json({keys:[jwk]}, {headers:{'cache-control':'max-age=3600'}});
}, () => now);
const encode = obj => Buffer.from(JSON.stringify(obj)).toString('base64url');
const claims = {iss:'https://securetoken.google.com/project', aud:'project', sub:'alice', iat:1799999900, exp:1800001000, auth_time:1799999900, firebase:{sign_in_provider:'anonymous'}};
async function sign(payload = claims, header = {alg:'RS256', kid:'test-key'}) {
  const data = encode(header) + '.' + encode(payload);
  const sig = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', pair.privateKey, Buffer.from(data));
  return data + '.' + Buffer.from(sig).toString('base64url');
}
test('valid signed token establishes identity and caches keys', async () => {
  const token = await sign();
  assert.deepEqual(await verify(token), {uid:'alice', isGuest:true});
  await verify(token);
  assert.equal(calls, 1);
});
test('rejects wrong project, expired tokens, future times and missing identity', async () => {
  for (const changes of [{aud:'other'}, {iss:'other'}, {exp:1800000000}, {iat:1800000001}, {auth_time:1800000001}, {sub:''}]) {
    await assert.rejects(verify(await sign({...claims, ...changes})));
  }
});
test('rejects altered signatures, unknown keys and algorithm substitution', async () => {
  const token = await sign();
  const [h,p,s] = token.split('.');
  await assert.rejects(verify(h + '.' + encode({...claims, sub:'victim'}) + '.' + s));
  await assert.rejects(verify(await sign(claims, {alg:'RS256', kid:'unknown'})));
  await assert.rejects(verify(await sign(claims, {alg:'none', kid:'test-key'})));
  await assert.rejects(verify('malformed'));
});
test('fails closed when project or key service is unavailable', async () => {
  await assert.rejects(createFirebaseVerifier('', async () => Response.json({keys:[jwk]}), () => now)(await sign()));
  await assert.rejects(createFirebaseVerifier('project', async () => new Response('', {status:503}), () => now)(await sign()));
});

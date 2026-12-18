/**
 * Section 10.6 PII redactor for opt-in development transcripts before dev-bucket storage.
 */

const EMAIL_RE = /\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b/g;
const AADHAAR_RE = /\b\d{4}[\s-]?\d{4}[\s-]?\d{4}\b/g;
const INDIA_PHONE_RE = /(?:\+91[\s-]?)?\b[6-9]\d{4}[\s-]?\d{5}\b/g;
const PAN_RE = /\b[A-Z]{5}\d{4}[A-Z]\b/g;
const LONG_DIGITS_RE = /\b\d[\d\s-]{7,18}\d\b/g;
const ADDRESS_RE = /\b(?:Flat|House|Plot|Door|Street|St\.|Road|Rd\.|Lane|Sector|Phase|Block|Colony|Nagar|Pin\s*\d{6})\s*[#A-Za-z0-9,\-\/ ]{2,48}/gi;

export function redactTranscriptText(raw: string): string {
  if (!raw) return "";
  return raw
    .replace(EMAIL_RE, "[REDACTED_EMAIL]")
    .replace(AADHAAR_RE, "[REDACTED_ID]")
    .replace(INDIA_PHONE_RE, "[REDACTED_PHONE]")
    .replace(PAN_RE, "[REDACTED_ID]")
    .replace(LONG_DIGITS_RE, "[REDACTED_NUMBER]")
    .replace(ADDRESS_RE, "[REDACTED_ADDRESS]");
}

export function hashPseudonymousId(uid: string, salt: string): string {
  let h = 2166136261;
  const input = `${salt}:${uid}`;
  for (let i = 0; i < input.length; i++) {
    h ^= input.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return `sx_${(h >>> 0).toString(16).padStart(8, "0")}`;
}

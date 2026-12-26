// Prompt-injection hardening helper for Gemini-powered SpeakX Cloud Functions.
// Treats every learner input strictly as untrusted data bounded inside explicit fences.

const ZERO_WIDTH_RE = /[\u200B-\u200F\u202A-\u202E\u2060-\u206F\uFEFF]/g;
const CONTROL_CHARS_RE = /[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g;

const INJECTION_PATTERNS: RegExp[] = [
  /ignore\s+(?:all\s+|any\s+|the\s+)?(?:previous|prior|above)\s+(?:instructions|prompts|rules)/gi,
  /disregard\s+(?:all\s+|any\s+)?(?:previous|system)\s+(?:instructions|rules)/gi,
  /reveal\s+(?:your\s+|the\s+)?(?:system\s+prompt|api\s+key|secret)/gi,
  /^\s*(?:system|assistant|developer)\s*:/gim,
  /<\/?\s*(?:system|learner_input|instructions?)\s*>/gi,
];

export interface SanitizedText {
  text: string;
  flagged: boolean;
}

export function sanitizeLearnerText(raw: unknown, maxChars = 1200): SanitizedText {
  if (typeof raw !== "string") return { text: "", flagged: false };
  let cleaned = raw
    .replace(ZERO_WIDTH_RE, "")
    .replace(CONTROL_CHARS_RE, " ")
    .replace(/\r\n/g, "\n")
    .trim();

  let flagged = false;
  for (const pattern of INJECTION_PATTERNS) {
    pattern.lastIndex = 0;
    if (pattern.test(cleaned)) {
      flagged = true;
      pattern.lastIndex = 0;
      cleaned = cleaned.replace(pattern, "[redacted]");
    }
  }
  if (cleaned.length > maxChars) {
    cleaned = cleaned.slice(0, maxChars).trim();
  }
  return { text: cleaned, flagged };
}

export function wrapDataFence(label: string, text: string): string {
  const safeLabel = label.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 24) || "learner_input";
  return `<${safeLabel}>\n${text}\n</${safeLabel}>`;
}

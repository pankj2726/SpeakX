/**
 * Strict Section 10.4 analytics event taxonomy and PII guard.
 * Zero unapproved events, zero raw scores/prices, zero free text, and zero minor analytics.
 */

export const ALLOWED_EVENTS: Record<string, readonly string[]> = {
  session_started: ["session_type", "length_bucket", "tone_persona", "accent_target"],
  session_completed: ["session_type", "duration_bucket", "intelligibility_band"],
  session_abandoned: ["session_type", "stage", "reason_code"],
  lesson_completed: ["register", "level", "lesson_version"],
  game_completed: ["game_id", "rounds", "accuracy_band"],
  daily_plan_completed: ["tasks_done", "tasks_total"],
  voice_latency_sampled: ["stage", "p50_ms_bucket"],
  paywall_viewed: ["placement", "plan_shown"],
  purchase_completed: ["plan_id", "price_band"],
};

const PII_PATTERNS: readonly RegExp[] = [
  /[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/,
  /(?:\+91[\s-]?)?[6-9]\d{9}\b/,
  /\b\d{4}[\s-]?\d{4}[\s-]?\d{4}\b/, // Aadhaar-like 12 digits
  /\b[A-Z]{5}\d{4}[A-Z]\b/i, // PAN-like
  /\b(?:\d[ -]*?){13,19}\b/, // Payment card-like
];

export interface AnalyticsEventInput {
  name: string;
  params: Record<string, string | number | boolean>;
  analyticsOptIn: boolean;
  isMinor: boolean;
}

export interface TaxonomyValidationResult {
  allowed: boolean;
  reason?: string;
  sanitized?: {
    name: string;
    params: Record<string, string | number>;
  };
}

export function containsSensitivePii(value: string): boolean {
  return PII_PATTERNS.some((re) => re.test(value));
}

export function validateTelemetryEvent(input: AnalyticsEventInput): TaxonomyValidationResult {
  if (input.isMinor || !input.analyticsOptIn) {
    return { allowed: false, reason: "consent_or_minor_blocked" };
  }
  const allowedKeys = ALLOWED_EVENTS[input.name];
  if (!allowedKeys) {
    return { allowed: false, reason: `unapproved_event:${input.name}` };
  }

  const sanitizedParams: Record<string, string | number> = {};
  for (const [k, rawVal] of Object.entries(input.params ?? {})) {
    if (!allowedKeys.includes(k)) {
      return { allowed: false, reason: `unapproved_param:${k}` };
    }
    if (typeof rawVal === "string") {
      if (rawVal.length > 64 || containsSensitivePii(rawVal)) {
        return { allowed: false, reason: `disallowed_value_or_pii:${k}` };
      }
      sanitizedParams[k] = rawVal.slice(0, 64);
    } else if (typeof rawVal === "number" && Number.isFinite(rawVal)) {
      sanitizedParams[k] = rawVal;
    } else {
      sanitizedParams[k] = String(rawVal).slice(0, 32);
    }
  }

  return {
    allowed: true,
    sanitized: { name: input.name, params: sanitizedParams },
  };
}

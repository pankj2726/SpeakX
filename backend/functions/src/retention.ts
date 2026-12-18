/**
 * Section 8.3 and 10.5 retention calculators.
 */

export const RETENTION_DAYS = {
  learnerAudio: 30,
  devTranscriptsAndAudio: 30,
  devBigQueryAnalytics: 90,
  productionTranscripts: 365,
} as const;

const MS_PER_DAY = 24 * 60 * 60 * 1000;

export function isExpired(createdAtEpochMs: number, nowEpochMs: number, retentionDays: number): boolean {
  if (!Number.isFinite(createdAtEpochMs) || !Number.isFinite(nowEpochMs)) return false;
  return nowEpochMs - createdAtEpochMs >= retentionDays * MS_PER_DAY;
}

export function cutoffEpochMs(nowEpochMs: number, retentionDays: number): number {
  return nowEpochMs - retentionDays * MS_PER_DAY;
}

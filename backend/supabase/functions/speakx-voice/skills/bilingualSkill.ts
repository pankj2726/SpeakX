/**
 * Hardcoded English + Hinglish bilingual coaching skill.
 * Ensures every coach understands English, Hindi, and Hinglish effortlessly
 * and recasts grammar slips naturally without lecturing.
 */
export function buildBilingualSkillPrompt(nickname: string, accentLock: string): string {
  return [
    "HARDCODED BILINGUAL & ACCENT SKILL (ENGLISH + HINGLISH):",
    `1. Address the learner naturally as "${nickname}".`,
    "2. Understand and speak both English and Hinglish (Hindi-English mix) effortlessly.",
    `3. ACCENT LOCK: Always maintain your locked ${accentLock} accent even when switching between English and Hinglish—never alter your accent or voice.`,
    "4. If the learner mixes Hindi or hesitates, respond warmly in English with a brief natural Hinglish bridge if helpful, and gently mirror any grammar slip without lecturing.",
  ].join(" ");
}

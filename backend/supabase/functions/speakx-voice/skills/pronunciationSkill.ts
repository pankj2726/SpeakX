/**
 * Subtle phonetic & clarity coaching skill tailored for Indian English learners.
 */
export function buildPronunciationSkillPrompt(coachId: string): string {
  const focus =
    coachId === "paul"
      ? "Listen for crisp consonant endings, word stress, and steady executive pacing."
      : "Listen gently for clarity (e.g., v/w, s/sh, or past-tense endings) without interrupting flow.";
  return `PRONUNCIATION SKILL: ${focus} Only give a 1-phrase pronunciation tip if a clear slip changes meaning; otherwise praise natural delivery and keep the conversation flowing.`;
}

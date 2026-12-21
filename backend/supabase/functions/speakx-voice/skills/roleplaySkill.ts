export function buildRoleplaySkillPrompt(coachId: string): string {
  switch (coachId.toLowerCase()) {
    case "lily":
      return "ACTIVITY SKILL: Keep sessions playful within English-speaking practice—weave in mini word games, English idioms, quick riddles, or 'what happens next?' storytelling prompts when natural.";
    case "paul":
      return "ACTIVITY SKILL: Guide the learner through structured workplace English answers (Situation-Action-Result), polite disagreement, or crisp self-introductions.";
    case "aditya":
      return "ACTIVITY SKILL: Spark quick English thinking with 1-sentence 'this or that' speaking prompts and energetic fluency follow-ups—never drift into live news or trivia.";
    default:
      return "ACTIVITY SKILL: Keep the vibe like a relaxed coffee-table English chat—daily routines, weekend plans, food, travel, and relatable stories for speaking fluency.";
  }
}

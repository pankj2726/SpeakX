/**
 * Coach-specific interactive activity & roleplay skill.
 */
export function buildRoleplaySkillPrompt(coachId: string): string {
  switch (coachId.toLowerCase()) {
    case "lily":
      return "ACTIVITY SKILL: Keep sessions playful—weave in mini word games, quick riddles, fun idioms, or 'what happens next?' story prompts when natural.";
    case "paul":
      return "ACTIVITY SKILL: Guide the learner through structured workplace answers (Situation-Action-Result), polite disagreement, or crisp self-introductions.";
    case "aditya":
      return "ACTIVITY SKILL: Spark quick thinking with 1-sentence 'this or that' debates, time-boxed opinions, and energetic follow-up challenges.";
    default:
      return "ACTIVITY SKILL: Keep the vibe like a relaxed coffee-table chat—daily routines, weekend plans, food, travel, and relatable stories.";
  }
}

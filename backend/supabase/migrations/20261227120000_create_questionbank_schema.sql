-- SpeakX v3.7.0 QuestionBank & Study Curriculum schema (applied live on amtbsftmjctxyrwbcefx)
-- Strict RLS: public read-only curriculum + approved questions; session & history tables are service_role only.

CREATE TABLE IF NOT EXISTS public.curriculum_chapters (
  id text PRIMARY KEY,
  sort_order integer NOT NULL,
  cefr_level text NOT NULL DEFAULT 'A1',
  title text NOT NULL,
  description text NOT NULL DEFAULT '',
  goal_tags text[] NOT NULL DEFAULT ARRAY[]::text[],
  color_token text NOT NULL DEFAULT 'butter',
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.curriculum_lessons (
  id text PRIMARY KEY,
  chapter_id text NOT NULL REFERENCES public.curriculum_chapters(id) ON DELETE CASCADE,
  sort_order integer NOT NULL,
  title text NOT NULL,
  minutes integer NOT NULL DEFAULT 5,
  summary text NOT NULL DEFAULT '',
  topic text NOT NULL DEFAULT '',
  objectives jsonb NOT NULL DEFAULT '[]'::jsonb,
  key_points jsonb NOT NULL DEFAULT '[]'::jsonb,
  examples jsonb NOT NULL DEFAULT '[]'::jsonb,
  hindi_tip text NOT NULL DEFAULT '',
  speak_prompt text NOT NULL DEFAULT '',
  study_notes jsonb NOT NULL DEFAULT '{}'::jsonb,
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.question_bank (
  id text PRIMARY KEY,
  chapter_id text NOT NULL,
  lesson_id text NOT NULL,
  quiz_id text NOT NULL,
  type text NOT NULL CHECK (type IN (
    'multiple_choice','fill_in_the_blank','match_pairs','reorder_words',
    'hindi_to_english','english_to_hindi','listening_tts','idiom_in_context','error_correction'
  )),
  prompt text NOT NULL,
  options jsonb NOT NULL DEFAULT '[]'::jsonb,
  correct_answer text NOT NULL DEFAULT '',
  tokens jsonb NOT NULL DEFAULT '[]'::jsonb,
  pairs jsonb NOT NULL DEFAULT '[]'::jsonb,
  spoken_text text NOT NULL DEFAULT '',
  explanation_en text NOT NULL DEFAULT '',
  explanation_hi text NOT NULL DEFAULT '',
  difficulty text NOT NULL DEFAULT 'A1',
  tags text[] NOT NULL DEFAULT ARRAY[]::text[],
  source text NOT NULL DEFAULT 'SpeakX Original',
  licence text NOT NULL DEFAULT 'CC BY-SA 4.0',
  review_status text NOT NULL DEFAULT 'approved' CHECK (review_status IN ('draft','reviewed','approved')),
  batch_id text NOT NULL DEFAULT '',
  random_bucket double precision NOT NULL DEFAULT random(),
  updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_question_bank_chapter ON public.question_bank (chapter_id);
CREATE INDEX IF NOT EXISTS idx_question_bank_lesson ON public.question_bank (lesson_id);
CREATE INDEX IF NOT EXISTS idx_question_bank_quiz ON public.question_bank (quiz_id);
CREATE INDEX IF NOT EXISTS idx_question_bank_type ON public.question_bank (type);
CREATE INDEX IF NOT EXISTS idx_question_bank_random ON public.question_bank (review_status, random_bucket);

CREATE TABLE IF NOT EXISTS public.quiz_sessions (
  quiz_session_id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  client_uid text NOT NULL,
  quiz_id text NOT NULL,
  chapter_id text,
  lesson_id text,
  question_ids text[] NOT NULL DEFAULT ARRAY[]::text[],
  score integer NOT NULL DEFAULT 0,
  total integer NOT NULL DEFAULT 0,
  completed_at timestamptz,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_quiz_sessions_client ON public.quiz_sessions (client_uid, created_at DESC);

CREATE TABLE IF NOT EXISTS public.user_question_history (
  client_uid text NOT NULL,
  question_id text NOT NULL REFERENCES public.question_bank(id) ON DELETE CASCADE,
  seen_count integer NOT NULL DEFAULT 0,
  correct_count integer NOT NULL DEFAULT 0,
  wrong_count integer NOT NULL DEFAULT 0,
  last_result boolean,
  last_seen_at timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (client_uid, question_id)
);

CREATE INDEX IF NOT EXISTS idx_user_question_history_seen ON public.user_question_history (client_uid, last_seen_at ASC);

ALTER TABLE public.curriculum_chapters ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.curriculum_lessons ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.question_bank ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.quiz_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_question_history ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON public.quiz_sessions FROM PUBLIC, anon, authenticated;
REVOKE ALL ON public.user_question_history FROM PUBLIC, anon, authenticated;

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='public' AND tablename='curriculum_chapters' AND policyname='curriculum_chapters_public_read') THEN
    CREATE POLICY curriculum_chapters_public_read ON public.curriculum_chapters FOR SELECT TO anon, authenticated USING (true);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='public' AND tablename='curriculum_lessons' AND policyname='curriculum_lessons_public_read') THEN
    CREATE POLICY curriculum_lessons_public_read ON public.curriculum_lessons FOR SELECT TO anon, authenticated USING (true);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='public' AND tablename='question_bank' AND policyname='question_bank_approved_read') THEN
    CREATE POLICY question_bank_approved_read ON public.question_bank FOR SELECT TO anon, authenticated USING (review_status = 'approved');
  END IF;
END $$;

-- Anti-repeat fresh question selector: unseen -> previously wrong -> oldest seen, randomized within tier.
CREATE OR REPLACE FUNCTION public.pick_fresh_questions(
  p_client_uid text,
  p_chapter_id text,
  p_lesson_id text,
  p_quiz_id text,
  p_types text[],
  p_exclude_ids text[],
  p_limit integer DEFAULT 9
)
RETURNS TABLE (
  id text,
  chapter_id text,
  lesson_id text,
  quiz_id text,
  type text,
  prompt text,
  options jsonb,
  correct_answer text,
  tokens jsonb,
  pairs jsonb,
  spoken_text text,
  explanation_en text,
  explanation_hi text,
  difficulty text,
  batch_id text,
  is_unseen boolean
)
LANGUAGE sql
SECURITY INVOKER
SET search_path = public
AS $$
  WITH base AS (
    SELECT
      q.*,
      h.seen_count,
      h.last_result,
      h.last_seen_at,
      (h.question_id IS NULL) AS is_unseen
    FROM public.question_bank q
    LEFT JOIN public.user_question_history h
      ON p_client_uid IS NOT NULL
      AND h.client_uid = p_client_uid
      AND h.question_id = q.id
    WHERE q.review_status = 'approved'
      AND (p_chapter_id IS NULL OR q.chapter_id = p_chapter_id)
      AND (p_lesson_id IS NULL OR q.lesson_id = p_lesson_id)
      AND (p_quiz_id IS NULL OR q.quiz_id = p_quiz_id)
      AND (p_types IS NULL OR cardinality(p_types) = 0 OR q.type = ANY(p_types))
      AND (p_exclude_ids IS NULL OR cardinality(p_exclude_ids) = 0 OR NOT (q.id = ANY(p_exclude_ids)))
  )
  SELECT
    b.id, b.chapter_id, b.lesson_id, b.quiz_id, b.type, b.prompt,
    b.options, b.correct_answer, b.tokens, b.pairs, b.spoken_text,
    b.explanation_en, b.explanation_hi, b.difficulty, b.batch_id, b.is_unseen
  FROM base b
  ORDER BY
    CASE
      WHEN b.is_unseen THEN 0
      WHEN b.last_result = false THEN 1
      ELSE 2
    END ASC,
    b.last_seen_at ASC NULLS FIRST,
    random()
  LIMIT LEAST(GREATEST(COALESCE(p_limit, 9), 1), 50);
$$;

REVOKE ALL ON FUNCTION public.pick_fresh_questions(text, text, text, text, text[], text[], integer) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.pick_fresh_questions(text, text, text, text, text[], text[], integer) TO service_role;

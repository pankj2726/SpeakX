-- Atomic per-user question history increment RPC (eliminates JS read-modify-write races)
-- Backward-compatible: adds function only; does not modify or drop existing rows.

CREATE OR REPLACE FUNCTION public.increment_question_history(
  p_client_uid text,
  p_results jsonb
)
RETURNS integer
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
  v_item jsonb;
  v_qid text;
  v_correct boolean;
  v_count integer := 0;
BEGIN
  IF p_client_uid IS NULL OR length(p_client_uid) = 0 OR length(p_client_uid) > 128 THEN
    RAISE EXCEPTION 'Invalid client uid';
  END IF;
  IF p_results IS NULL OR jsonb_typeof(p_results) <> 'array' THEN
    RETURN 0;
  END IF;

  FOR v_item IN SELECT value FROM jsonb_array_elements(p_results) LIMIT 50 LOOP
    v_qid := trim(coalesce(v_item->>'questionId', ''));
    IF v_qid = '' OR length(v_qid) > 128 OR v_qid !~ '^[A-Za-z0-9_.:-]+$' THEN
      CONTINUE;
    END IF;
    v_correct := coalesce((v_item->>'correct')::boolean, false);

    INSERT INTO public.user_question_history (
      client_uid, question_id, seen_count, correct_count, wrong_count, last_result, last_seen_at
    )
    VALUES (
      p_client_uid,
      v_qid,
      1,
      CASE WHEN v_correct THEN 1 ELSE 0 END,
      CASE WHEN v_correct THEN 0 ELSE 1 END,
      v_correct,
      now()
    )
    ON CONFLICT (client_uid, question_id) DO UPDATE SET
      seen_count = public.user_question_history.seen_count + 1,
      correct_count = public.user_question_history.correct_count + CASE WHEN v_correct THEN 1 ELSE 0 END,
      wrong_count = public.user_question_history.wrong_count + CASE WHEN v_correct THEN 0 ELSE 1 END,
      last_result = v_correct,
      last_seen_at = now();

    v_count := v_count + 1;
  END LOOP;

  RETURN v_count;
END;
$$;

REVOKE ALL ON FUNCTION public.increment_question_history(text, jsonb) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.increment_question_history(text, jsonb) TO service_role;

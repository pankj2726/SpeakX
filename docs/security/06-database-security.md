# 06 - Database Security

Firestore rules unchanged (5-field owner-only). Added `20261228000000_atomic_quiz_history.sql` with locked `search_path` and `REVOKE ALL FROM PUBLIC, anon, authenticated`. Follow-up: migrate `public.app_secrets` to Supabase Vault.

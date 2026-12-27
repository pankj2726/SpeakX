-- SpeakX v3.4.0 Hardening & Per-User Voice Quotas Migration
-- Safe to run on an existing project: uses CREATE TABLE/INDEX IF NOT EXISTS.
-- Security rules:
--   1. Every table enables RLS and revokes access from public, anon, and authenticated (service-role only).
--   2. consume_voice_quota uses SECURITY INVOKER (no SECURITY DEFINER bypass), pinned search_path,
--      and EXECUTE granted exclusively to service_role.

-- 1. Track previously untracked voice backend tables
create table if not exists public.app_secrets (
  id text primary key,
  api_key text not null,
  updated_at timestamptz not null default now()
);

create table if not exists public.user_voice_accounts (
  client_uid text primary key,
  connection_token text not null,
  is_guest boolean not null default false,
  preferred_voice text not null default 'kore',
  updated_at timestamptz not null default now()
);

create table if not exists public.coach_memories (
  client_uid text not null,
  coach_id text not null,
  memory_summary text not null default '',
  turn_count integer not null default 0,
  updated_at timestamptz not null default now(),
  primary key (client_uid, coach_id)
);

create table if not exists public.coach_turns (
  id bigserial primary key,
  client_uid text not null,
  coach_id text not null,
  speaker text not null check (speaker in ('USER', 'TUTOR')),
  content text not null,
  mood text not null default 'smile',
  created_at timestamptz not null default now()
);

create index if not exists idx_coach_turns_lookup
  on public.coach_turns (client_uid, coach_id, created_at desc);

-- 2. Per-user daily voice quota ledger (zero-abuse guardrails for free & paid tiers)
create table if not exists public.user_voice_quotas (
  client_uid text not null,
  usage_date date not null default ((now() at time zone 'utc')::date),
  kind text not null check (kind in ('live_token', 'tts', 'live_turn', 'start_session')),
  used_count integer not null default 0 check (used_count >= 0),
  updated_at timestamptz not null default now(),
  primary key (client_uid, usage_date, kind)
);

create index if not exists idx_user_voice_quotas_date
  on public.user_voice_quotas (usage_date);

-- 3. Strict RLS + revoke client access on all 5 tables (Edge Functions access via service_role only)
alter table public.app_secrets enable row level security;
alter table public.user_voice_accounts enable row level security;
alter table public.coach_memories enable row level security;
alter table public.coach_turns enable row level security;
alter table public.user_voice_quotas enable row level security;

revoke all on table public.app_secrets from public, anon, authenticated;
revoke all on table public.user_voice_accounts from public, anon, authenticated;
revoke all on table public.coach_memories from public, anon, authenticated;
revoke all on table public.coach_turns from public, anon, authenticated;
revoke all on table public.user_voice_quotas from public, anon, authenticated;

revoke all on sequence public.coach_turns_id_seq from public, anon, authenticated;

-- 4. Atomic quota consumer (no race conditions, SECURITY INVOKER, service_role only)
create or replace function public.consume_voice_quota(
  p_client_uid text,
  p_kind text,
  p_daily_limit integer
)
returns table (allowed boolean, used_count integer, daily_limit integer)
language plpgsql
security invoker
set search_path = public, pg_temp
as $$
declare
  v_today date := (now() at time zone 'utc')::date;
  v_next integer;
  v_current integer;
begin
  if p_client_uid is null or length(btrim(p_client_uid)) = 0 then
    return query select false, 0, coalesce(p_daily_limit, 0);
    return;
  end if;
  if p_kind not in ('live_token', 'tts', 'live_turn', 'start_session') then
    raise exception 'Invalid quota kind: %', p_kind;
  end if;
  if coalesce(p_daily_limit, 0) <= 0 then
    return query select false, 0, 0;
    return;
  end if;

  insert into public.user_voice_quotas as q (client_uid, usage_date, kind, used_count, updated_at)
  values (p_client_uid, v_today, p_kind, 1, now())
  on conflict (client_uid, usage_date, kind) do update
    set used_count = q.used_count + 1,
        updated_at = now()
    where q.used_count < p_daily_limit
  returning q.used_count into v_next;

  if v_next is not null then
    return query select true, v_next, p_daily_limit;
  else
    select q.used_count into v_current
    from public.user_voice_quotas q
    where q.client_uid = p_client_uid
      and q.usage_date = v_today
      and q.kind = p_kind;
    return query select false, coalesce(v_current, p_daily_limit), p_daily_limit;
  end if;
end;
$$;

revoke execute on function public.consume_voice_quota(text, text, integer) from public, anon, authenticated;
grant execute on function public.consume_voice_quota(text, text, integer) to service_role;

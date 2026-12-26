-- SpeakX Seamless Unbounded Library Schema (v2.1.0, Supabase Free-Tier Optimized)
-- Supports 5 categories: words | idioms | slangs | unique_terms | phrases
-- Deterministic key: stable_id (<cat3>:<slug>:<hash8>) preserving SM-2 schedules.
-- Strict RLS: public SELECT only returns is_published = true AND review_status = 'approved'.

create extension if not exists pg_trgm with schema extensions;

create schema if not exists library_internal;
revoke all on schema library_internal from public, anon, authenticated;

create table if not exists public.library_sources (
  id smallserial primary key,
  slug text not null unique,
  display_name text not null,
  license_spdx text not null,
  license_url text not null,
  base_url text not null,
  is_active boolean not null default true
);

create table if not exists public.library_entries (
  id uuid primary key default gen_random_uuid(),
  stable_id text not null unique,
  category text not null check (category in ('words', 'idioms', 'slangs', 'unique_terms', 'phrases')),
  headword text not null,
  headword_norm text generated always as (lower(btrim(headword))) stored,
  phonetic_ipa text,
  audio_url text,
  part_of_speech text,
  cefr_level text check (cefr_level in ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
  register text check (register in ('formal', 'neutral', 'casual', 'slang', 'literary', 'indian_english')),
  short_gloss text not null,
  hi_translation text,
  hinglish_explanation text,
  example_en text,
  example_hi text,
  tags text[] not null default '{}',
  attributions jsonb not null default '[]'::jsonb,
  safety_tier text not null default 'all_ages' check (safety_tier in ('all_ages', 'teen_13_plus', 'blocked')),
  review_status text not null default 'draft' check (review_status in ('draft', 'auto_filtered', 'approved', 'rejected')),
  is_published boolean not null default false,
  popularity_score real not null default 0,
  random_bucket double precision not null default random(),
  content_hash text not null,
  updated_at timestamptz not null default now(),
  search_tsv tsvector generated always as (
    setweight(to_tsvector('english', coalesce(headword, '')), 'A') ||
    setweight(to_tsvector('english', coalesce(short_gloss, '')), 'B') ||
    setweight(to_tsvector('english', coalesce(hinglish_explanation, '')), 'C')
  ) stored
);

create table if not exists library_internal.federation_cache (
  cache_key text primary key,
  category text not null,
  payload jsonb not null,
  expires_at timestamptz not null
);

-- Free-tier friendly indexes (NO full senses jsonb inside GIN)
create index if not exists idx_lib_entries_fts on public.library_entries using gin (search_tsv) where is_published and review_status = 'approved';
create index if not exists idx_lib_entries_trgm on public.library_entries using gin (headword_norm extensions.gin_trgm_ops) where is_published and review_status = 'approved';
create index if not exists idx_lib_entries_pop on public.library_entries (category, popularity_score desc, stable_id asc) where is_published and review_status = 'approved';
create index if not exists idx_lib_entries_cefr on public.library_entries (category, cefr_level, popularity_score desc, stable_id asc) where is_published and review_status = 'approved';
create index if not exists idx_lib_entries_random on public.library_entries (category, random_bucket) where is_published and review_status = 'approved';

alter table public.library_sources enable row level security;
alter table public.library_entries enable row level security;

create policy library_sources_read on public.library_sources
  for select to anon, authenticated
  using (is_active = true);

create policy library_entries_read_approved on public.library_entries
  for select to anon, authenticated
  using (is_published = true and review_status = 'approved' and safety_tier <> 'blocked');

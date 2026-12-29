-- =============================================================================
-- ClassTrack — Smart College Academic Tracker
-- Tagline: Every Class. Every Task. Nothing Missed.
-- Migration: Step 1 Core Schema + Strict Row-Level Security (RLS)
-- =============================================================================

create extension if not exists "pgcrypto";

-- -----------------------------------------------------------------------------
-- Utility trigger: keep updated_at fresh on every row update
-- -----------------------------------------------------------------------------
create or replace function public.handle_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = timezone('utc', now());
  return new;
end;
$$;

-- -----------------------------------------------------------------------------
-- 1. profiles
-- -----------------------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null unique references auth.users (id) on delete cascade,
  full_name text not null default '',
  college_name text default '',
  department text default '',
  semester_label text default 'Semester 1',
  roll_number text default '',
  avatar_url text default '',
  target_attendance_pct numeric(5, 2) not null default 75.00
    check (target_attendance_pct >= 0 and target_attendance_pct <= 100),
  theme_mode text not null default 'system'
    check (theme_mode in ('light', 'dark', 'system')),
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 2. timetables
-- -----------------------------------------------------------------------------
create table if not exists public.timetables (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  name text not null,
  semester_label text not null default 'Current Semester',
  start_date date,
  end_date date,
  is_active boolean not null default true,
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_timetables_user_id on public.timetables (user_id);

create trigger trg_timetables_updated_at
  before update on public.timetables
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 3. subjects
-- -----------------------------------------------------------------------------
create table if not exists public.subjects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  timetable_id uuid references public.timetables (id) on delete set null,
  code text not null,
  name text not null,
  instructor text default '',
  room_default text default '',
  credits numeric(3, 1) not null default 3.0 check (credits >= 0),
  subject_type text not null default 'lecture'
    check (subject_type in ('lecture', 'lab', 'tutorial', 'seminar')),
  color_hex text not null default '#2563EB',
  target_attendance_pct numeric(5, 2) not null default 75.00
    check (target_attendance_pct >= 0 and target_attendance_pct <= 100),
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now()),
  unique (user_id, code)
);

create index if not exists idx_subjects_user_id on public.subjects (user_id);

create trigger trg_subjects_updated_at
  before update on public.subjects
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 4. class_periods
-- -----------------------------------------------------------------------------
create table if not exists public.class_periods (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  timetable_id uuid not null references public.timetables (id) on delete cascade,
  subject_id uuid not null references public.subjects (id) on delete cascade,
  day_of_week smallint not null check (day_of_week between 1 and 7), -- 1=Mon .. 7=Sun
  start_time time not null,
  end_time time not null,
  room text default '',
  period_type text not null default 'lecture'
    check (period_type in ('lecture', 'lab', 'tutorial', 'seminar')),
  notes text default '',
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now()),
  check (end_time > start_time)
);

create index if not exists idx_class_periods_user_day
  on public.class_periods (user_id, day_of_week, start_time);

create trigger trg_class_periods_updated_at
  before update on public.class_periods
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 5. attendance_logs
-- -----------------------------------------------------------------------------
create table if not exists public.attendance_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  subject_id uuid not null references public.subjects (id) on delete cascade,
  class_period_id uuid references public.class_periods (id) on delete set null,
  session_date date not null,
  status text not null check (status in ('present', 'absent', 'late', 'excused', 'cancelled')),
  note text default '',
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_attendance_logs_user_subject_date
  on public.attendance_logs (user_id, subject_id, session_date desc);

create trigger trg_attendance_logs_updated_at
  before update on public.attendance_logs
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 6. assignments
-- -----------------------------------------------------------------------------
create table if not exists public.assignments (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  subject_id uuid references public.subjects (id) on delete set null,
  title text not null,
  description text default '',
  due_at timestamptz not null,
  priority text not null default 'medium'
    check (priority in ('low', 'medium', 'high', 'critical')),
  status text not null default 'pending'
    check (status in ('pending', 'in_progress', 'submitted', 'graded')),
  max_score numeric(6, 2),
  achieved_score numeric(6, 2),
  submission_url text default '',
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_assignments_user_due
  on public.assignments (user_id, due_at asc);

create trigger trg_assignments_updated_at
  before update on public.assignments
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 7. exams
-- -----------------------------------------------------------------------------
create table if not exists public.exams (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  subject_id uuid references public.subjects (id) on delete set null,
  title text not null,
  exam_type text not null default 'midterm'
    check (exam_type in ('quiz', 'midterm', 'final', 'practical', 'viva')),
  exam_date date not null,
  start_time time,
  duration_minutes integer check (duration_minutes is null or duration_minutes > 0),
  room text default '',
  seat_number text default '',
  syllabus_notes text default '',
  max_marks numeric(6, 2),
  marks_obtained numeric(6, 2),
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_exams_user_date on public.exams (user_id, exam_date asc);

create trigger trg_exams_updated_at
  before update on public.exams
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 8. lab_experiments
-- -----------------------------------------------------------------------------
create table if not exists public.lab_experiments (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  subject_id uuid references public.subjects (id) on delete set null,
  experiment_number integer not null check (experiment_number > 0),
  title text not null,
  objective text default '',
  performed_date date,
  submission_due_date date,
  status text not null default 'upcoming'
    check (status in ('upcoming', 'performed', 'record_written', 'submitted', 'signed')),
  viva_notes text default '',
  grade text default '',
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_lab_experiments_user_subject
  on public.lab_experiments (user_id, subject_id, experiment_number asc);

create trigger trg_lab_experiments_updated_at
  before update on public.lab_experiments
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 9. subject_files
-- -----------------------------------------------------------------------------
create table if not exists public.subject_files (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  subject_id uuid references public.subjects (id) on delete set null,
  title text not null,
  category text not null default 'notes'
    check (category in ('syllabus', 'notes', 'slides', 'past_paper', 'lab_manual', 'report', 'other')),
  file_name text not null,
  storage_path text not null,
  mime_type text default 'application/octet-stream',
  size_bytes bigint not null default 0 check (size_bytes >= 0),
  tags text[] not null default '{}',
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_subject_files_user_subject
  on public.subject_files (user_id, subject_id, created_at desc);

create trigger trg_subject_files_updated_at
  before update on public.subject_files
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 10. notifications
-- -----------------------------------------------------------------------------
create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  category text not null default 'system'
    check (category in ('class', 'attendance', 'assignment', 'exam', 'lab', 'system')),
  title text not null,
  body text not null default '',
  is_read boolean not null default false,
  action_route text default '',
  scheduled_for timestamptz,
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_notifications_user_read
  on public.notifications (user_id, is_read, created_at desc);

create trigger trg_notifications_updated_at
  before update on public.notifications
  for each row execute function public.handle_updated_at();

-- -----------------------------------------------------------------------------
-- 11. notification_preferences
-- -----------------------------------------------------------------------------
create table if not exists public.notification_preferences (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null unique references auth.users (id) on delete cascade,
  class_reminders_enabled boolean not null default true,
  class_reminder_minutes_before integer not null default 15
    check (class_reminder_minutes_before between 5 and 120),
  attendance_alerts_enabled boolean not null default true,
  attendance_alert_threshold_pct numeric(5, 2) not null default 75.00
    check (attendance_alert_threshold_pct between 0 and 100),
  assignment_reminders_enabled boolean not null default true,
  exam_countdown_alerts_enabled boolean not null default true,
  lab_record_alerts_enabled boolean not null default true,
  daily_digest_enabled boolean not null default false,
  daily_digest_time time not null default '07:30',
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create trigger trg_notification_preferences_updated_at
  before update on public.notification_preferences
  for each row execute function public.handle_updated_at();

-- =============================================================================
-- Auto-provision profile + notification preferences on new auth.users signup
-- =============================================================================
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (user_id, full_name)
  values (new.id, coalesce(new.raw_user_meta_data ->> 'full_name', split_part(new.email, '@', 1)))
  on conflict (user_id) do nothing;

  insert into public.notification_preferences (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- =============================================================================
-- Strict Row-Level Security (auth.uid() = user_id) on ALL 11 tables
-- =============================================================================
do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'profiles',
    'timetables',
    'subjects',
    'class_periods',
    'attendance_logs',
    'assignments',
    'exams',
    'lab_experiments',
    'subject_files',
    'notifications',
    'notification_preferences'
  ] loop
    execute format('alter table public.%I enable row level security;', tbl);

    execute format('drop policy if exists %I_select_own on public.%I;', tbl, tbl);
    execute format(
      'create policy %I_select_own on public.%I for select using (auth.uid() = user_id);',
      tbl, tbl
    );

    execute format('drop policy if exists %I_insert_own on public.%I;', tbl, tbl);
    execute format(
      'create policy %I_insert_own on public.%I for insert with check (auth.uid() = user_id);',
      tbl, tbl
    );

    execute format('drop policy if exists %I_update_own on public.%I;', tbl, tbl);
    execute format(
      'create policy %I_update_own on public.%I for update using (auth.uid() = user_id) with check (auth.uid() = user_id);',
      tbl, tbl
    );

    execute format('drop policy if exists %I_delete_own on public.%I;', tbl, tbl);
    execute format(
      'create policy %I_delete_own on public.%I for delete using (auth.uid() = user_id);',
      tbl, tbl
    );
  end loop;
end;
$$;

-- =============================================================================
-- Step 2: Batch / Section Timetable Sharing (share_code cloning)
-- =============================================================================
alter table public.timetables
  add column if not exists share_code text unique;

create table if not exists public.shared_timetables (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  share_code text not null unique,
  title text not null,
  section_label text default '',
  semester_label text default 'Spring 2026',
  payload_json jsonb not null,
  created_at timestamptz not null default timezone('utc', now()),
  updated_at timestamptz not null default timezone('utc', now())
);

create index if not exists idx_shared_timetables_code
  on public.shared_timetables (share_code);

create trigger trg_shared_timetables_updated_at
  before update on public.shared_timetables
  for each row execute function public.handle_updated_at();

alter table public.shared_timetables enable row level security;

drop policy if exists shared_timetables_read_authenticated on public.shared_timetables;
create policy shared_timetables_read_authenticated
  on public.shared_timetables for select
  using (auth.role() = 'authenticated');

drop policy if exists shared_timetables_insert_own on public.shared_timetables;
create policy shared_timetables_insert_own
  on public.shared_timetables for insert
  with check (auth.uid() = user_id);

drop policy if exists shared_timetables_update_own on public.shared_timetables;
create policy shared_timetables_update_own
  on public.shared_timetables for update
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists shared_timetables_delete_own on public.shared_timetables;
create policy shared_timetables_delete_own
  on public.shared_timetables for delete
  using (auth.uid() = user_id);

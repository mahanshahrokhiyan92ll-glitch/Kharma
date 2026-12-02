-- Kharma multi-tenant backend (Supabase PostgreSQL)
-- Apply in a NEW Supabase project. Do not run against an existing production DB without review.
create extension if not exists pgcrypto;

create table if not exists public.profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  phone text not null,
  display_name text not null default '',
  created_at timestamptz not null default now()
);

create table if not exists public.workspaces (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  owner_user_id uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);

create table if not exists public.workspace_members (
  workspace_id uuid not null references public.workspaces(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role text not null check (role in ('owner','admin','manager','viewer')),
  status text not null default 'active' check (status in ('pending','active','suspended')),
  created_at timestamptz not null default now(),
  primary key (workspace_id,user_id)
);

create table if not exists public.join_requests (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  phone text not null,
  display_name text not null default '',
  requested_workspace uuid references public.workspaces(id) on delete cascade,
  status text not null default 'pending' check (status in ('pending','approved','rejected')),
  reviewed_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  unique(user_id, requested_workspace)
);

create table if not exists public.products (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references public.workspaces(id) on delete cascade,
  name text not null,
  price_kg bigint not null default 0,
  cost_kg bigint not null default 0,
  price_box bigint not null default 0,
  cost_box bigint not null default 0,
  image_url text,
  updated_at timestamptz not null default now()
);
create table if not exists public.sales (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references public.workspaces(id) on delete cascade,
  product_name text not null,
  quantity numeric(14,3) not null,
  unit text not null check(unit in ('kg','box')),
  unit_price bigint not null,
  unit_cost bigint not null,
  created_at timestamptz not null default now()
);
create table if not exists public.expenses (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references public.workspaces(id) on delete cascade,
  title text not null,
  amount bigint not null,
  created_at timestamptz not null default now()
);
create table if not exists public.buyer_orders (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references public.workspaces(id) on delete cascade,
  buyer text not null,
  phone text not null default '',
  product_name text not null,
  quantity numeric(14,3) not null,
  unit text not null check(unit in ('kg','box')),
  unit_price bigint not null,
  paid bigint not null default 0,
  notes text not null default '',
  status text not null default 'ثبت‌شده',
  created_at timestamptz not null default now()
);
create table if not exists public.announcements (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references public.workspaces(id) on delete cascade,
  title text not null,
  body text not null default '',
  image_url text,
  published boolean not null default false,
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now()
);

create or replace function public.is_workspace_member(wid uuid)
returns boolean language sql stable security definer set search_path=public
as $$ select exists(select 1 from public.workspace_members m where m.workspace_id=wid and m.user_id=auth.uid() and m.status='active') $$;

create or replace function public.has_workspace_role(wid uuid, allowed text[])
returns boolean language sql stable security definer set search_path=public
as $$ select exists(select 1 from public.workspace_members m where m.workspace_id=wid and m.user_id=auth.uid() and m.status='active' and m.role=any(allowed)) $$;

alter table public.profiles enable row level security;
alter table public.workspaces enable row level security;
alter table public.workspace_members enable row level security;
alter table public.join_requests enable row level security;
alter table public.products enable row level security;
alter table public.sales enable row level security;
alter table public.expenses enable row level security;
alter table public.buyer_orders enable row level security;
alter table public.announcements enable row level security;

create policy "profile self read" on public.profiles for select to authenticated using(user_id=auth.uid());
create policy "profile self insert" on public.profiles for insert to authenticated with check(user_id=auth.uid());
create policy "profile self update" on public.profiles for update to authenticated using(user_id=auth.uid()) with check(user_id=auth.uid());

create policy "workspace members read" on public.workspaces for select to authenticated using(public.is_workspace_member(id));
create policy "owner create workspace" on public.workspaces for insert to authenticated with check(owner_user_id=auth.uid());
create policy "members read membership" on public.workspace_members for select to authenticated using(public.is_workspace_member(workspace_id));
create policy "admins manage members" on public.workspace_members for all to authenticated
using(public.has_workspace_role(workspace_id,array['owner','admin']))
with check(public.has_workspace_role(workspace_id,array['owner','admin']));

create policy "user create own request" on public.join_requests for insert to authenticated with check(user_id=auth.uid() and status='pending');
create policy "user read own request" on public.join_requests for select to authenticated using(user_id=auth.uid());
create policy "workspace admins review requests" on public.join_requests for all to authenticated
using(requested_workspace is not null and public.has_workspace_role(requested_workspace,array['owner','admin']))
with check(requested_workspace is not null and public.has_workspace_role(requested_workspace,array['owner','admin']));

create policy "members read products" on public.products for select to authenticated using(public.is_workspace_member(workspace_id));
create policy "managers write products" on public.products for all to authenticated using(public.has_workspace_role(workspace_id,array['owner','admin','manager'])) with check(public.has_workspace_role(workspace_id,array['owner','admin','manager']));
create policy "members read sales" on public.sales for select to authenticated using(public.is_workspace_member(workspace_id));
create policy "managers write sales" on public.sales for all to authenticated using(public.has_workspace_role(workspace_id,array['owner','admin','manager'])) with check(public.has_workspace_role(workspace_id,array['owner','admin','manager']));
create policy "members read expenses" on public.expenses for select to authenticated using(public.is_workspace_member(workspace_id));
create policy "admins manage expenses" on public.expenses for all to authenticated using(public.has_workspace_role(workspace_id,array['owner','admin'])) with check(public.has_workspace_role(workspace_id,array['owner','admin']));
create policy "members read orders" on public.buyer_orders for select to authenticated using(public.is_workspace_member(workspace_id));
create policy "managers write orders" on public.buyer_orders for all to authenticated using(public.has_workspace_role(workspace_id,array['owner','admin','manager'])) with check(public.has_workspace_role(workspace_id,array['owner','admin','manager']));
create policy "members read published announcements" on public.announcements for select to authenticated using(published or public.is_workspace_member(workspace_id));
create policy "admins manage announcements" on public.announcements for all to authenticated using(public.has_workspace_role(workspace_id,array['owner','admin'])) with check(public.has_workspace_role(workspace_id,array['owner','admin']));

-- IMPORTANT:
-- Enable Supabase Anonymous Sign-ins. The phone typed in the app is NOT verified by this.
-- A pending request must be reviewed by an owner/admin before a membership is inserted.
-- Do not put service_role keys in the Android app. Use only the anon/publishable key.
-- Bootstrap the first owner from a trusted server/admin console after creating their Auth user:
-- insert into public.profiles(user_id,phone,display_name) values ('AUTH-USER-UUID','PHONE','OWNER');
-- insert into public.workspaces(name,owner_user_id) values ('My business','AUTH-USER-UUID') returning id;
-- then insert workspace_members(workspace_id,user_id,role,status) values ('WORKSPACE-UUID','AUTH-USER-UUID','owner','active');

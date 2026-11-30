create table users (
  id           bigserial    primary key,
  email        varchar(254) not null unique,
  password_hash varchar(100) not null,
  created_at   timestamptz  not null default now()
);

create table projects (
  id             bigserial   primary key,
  user_id        bigint      not null references users(id) on delete cascade,
  name           varchar(100) not null,
  ecosystem      varchar(20) not null,
  last_scanned_at timestamptz
);

create table dependencies (
  id              bigserial    primary key,
  project_id      bigint       not null references projects(id) on delete cascade,
  name            varchar(200) not null,
  current_version varchar(100),
  latest_version  varchar(100),
  status          varchar(20)  not null,
  vulnerable      boolean      not null default false,
  vuln_ids        text,
  scanned_at      timestamptz  not null default now()
);

create index idx_dep_project on dependencies(project_id);

-- ShedLock table for distributed scheduler locking
create table shedlock (
  name       varchar(64)  not null,
  lock_until timestamptz  not null,
  locked_at  timestamptz  not null,
  locked_by  varchar(255) not null,
  primary key (name)
);

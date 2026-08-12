create table saved_places (
    id uuid primary key,
    profile_key varchar(120) not null,
    place_id uuid not null references places(id) on delete cascade,
    saved_at timestamp with time zone not null
);

create unique index saved_places_profile_place_unique on saved_places(profile_key, place_id);

create table trip_plans (
    id uuid primary key,
    profile_key varchar(120) not null,
    title varchar(200) not null,
    notes varchar(2000),
    created_at timestamp with time zone not null
);

create table trip_stops (
    id uuid primary key,
    plan_id uuid not null references trip_plans(id) on delete cascade,
    place_id uuid not null references places(id),
    stop_order integer not null,
    stay_minutes integer not null
);

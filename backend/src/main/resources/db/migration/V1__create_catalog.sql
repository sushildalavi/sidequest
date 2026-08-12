create table places (
    id uuid primary key,
    slug varchar(120) not null unique,
    name varchar(200) not null,
    category varchar(40) not null,
    description varchar(2000) not null,
    neighborhood varchar(120) not null,
    latitude numeric(10, 6) not null,
    longitude numeric(10, 6) not null,
    rating numeric(2, 1) not null,
    price_tier integer not null,
    open_now boolean not null,
    created_at timestamp with time zone not null
);

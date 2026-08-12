#!/usr/bin/env node
import { spawnSync } from 'node:child_process';
import { mkdirSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

const args = parseArgs(process.argv.slice(2));
const container = args.container ?? 'infra-postgres-1';
const database = args.database ?? 'sidequest';
const user = args.user ?? 'sidequest';
const size = Number(args.size ?? 100000);
const radiusMeters = Number(args.radiusMeters ?? 5000);
const west = Number(args.west ?? -122.53);
const south = Number(args.south ?? 37.70);
const east = Number(args.east ?? -122.35);
const north = Number(args.north ?? 37.83);
const centerLongitude = Number(args.longitude ?? -122.4194);
const centerLatitude = Number(args.latitude ?? 37.7749);
const outputDir = resolve(args.outputDir ?? 'benchmarks/results');
const tableName = args.table ?? 'places_benchmark';

mkdirSync(outputDir, { recursive: true });

const setupSql = buildSetupSql({ tableName, size });
runPsql(container, database, user, setupSql);

const radiusExplainBefore = explainRadiusQuery(container, database, user, tableName, centerLongitude, centerLatitude, radiusMeters);
const viewportExplainBefore = explainViewportQuery(container, database, user, tableName, west, south, east, north);

runPsql(container, database, user, buildIndexSql(tableName));

const radiusExplainAfter = explainRadiusQuery(container, database, user, tableName, centerLongitude, centerLatitude, radiusMeters);
const viewportExplainAfter = explainViewportQuery(container, database, user, tableName, west, south, east, north);

writeFileSync(resolve(outputDir, 'postgis-radius-before.json'), JSON.stringify(radiusExplainBefore, null, 2));
writeFileSync(resolve(outputDir, 'postgis-radius-after.json'), JSON.stringify(radiusExplainAfter, null, 2));
writeFileSync(resolve(outputDir, 'postgis-viewport-before.json'), JSON.stringify(viewportExplainBefore, null, 2));
writeFileSync(resolve(outputDir, 'postgis-viewport-after.json'), JSON.stringify(viewportExplainAfter, null, 2));

console.log(JSON.stringify({
  tableName,
  size,
  radiusMeters,
  viewport: { west, south, east, north },
  files: {
    radiusBefore: resolve(outputDir, 'postgis-radius-before.json'),
    radiusAfter: resolve(outputDir, 'postgis-radius-after.json'),
    viewportBefore: resolve(outputDir, 'postgis-viewport-before.json'),
    viewportAfter: resolve(outputDir, 'postgis-viewport-after.json')
  }
}, null, 2));

function buildSetupSql({ tableName, size }) {
  const syntheticCount = Math.max(0, size - 48);
  return `
create extension if not exists postgis;
drop table if exists ${tableName};
create table ${tableName} (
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
    created_at timestamp with time zone not null,
    location_geom geometry(Point, 4326) generated always as (st_setsrid(st_makepoint(longitude, latitude), 4326)) stored,
    location_geog geography(Point, 4326) generated always as (st_setsrid(st_makepoint(longitude, latitude), 4326)::geography) stored
);
insert into ${tableName} (id, slug, name, category, description, neighborhood, latitude, longitude, rating, price_tier, open_now, created_at)
select id, slug, name, category, description, neighborhood, latitude, longitude, rating, price_tier, open_now, created_at
from places
order by slug;
${syntheticCount > 0 ? `
insert into ${tableName} (id, slug, name, category, description, neighborhood, latitude, longitude, rating, price_tier, open_now, created_at)
select
    ('00000000-0000-0000-0000-' || lpad(to_hex(1000000 + i), 12, '0'))::uuid,
    format('benchmark-place-%06s', i),
    format('Benchmark Place %s', i),
    (array['CAFE','FOOD','PARK','MUSEUM','SHOPPING','NIGHTLIFE','OUTDOORS','WELLNESS'])[(i % 8) + 1],
    format('Synthetic benchmark place %s for spatial testing.', i),
    (array['Mission District','SoMa','Sunset','Richmond','Noe Valley','Embarcadero','Twin Peaks','South Beach','Civic Center','Nob Hill'])[(i % 10) + 1],
    round((37.700000 + ((i % 1000) / 1000.0) * 0.180000)::numeric, 6),
    round((-122.530000 + (((i * 37) % 1000) / 1000.0) * 0.180000)::numeric, 6),
    round((3.5 + ((i % 15) / 10.0))::numeric, 1),
    (i % 4) + 1,
    (i % 5) <> 0,
    timestamp '2026-08-12 12:00:00+00' - (i || ' minutes')::interval
from generate_series(1, ${syntheticCount}) as i;
` : ''}
`;
}

function buildIndexSql(tableName) {
  return `
create index if not exists ${tableName}_location_geom_gist on ${tableName} using gist (location_geom);
create index if not exists ${tableName}_location_geog_gist on ${tableName} using gist (location_geog);
`;
}

function explainRadiusQuery(container, database, user, tableName, longitude, latitude, radiusMeters) {
  const sql = `
explain (analyze, buffers, format json)
select p.*
from ${tableName} p
where st_dwithin(
    p.location_geog,
    st_setsrid(st_makepoint(${longitude}, ${latitude}), 4326)::geography,
    ${radiusMeters}
)
order by st_distance(
    p.location_geog,
    st_setsrid(st_makepoint(${longitude}, ${latitude}), 4326)::geography
) asc, p.rating desc
limit 20;
`;
  return readExplainJson(runPsql(container, database, user, sql));
}

function explainViewportQuery(container, database, user, tableName, west, south, east, north) {
  const sql = `
explain (analyze, buffers, format json)
select p.*
from ${tableName} p
where p.location_geom && st_makeenvelope(${west}, ${south}, ${east}, ${north}, 4326)
order by p.rating desc, p.created_at desc
limit 20;
`;
  return readExplainJson(runPsql(container, database, user, sql));
}

function readExplainJson(output) {
  const trimmed = output.trim();
  const jsonText = trimmed.slice(trimmed.indexOf('['));
  return JSON.parse(jsonText)[0];
}

function runPsql(container, database, user, sql) {
  const result = spawnSync('docker', ['exec', '-i', container, 'psql', '-v', 'ON_ERROR_STOP=1', '-U', user, '-d', database, '-P', 'format=unaligned', '-P', 'tuples_only=on', '-c', sql], {
    encoding: 'utf8',
    maxBuffer: 10_000_000,
  });
  if (result.status !== 0) {
    throw new Error(result.stderr || result.stdout || 'psql invocation failed');
  }
  return result.stdout;
}

function parseArgs(argv) {
  const parsed = {};
  for (let i = 0; i < argv.length; i += 1) {
    const token = argv[i];
    if (!token.startsWith('--')) {
      continue;
    }
    const [key, inlineValue] = token.slice(2).split('=');
    if (inlineValue !== undefined) {
      parsed[key] = inlineValue;
      continue;
    }
    const next = argv[i + 1];
    if (next && !next.startsWith('--')) {
      parsed[key] = next;
      i += 1;
    } else {
      parsed[key] = true;
    }
  }
  return parsed;
}

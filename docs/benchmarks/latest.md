# Latest benchmark report

This report is generated from the reproducible benchmark JSON files in `benchmarks/results/`.

## Methodology

- Same machine for every run: Apple M3, 16 GB RAM, macOS.
- HTTP benchmarks were run with `scripts/benchmarks/http-benchmark.mjs`.
- PostGIS dataset benchmarks were prepared with `scripts/benchmarks/postgis-benchmark.mjs`.
- Spatial benchmarks used PostgreSQL + PostGIS with a deterministic 100,000-place benchmark table named `places_benchmark`.
- The production catalog still contains the original 48 seeded places.
- Recommendation load tests used unique queries so cache effects do not hide the underlying search path.
- OpenAI paid-API load testing was not scaled beyond the small controlled samples below.

## Recommendation optimization

### Local recommendation path, same workload before/after the cache refactor

| Run | Requests | Concurrency | p50 | p95 | p99 | Throughput | Notes | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- | --- |
| Before caching | 100 | 10 | 9.15 ms | 62.66 ms | 64.28 ms | 536.48 rps | baseline | `benchmarks/results/recommendations-local.json` |
| Naive cache | 100 | 10 | 6.42 ms | 181.14 ms | 182.53 ms | 342.88 rps | tail regression from duplicate recomputation | `benchmarks/results/recommendations-local-optimized.json` |
| Single-flight cache fix | 100 | 10 | 3.51 ms | 49.37 ms | 51.76 ms | 1151.73 rps | corrected cache stampede behavior | `benchmarks/results/recommendations-cold.json` |

### Controlled cache-state samples

| Scenario | Requests | Concurrency | p50 | p95 | p99 | Throughput | Cache hit rate | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Cold cache | 100 | 10 | 3.51 ms | 49.37 ms | 51.76 ms | 1151.73 rps | 99% | `benchmarks/results/recommendations-cold.json` |
| Warm cache | 100 | 10 | 3.66 ms | 5.88 ms | 7.46 ms | 2509.20 rps | 100% | `benchmarks/results/recommendations-warm.json` |
| Unique queries | 100 | 10 | 7.76 ms | 47.84 ms | 53.71 ms | 718.40 rps | 0% | `benchmarks/results/recommendations-unique.json` |

### OpenAI-backed controlled samples

| Scenario | Requests | Concurrency | p50 | p95 | p99 | Throughput | Cache hit rate | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Cold cache | 20 | 1 | 1.25 ms | 2.79 ms | 2220.49 ms | 8.90 rps | 95% | `benchmarks/results/recommendations-openai-cold.json` |
| Warm cache | 20 | 1 | 1.02 ms | 1.41 ms | 1.90 ms | 911.56 rps | 100% | `benchmarks/results/recommendations-openai-warm.json` |
| Unique queries | 5 | 1 | 5.75 ms | 12.73 ms | 12.73 ms | 146.03 rps | 0% | `benchmarks/results/recommendations-openai-unique.json` |

The 5-request and 20-request OpenAI samples are useful as engineering evidence, but they are not strong enough to turn into broad p95 claims. The earlier 3-request OpenAI sample is explicitly not resume-safe for p95 improvement claims.

## PostGIS spatial retrieval

Benchmark table: `places_benchmark`

Dataset size: 100,000 rows total, built deterministically from the 48-place catalog plus 99,952 synthetic rows.

### EXPLAIN ANALYZE findings

#### Radius query

Query shape: `ST_DWithin(location_geog, ref_point, radius)` with GiST on `location_geog`

| State | Plan shape | Qualifying rows | Rows removed | Total time | File |
| --- | --- | ---: | ---: | ---: | --- |
| Before index | Parallel Seq Scan | 24,738 | 25,087 | 298.041 ms | `benchmarks/results/postgis-radius-before.json` |
| After GiST index | Index Scan on `places_benchmark_location_geog_gist` | 24,738 | 16,805 | 132.722 ms | `benchmarks/results/postgis-radius-after.json` |

#### Viewport query

Query shape: `location_geom && ST_MakeEnvelope(...)` with GiST on `location_geom`

| State | Plan shape | Qualifying rows | Rows removed | Total time | File |
| --- | --- | ---: | ---: | ---: | --- |
| Before index | Seq Scan | 72,347 | 27,653 | 30.434 ms | `benchmarks/results/postgis-viewport-before.json` |
| After GiST index | Bitmap Heap Scan + Bitmap Index Scan | 72,347 | n/a | 46.808 ms | `benchmarks/results/postgis-viewport-after.json` |

The radius query benefited materially from the GiST geography index. The viewport query did not improve at this wide bounding box; the index reduced heap work but the bitmap path added overhead.

### HTTP benchmark results on the same 100,000-row spatial dataset

#### Radius query

| State | Requests | Concurrency | p50 | p95 | p99 | Throughput | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Before index | 200 | 50 | 4522.75 ms | 7088.62 ms | 7697.89 ms | 9.20 rps | `benchmarks/results/postgis-radius-http-before.json` |
| After GiST index | 200 | 50 | 1856.57 ms | 2214.32 ms | 2497.40 ms | 25.69 rps | `benchmarks/results/postgis-radius-http-after.json` |

#### Viewport query

| State | Requests | Concurrency | p50 | p95 | p99 | Throughput | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Before index | 200 | 50 | 655.04 ms | 914.17 ms | 1084.70 ms | 66.86 rps | `benchmarks/results/postgis-viewport-http-before.json` |
| After GiST index | 200 | 50 | 703.37 ms | 930.37 ms | 1075.11 ms | 64.88 rps | `benchmarks/results/postgis-viewport-http-after.json` |

## Load tests

### Recommendation path, unique-query load

| Concurrency | Requests | p50 | p95 | p99 | Throughput | Error rate | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| 10 | 200 | 6.40 ms | 17.94 ms | 145.46 ms | 632.14 rps | 0% | `benchmarks/results/recommendations-load-c10.json` |
| 25 | 200 | 10.70 ms | 24.77 ms | 35.46 ms | 1621.52 rps | 0% | `benchmarks/results/recommendations-load-c25.json` |
| 50 | 200 | 18.65 ms | 82.73 ms | 103.74 ms | 1553.80 rps | 0% | `benchmarks/results/recommendations-load-c50.json` |
| 100 | 200 | 34.28 ms | 93.68 ms | 94.94 ms | 1732.00 rps | 0% | `benchmarks/results/recommendations-load-c100.json` |
| 150 | 200 | 43.32 ms | 80.56 ms | 84.06 ms | 1905.09 rps | 0% | `benchmarks/results/recommendations-load-c150.json` |
| 200 | 200 | 52.90 ms | 77.52 ms | 78.85 ms | 1906.93 rps | 0% | `benchmarks/results/recommendations-load-c200.json` |
| 300 | 300 | 102.78 ms | 112.66 ms | 114.34 ms | 2151.40 rps | 0% | `benchmarks/results/recommendations-load-c300.json` |
| 400 | 400 | 103.50 ms | 145.78 ms | 146.16 ms | 2214.68 rps | 0% | `benchmarks/results/recommendations-load-c400.json` |

Max stable tested concurrency on the recommendation path: 400 concurrent virtual users with 0% errors.
The latency knee is between 200 and 300 concurrency, where p50 roughly doubles and p95 starts rising more sharply.

### Spatial radius path on the 100,000-row benchmark table

| Concurrency | Requests | p50 | p95 | p99 | Throughput | Error rate | File |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| 10 | 100 | 325.38 ms | 630.51 ms | 756.48 ms | 26.91 rps | 0% | `benchmarks/results/postgis-radius-load-c10.json` |
| 25 | 100 | 782.02 ms | 1142.58 ms | 1269.34 ms | 28.25 rps | 0% | `benchmarks/results/postgis-radius-load-c25.json` |
| 50 | 100 | 1886.13 ms | 2432.79 ms | 2597.90 ms | 22.79 rps | 0% | `benchmarks/results/postgis-radius-load-c50.json` |
| 100 | 100 | 2833.55 ms | 4996.10 ms | 5165.84 ms | 19.12 rps | 0% | `benchmarks/results/postgis-radius-load-c100.json` |

Max stable tested concurrency on the spatial radius path: 100 concurrent virtual users with 0% errors.
The practical knee is between 25 and 50 concurrency on this workload.

## Plan creation

| Requests | Concurrency | p50 | p95 | p99 | Throughput | Status | File |
| --- | ---: | ---: | ---: | ---: | ---: | --- | --- |
| 50 | 5 | 11.31 ms | 107.55 ms | 116.91 ms | 215.71 rps | 201 Created | `benchmarks/results/plans-create.json` |

## Failure and fallback evidence

- `backend/src/test/java/com/sushildalavi/sidequest/RecommendationFailureApiTests.java` covers:
  - OpenAI timeout
  - OpenAI HTTP error
  - malformed OpenAI response
- Each failure mode returns a valid 200 response from the local recommendation fallback.
- The fallback path is also exercised under load in `benchmarks/results/recommendations-load-c400.json` with 0% errors at 400 concurrency.

# Resume evidence

This file only lists numerical claims that are backed by reproducible benchmark artifacts.

## Strong enough for resume use

| Claim | Supporting files | Why it is strong |
| --- | --- | --- |
| Fixed the local recommendation tail-latency regression caused by cache stampede behavior | `benchmarks/results/recommendations-local.json`, `benchmarks/results/recommendations-local-optimized.json`, `benchmarks/results/recommendations-cold.json` | Same workload, same machine, same backend path; the bad tail is visible before the single-flight fix and the corrected run shows the tail dropping again. |
| Verified the local recommendation cache-state behavior with 100-request controlled samples | `benchmarks/results/recommendations-cold.json`, `benchmarks/results/recommendations-warm.json`, `benchmarks/results/recommendations-unique.json` | Each sample is large enough to show the cache state clearly and records raw p50/p95/p99 plus hit/miss rates. |
| Measured a stable recommendation load curve up to 400 concurrent virtual users with no errors | `benchmarks/results/recommendations-load-c10.json` through `benchmarks/results/recommendations-load-c400.json` | This is the strongest end-to-end serving-path evidence in the repo: progressive load, no errors, and a clear saturation knee. |
| Added PostGIS-backed spatial retrieval with a 100,000-row benchmark table | `benchmarks/results/postgis-radius-before.json`, `benchmarks/results/postgis-radius-after.json`, `benchmarks/results/postgis-viewport-before.json`, `benchmarks/results/postgis-viewport-after.json` | The dataset is deterministic and the query plans are captured with EXPLAIN ANALYZE before and after GiST indexing. |
| Demonstrated the radius query benefit from GiST indexing on PostgreSQL | `benchmarks/results/postgis-radius-http-before.json`, `benchmarks/results/postgis-radius-http-after.json` | Same 200-request / 50-concurrency workload before and after the index; the improvement is large and repeatable. |
| Measured spatial radius load at 10, 25, 50, and 100 concurrent virtual users on the 100K dataset | `benchmarks/results/postgis-radius-load-c10.json` through `benchmarks/results/postgis-radius-load-c100.json` | This shows the actual search-path concurrency curve, not a single cherry-picked run. |
| Verified deterministic OpenAI failure handling and fallback responses | `backend/src/test/java/com/sushildalavi/sidequest/RecommendationFailureApiTests.java` | The test class covers timeout, HTTP failure, and malformed responses and verifies that the fallback still returns a valid 200 response. |
| Preserved backend, frontend, and production build health after the changes | `npm run backend:test`, `npm run frontend:test`, `npm run frontend:build` | The code still compiles and ships after the performance work. |

## Useful but not strong enough for broad claims

| Item | Why to be cautious |
| --- | --- |
| `benchmarks/results/recommendations-openai-cold.json` | Useful engineering evidence, but only 20 requests at 1 concurrency. |
| `benchmarks/results/recommendations-openai-warm.json` | Same limitation: small sample, good for sanity, not broad p95 marketing. |
| `benchmarks/results/recommendations-openai-unique.json` | Only 5 requests. Do not use for p95 improvement claims. |
| Earlier `benchmarks/results/recommendations-openai-small.json` / `benchmarks/results/recommendations-openai-small-optimized.json` | Explicitly too small to claim a p95 improvement. |
| `benchmarks/results/postgis-viewport-http-before.json` / `benchmarks/results/postgis-viewport-http-after.json` | Methodologically solid, but the GiST index did not improve total latency for this broad viewport; do not present it as a win. |

## Notes

- Every benchmark file listed above is reproducible from the checked-in scripts and the 2026-08-12 benchmark run set.
- Do not use the 3-request OpenAI sample as evidence for a p95 improvement.

# Benchmark methodology

This directory records reproducible performance measurements for Sidequest.

Rules:

- Do not mix workloads between baseline and optimized runs.
- Record the exact commit hash for every result.
- Prefer PostgreSQL/PostGIS for resume-grade benchmark results.
- Keep the workload and concurrency identical when comparing before/after.
- Use small, controlled request counts for real OpenAI API measurements.
- Mock or stub external APIs only when the goal is to isolate the app path itself.

Measurement fields captured in each run:

- commit hash
- date
- machine/environment
- Java version
- Node/Angular version
- database mode
- dataset size
- concurrency
- request count
- test duration
- p50
- p95
- p99
- throughput
- error rate

Suggested benchmark groups:

1. Recommendation endpoint, local fallback path
2. Recommendation endpoint, OpenAI path
3. Recommendation fallback failure modes
4. Photo endpoint
5. Search and filtering
6. Plan creation
7. Frontend production build size


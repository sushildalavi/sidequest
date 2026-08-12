#!/usr/bin/env node
import { readFile, writeFile } from 'node:fs/promises';
import os from 'node:os';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { performance } from 'node:perf_hooks';

function percentile(values, percentileValue) {
  if (values.length === 0) {
    return 0;
  }
  const sorted = [...values].sort((left, right) => left - right);
  const index = Math.min(sorted.length - 1, Math.max(0, Math.ceil((percentileValue / 100) * sorted.length) - 1));
  return sorted[index];
}

function parseArgs(argv) {
  const args = {
    url: '',
    urlTemplate: '',
    method: 'GET',
    concurrency: 4,
    requests: 40,
    timeoutMs: 10000,
    output: '',
    headers: {},
    body: null,
    warmup: 0,
    metricsBaseUrl: '',
    metricNames: [],
    queryValues: []
  };

  for (let index = 0; index < argv.length; index += 1) {
    const token = argv[index];
    const next = argv[index + 1];
    if (token === '--url') args.url = next, index += 1;
    else if (token === '--url-template') args.urlTemplate = next, index += 1;
    else if (token === '--method') args.method = next, index += 1;
    else if (token === '--concurrency') args.concurrency = Number(next), index += 1;
    else if (token === '--requests') args.requests = Number(next), index += 1;
    else if (token === '--timeout-ms') args.timeoutMs = Number(next), index += 1;
    else if (token === '--output') args.output = next, index += 1;
    else if (token === '--warmup') args.warmup = Number(next), index += 1;
    else if (token === '--metrics-base-url') args.metricsBaseUrl = next, index += 1;
    else if (token === '--metric') args.metricNames.push(next), index += 1;
    else if (token === '--queries') {
      args.queryValues = String(next)
        .split(',')
        .map((value) => value.trim())
        .filter(Boolean);
      index += 1;
    }
    else if (token === '--header') {
      const [key, value] = String(next).split(':', 2);
      args.headers[key.trim()] = value?.trim() ?? '';
      index += 1;
    } else if (token === '--body') {
      args.body = next;
      index += 1;
    }
  }

  if (!args.url && !args.urlTemplate) {
    throw new Error('--url or --url-template is required');
  }
  if (!Number.isFinite(args.concurrency) || args.concurrency < 1) {
    throw new Error('--concurrency must be >= 1');
  }
  if (!Number.isFinite(args.requests) || args.requests < args.concurrency) {
    throw new Error('--requests must be >= --concurrency');
  }
  if (args.urlTemplate && args.queryValues.length === 0) {
    args.queryValues = Array.from({ length: args.requests }, (_, index) => `q${index}`);
  }
  return args;
}

function resolveUrl(config, index) {
  if (config.urlTemplate) {
    const query = config.queryValues?.[index] ?? config.queryValues?.[config.queryValues.length - 1] ?? '';
    return config.urlTemplate
      .replaceAll('{i}', String(index))
      .replaceAll('{query}', encodeURIComponent(query));
  }
  return config.url;
}

async function requestOnce(url, options, timeoutMs) {
  const started = performance.now();
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(new Error('request timeout')), timeoutMs);
  try {
    const response = await fetch(url, { ...options, signal: controller.signal });
    const text = await response.text();
    return {
      ok: response.ok,
      status: response.status,
      latencyMs: performance.now() - started,
      bytes: text.length,
      location: response.headers.get('location')
    };
  } finally {
    clearTimeout(timer);
  }
}

async function runBenchmark(config) {
  const requestLatencies = [];
  const statuses = new Map();
  const errors = [];
  const workerCount = Math.min(config.concurrency, config.requests);
  const requestOptions = {
    method: config.method,
    headers: {
      'content-type': 'application/json',
      ...config.headers
    }
  };

  if (config.body != null) {
    requestOptions.body = config.body;
  }

  const startedWall = performance.now();
  let issued = 0;

  async function warmup() {
    for (let index = 0; index < config.warmup; index += 1) {
      await requestOnce(resolveUrl(config, index), requestOptions, config.timeoutMs);
    }
  }

  await warmup();

  async function worker() {
    while (true) {
      const nextIndex = issued;
      issued += 1;
      if (nextIndex >= config.requests) {
        return;
      }

      try {
        const result = await requestOnce(resolveUrl(config, nextIndex), requestOptions, config.timeoutMs);
        requestLatencies.push(result.latencyMs);
        statuses.set(result.status, (statuses.get(result.status) ?? 0) + 1);
      if (!(result.status >= 200 && result.status < 400)) {
        errors.push({ status: result.status, reason: `HTTP ${result.status}` });
      }
      } catch (error) {
        const reason = error instanceof Error ? error.message : String(error);
        requestLatencies.push(config.timeoutMs);
        errors.push({ status: 0, reason });
      }
    }
  }

  await Promise.all(Array.from({ length: workerCount }, () => worker()));
  const durationMs = performance.now() - startedWall;
  const successCount = config.requests - errors.length;
  return {
    requestCount: config.requests,
    concurrency: config.concurrency,
    durationMs,
    throughputRps: config.requests / (durationMs / 1000),
    errorRate: errors.length / config.requests,
    successRate: successCount / config.requests,
    p50Ms: percentile(requestLatencies, 50),
    p95Ms: percentile(requestLatencies, 95),
    p99Ms: percentile(requestLatencies, 99),
    statuses: Object.fromEntries(statuses),
    errors
  };
}

async function readMetrics(baseUrl, metricNames) {
  if (!baseUrl || metricNames.length === 0) {
    return {};
  }

  const results = {};
  for (const name of metricNames) {
    const response = await fetch(`${baseUrl.replace(/\/$/, '')}/actuator/metrics/${encodeURIComponent(name)}`);
    if (!response.ok) {
      results[name] = null;
      continue;
    }
    const json = await response.json();
    const measurement = Array.isArray(json.measurements) ? json.measurements[0] : null;
    results[name] = measurement?.value ?? null;
  }
  return results;
}

async function main() {
  const config = parseArgs(process.argv.slice(2));
  const metricsBefore = await readMetrics(config.metricsBaseUrl, config.metricNames);
  const result = await runBenchmark(config);
  const metricsAfter = await readMetrics(config.metricsBaseUrl, config.metricNames);
  const metadata = {
    commit: execFileSync('git', ['rev-parse', 'HEAD'], { encoding: 'utf8' }).trim(),
    date: new Date().toISOString(),
    machine: {
      platform: os.platform(),
      arch: os.arch(),
      hostname: os.hostname(),
      cpuModel: os.cpus()[0]?.model ?? 'unknown',
      cpuCount: os.cpus().length,
      memoryGb: Math.round((os.totalmem() / 1024 / 1024 / 1024) * 10) / 10
    },
    nodeVersion: process.version,
    javaVersion: execFileSync('mvn', ['-version'], { encoding: 'utf8' })
      .split('\n')
      .find((line) => line.startsWith('Java version:'))
      ?.trim() ?? 'unknown',
    angularVersion: JSON.parse(await readFile(path.resolve('frontend/package.json'), 'utf8')).dependencies['@angular/core'],
    databaseMode: process.env.SIDEQUEST_DB_MODE ?? 'unknown',
    datasetSize: Number(process.env.SIDEQUEST_DATASET_SIZE ?? '48')
  };

  const output = { metadata, benchmark: result, metricsBefore, metricsAfter };
  const serialized = JSON.stringify(output, null, 2);
  if (config.output) {
    await writeFile(config.output, serialized);
  }
  process.stdout.write(`${serialized}\n`);
}

await main();

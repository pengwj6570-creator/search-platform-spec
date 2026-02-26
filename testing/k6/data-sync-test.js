// data-sync-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const syncLatency = new Trend('sync_latency');
const errorRate = new Rate('sync_errors');

export const options = {
  stages: [
    { duration: '1m', target: 10 },
    { duration: '3m', target: 10 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    sync_latency: ['p(95)<2000'],
    sync_errors: ['rate<0.05'],
  },
};

const SIMULATOR_URL = __ENV.SIMULATOR_URL || 'http://localhost:8085';

export default function () {
  // Generate batch insert
  const payload = JSON.stringify({
    indexName: 'product',
    count: 50,
    idPrefix: `k6_${__VU}_${__ITER}`,
  });

  const res = http.post(`${SIMULATOR_URL}/api/v1/simulator/batch/insert`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });

  syncLatency.add(res.timings.duration);

  check(res, {
    'batch insert success': (r) => r.status === 200,
    'all events sent': (r) => {
      const body = JSON.parse(r.body);
      return body.success === body.total;
    },
  }) || errorRate.add(1);

  sleep(2);
}

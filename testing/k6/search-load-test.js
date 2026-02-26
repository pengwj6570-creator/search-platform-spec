// search-load-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('errors');
const searchLatency = new Trend('search_latency');
const cacheHits = new Counter('cache_hits');

// Test configuration
export const options = {
  stages: [
    { duration: '30s', target: 20 },  // Ramp up to 20 users
    { duration: '1m', target: 50 },   // Stay at 50 users
    { duration: '30s', target: 100 }, // Ramp up to 100 users
    { duration: '2m', target: 100 },  // Stay at 100 users
    { duration: '30s', target: 0 },   // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<500', 'p(99)<1000'], // 95% < 500ms, 99% < 1000ms
    errors: ['rate<0.1'], // Error rate < 10%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8082';

const queries = ['laptop', 'phone', 'tablet', 'headphones', 'camera', 'watch'];

export default function () {
  const query = queries[Math.floor(Math.random() * queries.length)];

  const payload = JSON.stringify({
    query: query,
    appKey: 'product',
    page: 1,
    pageSize: 10,
  });

  const params = {
    headers: { 'Content-Type': 'application/json' },
  };

  const startTime = new Date();
  const res = http.post(`${BASE_URL}/api/v1/search`, payload, params);
  const duration = new Date() - startTime;

  searchLatency.add(duration);

  const success = check(res, {
    'status is 200': (r) => r.status === 200,
    'has results': (r) => {
      const body = JSON.parse(r.body);
      return body.total !== undefined;
    },
    'response time < 500ms': () => duration < 500,
  });

  errorRate.add(!success);

  if (res.json('fromCache')) {
    cacheHits.add(1);
  }

  sleep(1); // Wait 1 second between requests
}

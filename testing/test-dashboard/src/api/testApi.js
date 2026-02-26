import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1',
  timeout: 30000
})

// Simulator API
export const simulatorApi = {
  sendEvent: (data) => api.post('/simulator/event', data),
  batchInsert: (params) => api.post('/simulator/batch/insert', params),
  batchUpdate: (params) => api.post('/simulator/batch/update', params),
  batchDelete: (params) => api.post('/simulator/batch/delete', params),
  getStats: () => api.get('/simulator/stats')
}

// Query Service API
export const queryApi = {
  search: (params) => api.post('http://localhost:8082/api/v1/search', params),
  getAnalytics: () => api.get('http://localhost:8082/api/v1/analytics/stats')
}

// Config Admin API
export const configApi = {
  getObjects: () => api.get('http://localhost:8080/api/v1/objects'),
  createObject: (data) => api.post('http://localhost:8080/api/v1/objects', data)
}

// Health Check API
export const healthApi = {
  checkAll: async () => {
    const services = [
      { name: 'config-admin', url: 'http://localhost:8080/actuator/health' },
      { name: 'query-service', url: 'http://localhost:8082/actuator/health' },
      { name: 'vector-service', url: 'http://localhost:8083/actuator/health' },
      { name: 'data-sync', url: 'http://localhost:8081/actuator/health' },
      { name: 'simulator', url: 'http://localhost:8085/actuator/health' }
    ]

    const results = await Promise.allSettled(
      services.map(s => axios.get(s.url, { timeout: 2000 })
        .then(() => ({ name: s.name, status: 'UP' }))
        .catch(() => ({ name: s.name, status: 'DOWN' })))
    )

    return results.map(r => r.value || r.reason)
  }
}

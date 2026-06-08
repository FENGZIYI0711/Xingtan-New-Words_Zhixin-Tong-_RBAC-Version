// 前端统一地址配置，读写 .env.development / .env.production 中的 VUE_APP_API_BASE_URL
// 默认走同源 /api，便于 ngrok / Nginx 统一反代到后端。
const baseUrl = process.env.VUE_APP_API_BASE_URL || '/api'

function resolveWsUrl() {
  if (baseUrl.startsWith('http://') || baseUrl.startsWith('https://')) {
    const isHttps = baseUrl.startsWith('https://')
    const wsProtocol = isHttps ? 'wss:' : 'ws:'
    const wsHost = baseUrl.replace(/^https?:\/\//, '')
    return wsProtocol + '//' + wsHost
  }
  // Docker / Nginx 反代：API 为相对路径 /api 时，WebSocket 与当前页面同源
  if (typeof window !== 'undefined') {
    const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    return proto + '//' + window.location.host
  }
  return 'ws://localhost:8081'
}

export default {
  baseUrl,
  get wsUrl() {
    return resolveWsUrl()
  }
}

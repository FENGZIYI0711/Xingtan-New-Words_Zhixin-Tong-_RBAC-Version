const { defineConfig } = require('@vue/cli-service')
const apiTarget = process.env.DEV_SERVER_API_TARGET || 'http://localhost:8081'

module.exports = defineConfig({
  transpileDependencies: true,
  devServer: {
    host: '0.0.0.0',
    port: 8080,
    historyApiFallback: true,
    allowedHosts: [
      'localhost',
      '127.0.0.1',
      'sensuous-unmatched-flypaper.ngrok-free.dev'
    ],
    proxy: {
      '/api': {
        target: apiTarget,
        changeOrigin: true,
        pathRewrite: { '^/api': '' }
      },
      '/imserverSingle': {
        target: apiTarget,
        changeOrigin: true,
        ws: true
      },
      '/imserver': {
        target: apiTarget,
        changeOrigin: true,
        ws: true
      }
    }
  }
})

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
export default defineConfig({ plugins: [vue()], server: { port: 5184, strictPort:true, proxy: { '/api': 'http://127.0.0.1:8084' } }, preview: { port: 4184, strictPort:true, proxy: { '/api': 'http://127.0.0.1:8084' } } })

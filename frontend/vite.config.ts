import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react-swc';

// Запросы /api и WebSocket /ws пересылаются на Spring Boot (порт 8080), поэтому CORS в браузере не нужен.
const backend = {
  '/api': { target: 'http://localhost:8080', changeOrigin: true },
  '/ws': { target: 'http://localhost:8080', ws: true, changeOrigin: true },
};

export default defineConfig({
  plugins: [react()],
  define: { global: 'globalThis' }, // нужен sockjs-client
  server: { port: 5173, proxy: backend },
  preview: { port: 5173, proxy: backend },
});

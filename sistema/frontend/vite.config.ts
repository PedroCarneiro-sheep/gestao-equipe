import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    host: true,           // aceita acme.localhost, foo.localhost, etc
    port: 5173,
    proxy: {
      // Proxy de /api para o backend Spring Boot mantendo o Host original
      // (necessario para o TenantInterceptor extrair o subdominio)
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: false,
      },
    },
  },
});

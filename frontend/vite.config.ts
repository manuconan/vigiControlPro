import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// En desarrollo, /api/* se reenvía al backend (sin problemas de CORS).
// En Docker hace lo mismo nginx (ver nginx.conf).
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '');
  const backend = env.VITE_BACKEND_URL || 'http://localhost:8082';

  return {
    plugins: [react()],
    build: {
      // En la versión de escritorio la API va sin prefijo y ya tiene /assets (llaves y EPIs):
      // los ficheros compilados van a /ui/ para que no se pisen.
      assetsDir: mode === 'desktop' ? 'ui' : 'assets',
    },
    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        '/api': {
          target: backend,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/api/, ''),
        },
      },
    },
  };
});

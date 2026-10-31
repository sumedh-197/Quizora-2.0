import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [react()],
  define: {
    'import.meta.env.VITE_API_BASE_URL': JSON.stringify(
      (process.env.VITE_API_BASE_URL &&
       !process.env.VITE_API_BASE_URL.includes('infinity-test.gt.tc') &&
       !process.env.VITE_API_BASE_URL.includes('epizy.com'))
        ? process.env.VITE_API_BASE_URL
        : 'https://quizora-api-9ncl.onrender.com'
    )
  },
  server: {
    port: 3000,
    host: '0.0.0.0',
    strictPort: true,
    allowedHosts: true
  }
});

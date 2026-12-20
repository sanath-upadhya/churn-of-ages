import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

// In development, /api calls go to the Spring Boot server on port 8080.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  build: {
    // Phaser alone is about 1.4 MB minified; that's expected for a game.
    chunkSizeWarningLimit: 1600,
  },
  server: {
    port: 5173,
    proxy: {
      // ws: true also forwards the live socket (/api/ws).
      '/api': { target: 'http://localhost:8080', ws: true },
    },
  },
});

import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

// In development, /api calls go to the Spring Boot server on port 8080.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  build: {
    // Phaser alone is about 1.2 MB minified; that's expected for a game. It goes in a file of its
    // own, loaded with the camp map, so a release that doesn't change it leaves it in the cache.
    chunkSizeWarningLimit: 1600,
    rollupOptions: {
      output: {
        manualChunks(id: string) {
          return id.includes('/node_modules/phaser/') ? 'phaser' : undefined;
        },
      },
    },
  },
  server: {
    port: 5173,
    proxy: {
      // ws: true also forwards the live socket (/api/ws).
      '/api': { target: 'http://localhost:8080', ws: true },
    },
  },
});

import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Build ra thẳng thư mục webapp của module web => cổng độc giả phục vụ tại /<context>/portal/
export default defineConfig({
  plugins: [react()],
  base: './',                                   // đường dẫn tương đối: chạy được dưới bất kỳ context path nào
  build: { outDir: '../web/src/main/webapp/portal', emptyOutDir: true, chunkSizeWarningLimit: 1500 },
  server: {                                     // npm run dev: chuyển tiếp /api sang Tomcat để không bị CORS
    port: 5173,
    proxy: { '/api': { target: process.env.VITE_PROXY || 'http://localhost:8080/library', changeOrigin: true } },
  },
});

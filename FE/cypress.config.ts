import { defineConfig } from 'cypress';

export default defineConfig({
  e2e: {
    baseUrl: 'http://localhost:4200',
    supportFile: false,
    specPattern: 'e2e/**/*.spec.ts',
    viewportWidth: 1280,
    viewportHeight: 720,
  },
});

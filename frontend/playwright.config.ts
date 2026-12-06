import { defineConfig, devices } from '@playwright/test'

// `npm run test:e2e` sets E2E=1, which also starts the real Spring Boot app. bootTestRun gives it
// a new PostgreSQL in Docker each time, so every run starts from the seed.
const withBackend = Boolean(process.env.E2E)

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,
  use: { baseURL: 'http://localhost:5173', ...devices['Desktop Chrome'] },
  projects: [
    // Quick: the API is stubbed in the browser, no backend needed.
    { name: 'integration', testMatch: /.*\.integration\.spec\.ts/ },
    // True end to end: browser, Vite proxy and the Java application.
    { name: 'e2e', testMatch: /.*\.e2e\.spec\.ts/ },
  ],
  webServer: [
    {
      command: 'npm run dev -- --port 5173 --strictPort',
      url: 'http://localhost:5173',
      reuseExistingServer: !process.env.CI,
    },
    ...(withBackend
      ? [
          {
            command: './gradlew bootTestRun',
            cwd: '../backend',
            url: 'http://localhost:8080/api/accounts',
            timeout: 180_000,
          },
        ]
      : []),
  ],
})

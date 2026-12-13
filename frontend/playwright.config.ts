import { defineConfig, devices } from '@playwright/test'
export default defineConfig({testDir:'./tests',fullyParallel:false,retries:0,reporter:'list',use:{baseURL:'http://127.0.0.1:5184',...devices['iPhone 13'],browserName:'chromium',trace:'retain-on-failure'},outputDir:'../test-results/browser'})

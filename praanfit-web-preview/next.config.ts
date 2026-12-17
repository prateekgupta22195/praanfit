import type { NextConfig } from 'next'
import { withSentryConfig } from '@sentry/nextjs/config'

const nextConfig: NextConfig = {
  output: 'export',
  images: { unoptimized: true },
}

export default withSentryConfig(nextConfig, {
  org: 'pg-works',
  project: 'praanfit-web',
  silent: !process.env.CI,
  // Source maps are uploaded only when SENTRY_AUTH_TOKEN is set (CI).
  authToken: process.env.SENTRY_AUTH_TOKEN,
  widenClientFileUpload: true,
})

import * as Sentry from '@sentry/nextjs'

// The DSN is a public client key; override with NEXT_PUBLIC_SENTRY_DSN if needed.
Sentry.init({
  dsn:
    process.env.NEXT_PUBLIC_SENTRY_DSN ||
    'https://d729e3333beda1e0d29148428cca3580@o4505045496037376.ingest.us.sentry.io/4512616643035136',
  environment: process.env.NODE_ENV,
  // 100% of traces in dev, 10% in production.
  tracesSampleRate: process.env.NODE_ENV === 'development' ? 1.0 : 0.1,
  integrations: [Sentry.replayIntegration()],
  replaysSessionSampleRate: 0.1,
  replaysOnErrorSampleRate: 1.0,
})

export const onRouterTransitionStart = Sentry.captureRouterTransitionStart

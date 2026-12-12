import type { Metadata } from 'next'

export const metadata: Metadata = {
  title: 'PranFit - Your Personal Fitness Companion',
  description: 'Health reminders, running tracker, workout videos, and curated playlists. All in one app.',
  keywords: ['fitness', 'health', 'running', 'workout', 'reminders', 'exercise'],
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="en">
      <body style={{ margin: 0, fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif' }}>
        {children}
      </body>
    </html>
  )
}

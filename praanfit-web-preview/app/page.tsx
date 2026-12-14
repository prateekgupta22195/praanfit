import type { Metadata } from 'next';
import LandingPage from '@/components/LandingPage';

export const metadata: Metadata = {
  title: 'PraanFit – Free Fitness Companion: Health Reminders, Running Tracker & Workouts',
  description:
    'PraanFit is your all-in-one fitness companion — smart health reminders, GPS running tracker, curated workout videos, and Spotify playlists. Free, no ads, privacy-first.',
  keywords: [
    'fitness app',
    'health reminders',
    'running tracker',
    'workout videos',
    'workout playlists',
    'hydration reminder',
    'step counter',
    'GPS running',
    'free fitness app',
    'exercise app',
  ],
  openGraph: {
    type: 'website',
    url: 'https://praanfit.app/',
    siteName: 'PraanFit',
    title: 'PraanFit – Free Fitness Companion App',
    description:
      'Health reminders, GPS running tracker, workout videos & Spotify playlists. All free, no ads.',
    locale: 'en_US',
  },
  twitter: {
    card: 'summary_large_image',
    title: 'PraanFit – Free Fitness Companion App',
    description:
      'Health reminders, GPS running tracker, workout videos & Spotify playlists. All free, no ads.',
  },
};

export default function HomePage() {
  return <LandingPage />;
}

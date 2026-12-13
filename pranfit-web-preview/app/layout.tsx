import type { Metadata, Viewport } from 'next';
import './globals.css';
import JsonLdScripts from '@/components/JsonLdScripts';
import { organizationJsonLd, websiteJsonLd } from '@/lib/seo';

export const viewport: Viewport = {
  width: 'device-width',
  initialScale: 1,
  themeColor: '#4CAF50',
};

export const metadata: Metadata = {
  metadataBase: new URL('https://praanfit.app'),
  title: {
    default: 'PraanFit – Free Fitness Companion: Health Reminders, Running Tracker & Workouts',
    template: '%s',
  },
  applicationName: 'PraanFit',
  authors: [{ name: 'Prateek Gupta' }],
  creator: 'Prateek Gupta',
  publisher: 'PraanFit',
  robots: {
    index: true,
    follow: true,
    googleBot: { index: true, follow: true, 'max-image-preview': 'large', 'max-snippet': -1 },
  },
  icons: {
    icon: [
      { url: '/logo.svg', type: 'image/svg+xml' },
      { url: '/app-logo.png', sizes: '192x192', type: 'image/png' },
    ],
    apple: '/app-logo.png',
  },
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <JsonLdScripts schemas={[organizationJsonLd, websiteJsonLd]} />
        {children}
      </body>
    </html>
  );
}

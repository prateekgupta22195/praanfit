import type { Metadata } from 'next';
import Image from 'next/image';
import { pageMetadata } from '@/lib/seo';

export const metadata: Metadata = pageMetadata({
  title: 'Privacy Policy – PraanFit',
  description: 'PraanFit privacy policy. Learn how we handle your data — locally stored, no accounts, no tracking.',
  path: '/privacy',
});

export default function PrivacyPolicy() {
  return (
    <div className="app">
      <header className="header">
        <div className="container">
          <a href="/" className="logo">
            <Image src="/logo.svg" alt="PraanFit" width={40} height={40} />
            <span className="logo-name">PraanFit</span>
          </a>
        </div>
      </header>

      <main className="legal-page">
        <div className="container" style={{ maxWidth: 740 }}>
          <h1>Privacy Policy</h1>
          <p className="legal-date">Last updated: December 2026</p>

          <section>
            <h2>Overview</h2>
            <p>
              PraanFit is committed to your privacy. This policy explains how we handle
              your data when you use our mobile application.
            </p>
          </section>

          <section>
            <h2>Data Collection</h2>
            <p>PraanFit collects minimal data required for the app to function:</p>
            <ul>
              <li>Your onboarding preferences (gender, weight) are stored locally on your device.</li>
              <li>Running data (routes, steps, duration) is stored locally on your device.</li>
              <li>Reminder preferences are stored locally on your device.</li>
            </ul>
            <p>We do not collect, transmit, or store any personal data on external servers.</p>
          </section>

          <section>
            <h2>Location Data</h2>
            <p>
              PraanFit uses your device&apos;s GPS to track running routes. Location data is
              stored only on your device and is never transmitted to our servers or any
              third party.
            </p>
          </section>

          <section>
            <h2>Third-Party Services</h2>
            <p>
              PraanFit integrates with third-party services that have their own privacy
              policies:
            </p>
            <ul>
              <li><strong>Google Maps</strong> — for running route display</li>
              <li><strong>Spotify</strong> — for workout playlist playback</li>
              <li><strong>YouTube</strong> — for workout video content</li>
            </ul>
            <p>
              We encourage you to review the privacy policies of these services.
            </p>
          </section>

          <section>
            <h2>Children&apos;s Privacy</h2>
            <p>
              PraanFit is not directed at children under 13. We do not knowingly collect
              any data from children.
            </p>
          </section>

          <section>
            <h2>Changes to This Policy</h2>
            <p>
              We may update this policy from time to time. Changes will be reflected on
              this page with an updated date.
            </p>
          </section>

          <section>
            <h2>Contact</h2>
            <p>
              If you have questions about this privacy policy, please visit
              our <a href="/contact">contact page</a>.
            </p>
          </section>
        </div>
      </main>

      <footer className="footer">
        <div className="container">
          <p>&copy; {new Date().getFullYear()} PraanFit. All rights reserved. Made by <a href="https://bugclan.in" style={{ color: 'inherit', textDecoration: 'underline' }}>BugClan</a>.</p>
          <div className="footer-links">
            <a href="/privacy">Privacy Policy</a>
            <a href="/terms">Terms of Service</a>
            <a href="/contact">Contact</a>
          </div>
        </div>
      </footer>
    </div>
  );
}

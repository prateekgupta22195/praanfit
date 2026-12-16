import type { Metadata } from 'next';
import Image from 'next/image';
import { pageMetadata } from '@/lib/seo';

export const metadata: Metadata = pageMetadata({
  title: 'Terms of Service – PraanFit',
  description: 'Terms of service for PraanFit, the free fitness companion app.',
  path: '/terms',
});

export default function TermsOfService() {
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
          <h1>Terms of Service</h1>
          <p className="legal-date">Last updated: December 2026</p>

          <section>
            <h2>Acceptance of Terms</h2>
            <p>
              By downloading or using PraanFit, you agree to be bound by these terms.
              If you do not agree, please do not use the app.
            </p>
          </section>

          <section>
            <h2>Use of Service</h2>
            <p>
              PraanFit is provided as-is for personal fitness tracking and health
              reminder purposes. You agree to use the app responsibly and in
              accordance with applicable laws.
            </p>
          </section>

          <section>
            <h2>Health Disclaimer</h2>
            <p>
              PraanFit is not a medical device and should not be used as a substitute
              for professional medical advice, diagnosis, or treatment. Always consult
              a healthcare provider before starting any exercise program. The health
              reminders are general wellness suggestions and are not medical
              recommendations.
            </p>
          </section>

          <section>
            <h2>Accuracy</h2>
            <p>
              While we strive for accuracy, GPS tracking, step counting, and distance
              measurements may vary depending on your device and conditions. PraanFit
              does not guarantee the precision of these measurements.
            </p>
          </section>

          <section>
            <h2>Third-Party Content</h2>
            <p>
              Workout videos and playlists are sourced from third-party platforms
              (YouTube, Spotify). We do not control or take responsibility for
              third-party content.
            </p>
          </section>

          <section>
            <h2>Limitation of Liability</h2>
            <p>
              PraanFit is provided &quot;as is&quot; without warranties of any kind.
              We are not liable for any damages arising from your use of the app.
            </p>
          </section>

          <section>
            <h2>Changes to Terms</h2>
            <p>
              We may update these terms from time to time. Continued use of the app
              after changes constitutes acceptance of the new terms.
            </p>
          </section>

          <section>
            <h2>Contact</h2>
            <p>
              Questions about these terms? Visit our <a href="/contact">contact page</a>.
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

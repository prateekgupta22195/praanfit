import Image from 'next/image';
import JsonLdScripts from '@/components/JsonLdScripts';
import DownloadCta from '@/components/DownloadCta';
import { androidAppJsonLd, faqJsonLd } from '@/lib/seo';

const FEATURES = [
  {
    emoji: '💧',
    title: 'Health Reminders',
    desc: 'Stay hydrated, rest your eyes, stretch your body, and take walks with smart, customizable periodic reminders.',
    gradientStart: '#4CAF50',
    gradientEnd: '#2E7D32',
  },
  {
    emoji: '🏃',
    title: 'Running Tracker',
    desc: 'Track runs with GPS mapping, step counter, and distance measurement. View your route in real-time on Google Maps.',
    gradientStart: '#2196F3',
    gradientEnd: '#1565C0',
  },
  {
    emoji: '🎥',
    title: 'Workout Videos',
    desc: 'Browse curated workout videos from yoga to HIIT, all accessible within the app.',
    gradientStart: '#E05252',
    gradientEnd: '#C0302B',
  },
  {
    emoji: '🎵',
    title: 'Workout Playlists',
    desc: 'Discover Spotify playlists to power your workouts — from high-energy cardio to cool-down stretches.',
    gradientStart: '#FF9800',
    gradientEnd: '#E65100',
  },
  {
    emoji: '📊',
    title: 'Running History',
    desc: 'Review past runs with detailed stats — date, duration, steps, and distance for every session.',
    gradientStart: '#9C27B0',
    gradientEnd: '#6A1B9A',
  },
  {
    emoji: '🌙',
    title: 'Dark Mode',
    desc: 'Follows your system preference with Material You dynamic colors on Android 12+.',
    gradientStart: '#1A237E',
    gradientEnd: '#0D47A1',
  },
];

const WHY_ITEMS = [
  {
    emoji: '🙅',
    title: 'No Ads',
    desc: 'Focus on your fitness without intrusive advertisements getting in the way.',
    gradientStart: '#E05252',
    gradientEnd: '#C0302B',
  },
  {
    emoji: '💸',
    title: '100% Free',
    desc: 'Every feature is available at no cost — no subscriptions, no paywalls, no hidden charges.',
    gradientStart: '#4CAF50',
    gradientEnd: '#2E7D32',
  },
  {
    emoji: '🔒',
    title: 'Privacy First',
    desc: 'Your data stays on your device. No accounts, no cloud sync, no tracking.',
    gradientStart: '#1A2035',
    gradientEnd: '#0D1322',
  },
  {
    emoji: '⚡',
    title: 'Lightweight',
    desc: 'Small app size, fast startup, and minimal battery usage — designed to stay out of your way.',
    gradientStart: '#FF9800',
    gradientEnd: '#E65100',
  },
  {
    emoji: '🎯',
    title: 'All-in-One',
    desc: 'Reminders, tracking, videos, and music in a single app — no need to juggle multiple fitness apps.',
    gradientStart: '#2196F3',
    gradientEnd: '#1565C0',
  },
  {
    emoji: '🌟',
    title: 'Material Design',
    desc: 'Beautiful, modern UI built with Jetpack Compose and Material 3.',
    gradientStart: '#9C27B0',
    gradientEnd: '#6A1B9A',
  },
];

const HOW_STEPS = [
  { step: 1, title: 'Download & Set Up', desc: 'Install PraanFit and enter your basic info — gender and weight — in a quick one-time setup.' },
  { step: 2, title: 'Configure Reminders', desc: 'Toggle health reminders on or off and set intervals that fit your daily schedule.' },
  { step: 3, title: 'Track & Explore', desc: 'Start a run with GPS tracking, browse workout videos, or find a playlist to power your session.' },
];

const FAQ_ITEMS = [
  { q: 'Is PraanFit really free?', a: 'Yes, PraanFit is completely free with no ads, no subscriptions, and no in-app purchases.' },
  { q: 'Does PraanFit work offline?', a: 'Health reminders and running tracking work offline. Workout videos and playlists require an internet connection.' },
  { q: 'What permissions does PraanFit need?', a: 'Location permission for GPS running tracking and notification permission for health reminders. All data stays on your device.' },
  { q: 'Is PraanFit available on iOS?', a: 'PraanFit is currently available on Android. An iOS version is in development and coming soon.' },
  { q: 'How accurate is the step counter?', a: 'PraanFit uses your device’s built-in step sensor for accurate counting during runs.' },
  { q: 'Can I customize reminder intervals?', a: 'Yes, each of the four health reminders (hydration, eye rest, stretching, walking) has its own customizable interval.' },
];

export default function LandingPage() {
  return (
    <>
      <JsonLdScripts
        schemas={[
          androidAppJsonLd('PraanFit is your all-in-one fitness companion — health reminders, running tracker, workout videos, and curated playlists.'),
          faqJsonLd(FAQ_ITEMS.map(({ q, a }) => ({ q, a }))),
        ]}
      />

      <div className="app">
        <header className="header">
          <div className="container">
            <div className="logo">
              <Image src="/logo.svg" alt="PraanFit app icon" width={40} height={40} priority />
              <span className="logo-name">PraanFit</span>
            </div>
            <DownloadCta variant="badge" />
          </div>
        </header>

        <main>
          <section className="hero">
            <div className="container">
              <div className="hero-content">
                <h1>Your Personal Fitness Companion</h1>
                <p>
                  Health reminders, GPS running tracker, workout videos, and curated
                  playlists — everything you need for an active lifestyle, all in one free app.
                </p>
                <div className="app-stats">
                  <div className="stat">
                    <span className="stat-value">4</span>
                    <span className="stat-label">Health Reminders</span>
                  </div>
                  <div className="stat">
                    <span className="stat-value">GPS</span>
                    <span className="stat-label">Run Tracking</span>
                  </div>
                  <div className="stat">
                    <span className="stat-value">Free</span>
                    <span className="stat-label">No Ads</span>
                  </div>
                </div>
                <DownloadCta variant="button" ctaLabel="Download on Google Play" />
              </div>
              <div className="hero-phone">
                <div className="phone-mockup">
                  <div className="phone-notch" />
                  <div className="phone-card">
                    <span className="phone-card-icon">{'💧'}</span>
                    <div>
                      <div className="phone-card-title">Stay Hydrated</div>
                      <div className="phone-card-text">Every 2 hours</div>
                    </div>
                  </div>
                  <div className="phone-card">
                    <span className="phone-card-icon">{'👁️'}</span>
                    <div>
                      <div className="phone-card-title">Look Far</div>
                      <div className="phone-card-text">Every 30 minutes</div>
                    </div>
                  </div>
                  <div className="phone-card">
                    <span className="phone-card-icon">{'🧘'}</span>
                    <div>
                      <div className="phone-card-title">Stretch Hard</div>
                      <div className="phone-card-text">Twice daily</div>
                    </div>
                  </div>
                  <div className="phone-card">
                    <span className="phone-card-icon">{'🚶'}</span>
                    <div>
                      <div className="phone-card-title">Walk Around</div>
                      <div className="phone-card-text">Twice daily</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </section>

          <section className="features">
            <div className="container">
              <h2>Everything You Need</h2>
              <p className="features-subtitle">
                From daily health habits to active workouts, PraanFit has you covered.
              </p>
              <div className="features-grid">
                {FEATURES.map((feature) => (
                  <div
                    key={feature.title}
                    className="feature-card"
                    style={{
                      background: `linear-gradient(135deg, ${feature.gradientStart}, ${feature.gradientEnd})`,
                      boxShadow: `0 8px 24px ${feature.gradientStart}55`,
                    }}
                  >
                    <div className="feature-icon">{feature.emoji}</div>
                    <h3 className="feature-title-white">{feature.title}</h3>
                    <p className="feature-desc-white">{feature.desc}</p>
                  </div>
                ))}
              </div>
            </div>
          </section>

          <section className="why-section">
            <div className="container">
              <h2>Why Choose PraanFit</h2>
              <div className="why-grid">
                {WHY_ITEMS.map((item) => (
                  <div key={item.title} className="why-card">
                    <span
                      className="why-emoji"
                      style={{ background: `linear-gradient(135deg, ${item.gradientStart}, ${item.gradientEnd})` }}
                    >
                      {item.emoji}
                    </span>
                    <div>
                      <h3>{item.title}</h3>
                      <p>{item.desc}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </section>

          <section className="how-section">
            <div className="container">
              <h2>How It Works</h2>
              <div className="how-steps">
                {HOW_STEPS.map((step) => (
                  <div key={step.step} className="how-step">
                    <div className="step-number">{step.step}</div>
                    <h3>{step.title}</h3>
                    <p>{step.desc}</p>
                  </div>
                ))}
              </div>
            </div>
          </section>

          <section className="faq-section">
            <div className="container">
              <h2>Frequently Asked Questions</h2>
              <div className="faq-list">
                {FAQ_ITEMS.map((item) => (
                  <details className="faq-item" key={item.q}>
                    <summary>{item.q}</summary>
                    <p>{item.a}</p>
                  </details>
                ))}
              </div>
            </div>
          </section>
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
    </>
  );
}

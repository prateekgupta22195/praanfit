import type { Metadata } from 'next';
import Image from 'next/image';
import { pageMetadata } from '@/lib/seo';

export const metadata: Metadata = pageMetadata({
  title: 'Contact – PraanFit',
  description: 'Get in touch with the PraanFit team. Bug reports, feature requests, and feedback welcome.',
  path: '/contact',
});

export default function Contact() {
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
          <h1>Contact Us</h1>
          <p className="legal-date">We&apos;d love to hear from you</p>

          <section>
            <h2>Get in Touch</h2>
            <p>
              Have questions, feedback, or feature requests? Reach out through any of
              the channels below.
            </p>
            <ul>
              <li>
                <strong>GitHub</strong>:{' '}
                <a
                  href="https://github.com/prateekgupta22195/praanfit"
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  prateekgupta22195/praanfit
                </a>
              </li>
            </ul>
          </section>

          <section>
            <h2>Bug Reports</h2>
            <p>
              Found a bug? Please open an issue on our{' '}
              <a
                href="https://github.com/prateekgupta22195/praanfit/issues"
                target="_blank"
                rel="noopener noreferrer"
              >
                GitHub Issues
              </a>{' '}
              page with steps to reproduce the problem.
            </p>
          </section>

          <section>
            <h2>Feature Requests</h2>
            <p>
              Have an idea for a new feature? We welcome suggestions! Open a GitHub
              issue describing the feature you&apos;d like to see.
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

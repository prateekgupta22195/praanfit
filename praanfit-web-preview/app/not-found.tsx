import type { Metadata } from 'next';
import Image from 'next/image';
import { pageMetadata } from '@/lib/seo';

export const metadata: Metadata = pageMetadata({
  title: 'Page Not Found – PraanFit',
  description: 'The page you are looking for does not exist.',
  path: '/404',
  noIndex: true,
});

export default function NotFound() {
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
          <div className="notfound-hero">
            <p className="notfound-code">404</p>
            <h1>Page Not Found</h1>
            <p className="notfound-subtitle">
              The page you&apos;re looking for doesn&apos;t exist or has been moved.
            </p>
            <a href="/" className="cta-button">Back to Home</a>
          </div>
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

import type { Metadata } from 'next';
import { BASE_URL, PLAY_STORE_URL } from '@/lib/links';

export const SITE_NAME = 'PraanFit';
export const AUTHOR_NAME = 'Prateek Gupta';
export const ORGANIZATION_ID = `${BASE_URL}/#organization`;
export const WEBSITE_ID = `${BASE_URL}/#website`;
export const APP_ID = `${BASE_URL}/#app`;

export function absUrl(path = ''): string {
  if (!path || path === '/') return `${BASE_URL}/`;
  return `${BASE_URL}${path.startsWith('/') ? path : `/${path}`}`;
}

type PageMetaInput = {
  title: string;
  description: string;
  path: string;
  ogType?: 'website' | 'article';
  keywords?: string[];
  noIndex?: boolean;
};

export function pageMetadata({
  title,
  description,
  path,
  ogType = 'website',
  keywords,
  noIndex,
}: PageMetaInput): Metadata {
  const url = absUrl(path);
  return {
    title,
    description,
    ...(keywords?.length ? { keywords } : {}),
    ...(noIndex
      ? { robots: { index: false, follow: true } }
      : { alternates: { canonical: url } }),
    openGraph: {
      type: ogType,
      url,
      siteName: SITE_NAME,
      title,
      description,
      locale: 'en_US',
    },
    twitter: { card: 'summary_large_image', title, description },
  };
}

export const organizationJsonLd = {
  '@context': 'https://schema.org',
  '@type': 'Organization',
  '@id': ORGANIZATION_ID,
  name: SITE_NAME,
  url: `${BASE_URL}/`,
  logo: { '@type': 'ImageObject', url: absUrl('/app-logo.png') },
  founder: { '@type': 'Person', name: AUTHOR_NAME },
  sameAs: [
    'https://play.google.com/store/apps/details?id=com.pg.praanfit',
  ],
};

export const websiteJsonLd = {
  '@context': 'https://schema.org',
  '@type': 'WebSite',
  '@id': WEBSITE_ID,
  name: SITE_NAME,
  url: `${BASE_URL}/`,
  inLanguage: 'en',
  publisher: { '@id': ORGANIZATION_ID },
};

export function androidAppJsonLd(description: string) {
  return {
    '@context': 'https://schema.org',
    '@type': 'MobileApplication',
    '@id': APP_ID,
    name: SITE_NAME,
    description,
    applicationCategory: 'HealthApplication',
    operatingSystem: 'Android 7.0+',
    url: `${BASE_URL}/`,
    downloadUrl: PLAY_STORE_URL,
    installUrl: PLAY_STORE_URL,
    offers: { '@type': 'Offer', price: '0', priceCurrency: 'USD' },
    author: { '@type': 'Person', name: AUTHOR_NAME },
    publisher: { '@id': ORGANIZATION_ID },
  };
}

export function faqJsonLd(items: { q: string; a: string }[]) {
  return {
    '@context': 'https://schema.org',
    '@type': 'FAQPage',
    inLanguage: 'en',
    mainEntity: items.map(({ q, a }) => ({
      '@type': 'Question',
      name: q,
      acceptedAnswer: { '@type': 'Answer', text: a },
    })),
  };
}

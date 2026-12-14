'use client';

import { PLAY_STORE_URL, PLAY_BADGE_URL, IOS_AVAILABLE, APP_STORE_URL, APP_STORE_BADGE_URL } from '@/lib/links';

type Props = {
  variant: 'badge' | 'button';
  ctaLabel?: string;
};

export default function DownloadCta({ variant, ctaLabel = 'Download on Google Play' }: Props) {
  if (variant === 'badge') {
    return (
      <div className="header-badges">
        <a href={PLAY_STORE_URL} className="play-store-button" target="_blank" rel="noopener noreferrer">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src={PLAY_BADGE_URL} alt="Get it on Google Play" height={50} width={168} />
        </a>
        {IOS_AVAILABLE && (
          <a href={APP_STORE_URL} className="app-store-button" target="_blank" rel="noopener noreferrer">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src={APP_STORE_BADGE_URL} alt="Download on the App Store" height={50} width={150} />
          </a>
        )}
        {!IOS_AVAILABLE && (
          <span className="ios-soon-badge">iOS — Coming Soon</span>
        )}
      </div>
    );
  }

  return (
    <div className="cta-buttons">
      <a href={PLAY_STORE_URL} className="cta-button" target="_blank" rel="noopener noreferrer">
        {ctaLabel}
      </a>
      {!IOS_AVAILABLE && (
        <span className="cta-button cta-disabled">iOS — Coming Soon</span>
      )}
    </div>
  );
}

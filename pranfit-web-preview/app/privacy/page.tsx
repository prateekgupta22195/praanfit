export default function PrivacyPolicy() {
  return (
    <main style={{ maxWidth: '700px', margin: '0 auto', padding: '48px 24px' }}>
      <h1>Privacy Policy</h1>
      <p><em>Last updated: December 2026</em></p>

      <h2>Overview</h2>
      <p>
        PranFit is committed to your privacy. This policy explains how we handle
        your data when you use our mobile application.
      </p>

      <h2>Data Collection</h2>
      <p>
        PranFit collects minimal data required for the app to function:
      </p>
      <ul>
        <li>Your onboarding preferences (gender, weight) are stored locally on your device.</li>
        <li>Running data (routes, steps, duration) is stored locally on your device.</li>
        <li>Reminder preferences are stored locally on your device.</li>
      </ul>

      <h2>Third-Party Services</h2>
      <p>
        PranFit may integrate with third-party services such as Google Maps for
        running tracking and Spotify for workout playlists. These services have
        their own privacy policies.
      </p>

      <h2>Contact</h2>
      <p>
        If you have questions about this privacy policy, please contact us at{' '}
        <a href="/contact">our contact page</a>.
      </p>
    </main>
  )
}

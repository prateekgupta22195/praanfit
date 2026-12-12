export default function Home() {
  return (
    <main>
      {/* Hero */}
      <section style={{
        background: 'linear-gradient(135deg, #4CAF50 0%, #388E3C 100%)',
        color: 'white',
        padding: '80px 24px',
        textAlign: 'center',
        minHeight: '60vh',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'center',
        alignItems: 'center',
      }}>
        <h1 style={{ fontSize: '3rem', marginBottom: '16px', fontWeight: 800 }}>
          PranFit
        </h1>
        <p style={{ fontSize: '1.25rem', maxWidth: '600px', opacity: 0.9, lineHeight: 1.6 }}>
          Your personal fitness companion. Health reminders, running tracker,
          workout videos, and curated playlists — all in one app.
        </p>
        <div style={{ marginTop: '32px', display: 'flex', gap: '16px', flexWrap: 'wrap', justifyContent: 'center' }}>
          <a href="#" style={{
            background: 'white',
            color: '#388E3C',
            padding: '14px 32px',
            borderRadius: '8px',
            textDecoration: 'none',
            fontWeight: 600,
            fontSize: '1.1rem',
          }}>
            Google Play
          </a>
          <a href="#" style={{
            background: 'rgba(255,255,255,0.2)',
            color: 'white',
            padding: '14px 32px',
            borderRadius: '8px',
            textDecoration: 'none',
            fontWeight: 600,
            fontSize: '1.1rem',
            border: '2px solid rgba(255,255,255,0.4)',
          }}>
            App Store
          </a>
        </div>
      </section>

      {/* Features */}
      <section style={{ padding: '64px 24px', maxWidth: '1000px', margin: '0 auto' }}>
        <h2 style={{ textAlign: 'center', fontSize: '2rem', marginBottom: '48px' }}>
          Everything You Need
        </h2>
        <div style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
          gap: '24px',
        }}>
          {features.map((f) => (
            <div key={f.title} style={{
              padding: '24px',
              borderRadius: '12px',
              background: '#f8f9fa',
              textAlign: 'center',
            }}>
              <div style={{ fontSize: '2.5rem', marginBottom: '12px' }}>{f.emoji}</div>
              <h3 style={{ marginBottom: '8px' }}>{f.title}</h3>
              <p style={{ color: '#666', fontSize: '0.9rem', lineHeight: 1.5 }}>{f.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Footer */}
      <footer style={{
        background: '#222',
        color: '#aaa',
        padding: '32px 24px',
        textAlign: 'center',
        fontSize: '0.85rem',
      }}>
        <p>&copy; {new Date().getFullYear()} PranFit. All rights reserved.</p>
        <div style={{ marginTop: '12px', display: 'flex', gap: '24px', justifyContent: 'center' }}>
          <a href="/privacy" style={{ color: '#aaa', textDecoration: 'none' }}>Privacy Policy</a>
          <a href="/terms" style={{ color: '#aaa', textDecoration: 'none' }}>Terms of Service</a>
          <a href="/contact" style={{ color: '#aaa', textDecoration: 'none' }}>Contact</a>
        </div>
      </footer>
    </main>
  )
}

const features = [
  {
    emoji: '💧',
    title: 'Health Reminders',
    desc: 'Stay hydrated, rest your eyes, stretch, and walk with smart periodic reminders.',
  },
  {
    emoji: '🏃',
    title: 'Running Tracker',
    desc: 'Track your runs with GPS, step counter, and route mapping on Google Maps.',
  },
  {
    emoji: '🎥',
    title: 'Workout Videos',
    desc: 'Curated workout videos from yoga to HIIT — right inside the app.',
  },
  {
    emoji: '🎵',
    title: 'Workout Playlists',
    desc: 'Spotify-integrated playlists to power through your exercise routine.',
  },
]

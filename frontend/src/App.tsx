import { useEffect, useState } from 'react'
import { apiBase } from './shared/lib/api'

function App() {
  const [status, setStatus] = useState<'checking' | 'up' | 'down'>('checking')

  useEffect(() => {
    let cancelled = false
    fetch(`${apiBase}/health/live`)
      .then((res): 'up' | 'down' => (res.ok ? 'up' : 'down'))
      .then((next) => {
        if (!cancelled) setStatus(next)
      })
      .catch(() => {
        if (!cancelled) setStatus('down')
      })
    return () => {
      cancelled = true
    }
  }, [])

  return (
    <main>
      <h1>CallBridge</h1>
      <p>Employee desktop client — scaffold {import.meta.env.DEV ? '(dev)' : '(prod)'}</p>
      <p>Backend health: {status}</p>
    </main>
  )
}

export default App

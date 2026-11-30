import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

type Mode = 'login' | 'register'

export function LoginPage() {
  const { login, register } = useAuth()
  const navigate = useNavigate()
  const [mode, setMode] = useState<Mode>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setLoading(true)
    try {
      if (mode === 'login') await login(email, password)
      else await register(email, password)
      navigate('/projects')
    } catch {
      // Generic message — don't expose whether the email exists
      setError(mode === 'login' ? 'Invalid credentials' : 'Registration failed. Try a different email.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <h1>DepWatch</h1>
      <form className="auth-form" onSubmit={submit}>
        <h2>{mode === 'login' ? 'Sign in' : 'Create account'}</h2>
        <label>
          Email
          <input type="email" value={email} onChange={e => setEmail(e.target.value)}
                 required autoComplete="email" />
        </label>
        <label>
          Password
          <input type="password" value={password} onChange={e => setPassword(e.target.value)}
                 required minLength={8} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} />
        </label>
        {error && <p className="auth-form__error">{error}</p>}
        <button type="submit" disabled={loading}>
          {loading ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Register'}
        </button>
        <p>
          {mode === 'login'
            ? <><span>No account? </span><button type="button" onClick={() => setMode('register')}>Register</button></>
            : <><span>Already have one? </span><button type="button" onClick={() => setMode('login')}>Sign in</button></>
          }
        </p>
      </form>
    </div>
  )
}

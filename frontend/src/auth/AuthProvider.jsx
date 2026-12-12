import { useCallback, useEffect, useMemo, useState } from 'react'
import { Spin } from 'antd'
import client from '../api/client.js'
import keycloak, { initKeycloak } from './keycloak.js'
import { AuthContext } from './AuthContext.js'

export default function AuthProvider({ children }) {
  const [state, setState] = useState({ ready: false, authenticated: false, user: null, error: null })

  useEffect(() => {
    let active = true
    async function load() {
      let authenticated = false
      try {
        authenticated = await initKeycloak()
      } catch (error) {
        // Keycloak không truy cập được: vẫn cho xem như Khách.
        if (active) setState({ ready: true, authenticated: false, user: null, error })
        return
      }
      let user = null
      let error = null
      if (authenticated) {
        try {
          user = (await client.get('/api/me')).data
        } catch (e) {
          error = e
        }
      }
      if (active) setState({ ready: true, authenticated, user, error })
    }
    load()
    return () => {
      active = false
    }
  }, [])

  const login = useCallback(() => keycloak.login({ redirectUri: window.location.href }), [])
  const register = useCallback(() => keycloak.register({ redirectUri: window.location.href }), [])
  const logout = useCallback(() => keycloak.logout({ redirectUri: window.location.origin }), [])

  const value = useMemo(() => ({ ...state, login, logout, register }), [state, login, logout, register])

  if (!state.ready) {
    return (
      <div style={{ display: 'grid', placeItems: 'center', height: '100%' }}>
        <Spin size="large" />
      </div>
    )
  }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

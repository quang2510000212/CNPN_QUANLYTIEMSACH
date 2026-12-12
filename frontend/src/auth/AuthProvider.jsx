import { useCallback, useEffect, useMemo, useState } from 'react'
import { Spin } from 'antd'
import keycloak, { initKeycloak } from './keycloak.js'
import { AuthContext } from './AuthContext.js'

export default function AuthProvider({ children }) {
  const [state, setState] = useState({ ready: false, authenticated: false, error: null })

  useEffect(() => {
    let active = true
    initKeycloak()
      .then((authenticated) => {
        if (active) setState({ ready: true, authenticated, error: null })
      })
      .catch((error) => {
        // Keycloak không truy cập được: vẫn cho xem như Khách.
        if (active) setState({ ready: true, authenticated: false, error })
      })
    return () => {
      active = false
    }
  }, [])

  const login = useCallback(() => keycloak.login({ redirectUri: window.location.href }), [])
  const logout = useCallback(() => keycloak.logout({ redirectUri: window.location.origin }), [])

  const value = useMemo(() => ({ ...state, login, logout }), [state, login, logout])

  if (!state.ready) {
    return (
      <div style={{ display: 'grid', placeItems: 'center', height: '100%' }}>
        <Spin size="large" />
      </div>
    )
  }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

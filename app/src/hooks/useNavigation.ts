import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router'

export type Screen = 'create' | 'manage'

export function useNavigation() {
  const location = useLocation()
  const routerNavigate = useNavigate()
  const screen: Screen = location.pathname === '/manage' ? 'manage' : 'create'
  const [menuOpen, setMenuOpen] = useState(false)

  useEffect(() => {
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setMenuOpen(false)
    }
    document.addEventListener('keydown', closeOnEscape)
    return () => document.removeEventListener('keydown', closeOnEscape)
  }, [])

  const navigate = (nextScreen: Screen) => {
    routerNavigate(nextScreen === 'manage' ? '/manage' : '/')
    setMenuOpen(false)
  }

  return { screen, menuOpen, setMenuOpen, navigate }
}

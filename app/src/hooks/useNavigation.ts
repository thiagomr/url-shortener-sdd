import { useEffect, useState } from 'react'

export type Screen = 'create' | 'manage'

export function useNavigation() {
  const [screen, setScreen] = useState<Screen>('create')
  const [menuOpen, setMenuOpen] = useState(false)

  useEffect(() => {
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setMenuOpen(false)
    }
    document.addEventListener('keydown', closeOnEscape)
    return () => document.removeEventListener('keydown', closeOnEscape)
  }, [])

  const navigate = (nextScreen: Screen) => {
    setScreen(nextScreen)
    setMenuOpen(false)
  }

  return { screen, menuOpen, setMenuOpen, navigate }
}

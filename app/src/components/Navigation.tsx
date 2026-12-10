import type { Screen } from '../hooks/useNavigation'

type Props = {
  screen: Screen
  menuOpen: boolean
  setMenuOpen: (open: boolean) => void
  navigate: (screen: Screen) => void
}

export function Navigation({ screen, menuOpen, setMenuOpen, navigate }: Props) {
  return (
    <header className="topbar">
      <div className="topbar-inner">
        <button className="brand" type="button" onClick={() => navigate('create')} aria-label="Shortly home">
          <span className="brand-mark" aria-hidden="true">↗</span> Shortly
        </button>
        <nav id="primary-navigation" className={`main-nav ${menuOpen ? 'is-open' : ''}`} aria-label="Primary navigation">
          <button className={screen === 'create' ? 'nav-item active' : 'nav-item'} type="button" aria-current={screen === 'create' ? 'page' : undefined} onClick={() => navigate('create')}>Create URL</button>
          <button className={screen === 'manage' ? 'nav-item active' : 'nav-item'} type="button" aria-current={screen === 'manage' ? 'page' : undefined} onClick={() => navigate('manage')}>Manage URLs</button>
        </nav>
        <button className="menu-toggle" type="button" aria-expanded={menuOpen} aria-controls="primary-navigation" aria-label="Toggle navigation" onClick={() => setMenuOpen(!menuOpen)}>☰</button>
        <span className="avatar" aria-hidden="true">TM</span>
      </div>
    </header>
  )
}

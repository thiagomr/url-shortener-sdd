import './App.css'
import { CreateUrlPage } from './components/CreateUrlPage'
import { ManageUrlsPage } from './components/ManageUrlsPage'
import { Navigation } from './components/Navigation'
import { useNavigation } from './hooks/useNavigation'
import { useUrlCollection } from './hooks/useUrlCollection'
import { Navigate, Route, Routes } from 'react-router'

function App() {
  const navigation = useNavigation()
  const { links, addLink, refresh, isLoading, error } = useUrlCollection()

  return (
    <div className="app-shell">
      <Navigation {...navigation} />
      <main className="page-content">
        <Routes>
          <Route path="/" element={<CreateUrlPage links={links} onCreated={addLink} onManage={() => navigation.navigate('manage')} />} />
          <Route path="/manage" element={<ManageUrlsPage links={links} onCreate={() => navigation.navigate('create')} onRefresh={refresh} isLoading={isLoading} error={error} />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </div>
  )
}

export default App

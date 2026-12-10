import './App.css'
import { CreateUrlPage } from './components/CreateUrlPage'
import { ManageUrlsPage } from './components/ManageUrlsPage'
import { Navigation } from './components/Navigation'
import { useNavigation } from './hooks/useNavigation'
import { useUrlCollection } from './hooks/useUrlCollection'

function App() {
  const navigation = useNavigation()
  const { links, addLink } = useUrlCollection()

  return (
    <div className="app-shell">
      <Navigation {...navigation} />
      <main className="page-content">
        {navigation.screen === 'create'
          ? <CreateUrlPage links={links} onCreated={addLink} onManage={() => navigation.navigate('manage')} />
          : <ManageUrlsPage links={links} onCreate={() => navigation.navigate('create')} />}
      </main>
    </div>
  )
}

export default App

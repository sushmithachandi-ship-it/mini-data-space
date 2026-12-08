import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, CONNECTOR_KEYS, ConnectorKey, HOST_PORTS } from './api'
import { ProviderPanel } from './ProviderPanel'
import { ConsumerPanel } from './ConsumerPanel'
import { MessageLogPanel } from './MessageLogPanel'

export default function App() {
  const queryClient = useQueryClient()
  // Changing this key remounts the panels, which clears their local state (catalog, transfer results).
  const [demoRun, setDemoRun] = useState(0)

  const reset = useMutation({
    mutationFn: () => Promise.all(CONNECTOR_KEYS.map((c) => api.reset(c))),
    onSettled: () => {
      setDemoRun((n) => n + 1)
      queryClient.invalidateQueries()
    },
  })

  return (
    <div className="page">
      <header className="header">
        <div>
          <h1>Mini Data Space</h1>
          <p className="subtitle">
            Learning prototype: three companies, three connectors, three databases, <strong>no central server</strong>.
          </p>
        </div>
        <button className="btn ghost" onClick={() => reset.mutate()} disabled={reset.isPending}>
          {reset.isPending ? 'Resetting…' : 'Reset demo'}
        </button>
      </header>

      <section className="network">
        <ConnectorCard connector="supplier" role="Provider" />
        <div className="network-arrows">
          <span>⇄ HTTP, connector to connector</span>
        </div>
        <div className="network-consumers">
          <ConnectorCard connector="bmw" role="Consumer" />
          <ConnectorCard connector="startup" role="Consumer" />
        </div>
      </section>

      <main className="columns" key={demoRun}>
        <ProviderPanel />
        <ConsumerPanel />
      </main>

      <MessageLogPanel />

      <footer className="footer">
        <h3>What this prototype leaves out (on purpose)</h3>
        <ul>
          <li><strong>Identity:</strong> consumers just claim who they are and their membership. Real connectors prove it with verifiable credentials.</li>
          <li><strong>Policy language:</strong> one hard-coded rule instead of ODRL policies.</li>
          <li><strong>Protocol:</strong> plain JSON instead of the standardised Dataspace Protocol (DSP), and everything is synchronous. Real negotiations are asynchronous.</li>
          <li><strong>Data plane:</strong> the data comes back in the same HTTP response. Real connectors move data through a separate data plane.</li>
        </ul>
      </footer>
    </div>
  )
}

function ConnectorCard({ connector, role }: { connector: ConnectorKey; role: 'Provider' | 'Consumer' }) {
  const me = useQuery({
    queryKey: ['me', connector],
    queryFn: () => api.me(connector),
    // Keep retrying while the connector is still starting up.
    refetchInterval: (query) => (query.state.status === 'success' ? false : 3000),
  })

  return (
    <div className={`node ${role.toLowerCase()}`}>
      <div className="node-top">
        <span className={`dot ${me.isSuccess ? 'online' : 'offline'}`} />
        <span className="node-role">{role} connector</span>
      </div>
      <div className="node-name">{me.data?.participantName ?? connector}</div>
      <div className="node-meta">
        {me.data ? (
          me.data.memberships.length > 0 ? (
            <span className="badge ok">member: {me.data.memberships.join(', ')}</span>
          ) : (
            <span className="badge neutral">no membership</span>
          )
        ) : (
          <span className="badge neutral">starting…</span>
        )}
        <span className="mono muted">:{HOST_PORTS[connector]} · own Postgres</span>
      </div>
    </div>
  )
}

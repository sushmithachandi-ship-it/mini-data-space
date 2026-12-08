import { useQuery } from '@tanstack/react-query'
import { api } from './api'

/** Every HTTP call that reached the provider's PROTOCOL API, i.e. traffic between companies. */
export function MessageLogPanel() {
  const messages = useQuery({
    queryKey: ['messages', 'supplier'],
    queryFn: () => api.messages('supplier'),
    refetchInterval: 2000,
  })

  return (
    <section className="panel log">
      <div className="panel-head">
        <h2>Messages Supplier A's connector received</h2>
        <p className="muted">Each line is one HTTP call from another company's connector to the provider's protocol API.</p>
      </div>
      {messages.data?.length ? (
        <table>
          <thead>
            <tr><th>Time</th><th>From</th><th>Call</th><th>Status</th><th>What happened</th></tr>
          </thead>
          <tbody>
            {messages.data.map((m) => (
              <tr key={m.id}>
                <td className="mono">{new Date(m.createdAt).toLocaleTimeString()}</td>
                <td>{m.fromParticipant}</td>
                <td className="mono">{m.method} {m.path}</td>
                <td><span className={`badge ${m.status < 300 ? 'ok' : 'bad'}`}>{m.status}</span></td>
                <td>{m.summary}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <p className="muted small">No messages yet.</p>
      )}
    </section>
  )
}

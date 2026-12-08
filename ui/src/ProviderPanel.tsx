import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, Policy } from './api'
import { PolicyBadge, StateBadge, shortId } from './ui'

const DEFAULT_CONTENT = JSON.stringify(
  { productId: 'CELL-A-2026', pcf: 61.2, unit: 'kg CO2e per kWh', method: 'cradle-to-gate' },
  null,
  2,
)

export function ProviderPanel() {
  const queryClient = useQueryClient()
  const [name, setName] = useState('Battery PCF, Cell Type A')
  const [description, setDescription] = useState('Product carbon footprint (CO₂) of a battery cell')
  const [content, setContent] = useState(DEFAULT_CONTENT)
  const [policy, setPolicy] = useState<Policy>('CATENA_X_MEMBERS_ONLY')

  const offers = useQuery({ queryKey: ['offers', 'supplier'], queryFn: () => api.offers('supplier') })
  const negotiations = useQuery({ queryKey: ['negotiations', 'supplier'], queryFn: () => api.negotiations('supplier') })

  const publish = useMutation({
    mutationFn: () => api.publishOffer('supplier', { name, description, content, policy }),
    onSuccess: () => queryClient.invalidateQueries(),
  })

  const received = (negotiations.data ?? []).filter((n) => n.role === 'PROVIDER')

  return (
    <section className="panel provider">
      <div className="panel-head">
        <span className="panel-kicker">Provider</span>
        <h2>Supplier A GmbH</h2>
        <p className="muted">Owns the CO₂ data and decides who gets it.</p>
      </div>

      <div className="step">
        <div className="step-title"><span className="step-no">1</span> Publish data with a rule</div>
        <label>Asset name<input value={name} onChange={(e) => setName(e.target.value)} /></label>
        <label>Description<input value={description} onChange={(e) => setDescription(e.target.value)} /></label>
        <label>
          Data (stays private until there is a contract)
          <textarea rows={6} className="mono" value={content} onChange={(e) => setContent(e.target.value)} />
        </label>
        <label>
          Policy
          <select value={policy} onChange={(e) => setPolicy(e.target.value as Policy)}>
            <option value="CATENA_X_MEMBERS_ONLY">Catena-X members only</option>
            <option value="OPEN">Open to everyone</option>
          </select>
        </label>
        <button className="btn primary" onClick={() => publish.mutate()} disabled={publish.isPending || !name}>
          {publish.isPending ? 'Publishing…' : 'Publish offer'}
        </button>
        {publish.isError && <p className="error">{publish.error.message}</p>}
      </div>

      <div className="step">
        <div className="step-title">Published offers</div>
        {offers.data?.length ? (
          <ul className="list">
            {offers.data.map((o) => (
              <li key={o.offerId}>
                <div className="row">
                  <strong>{o.assetName}</strong>
                  <PolicyBadge policy={o.policy} label={o.policyLabel} />
                </div>
                <div className="mono muted small">offer {shortId(o.offerId)}</div>
              </li>
            ))}
          </ul>
        ) : (
          <p className="muted small">Nothing published yet.</p>
        )}
      </div>

      <div className="step">
        <div className="step-title">Contract requests received <span className="muted small">(provider's database)</span></div>
        {received.length ? (
          <table>
            <thead>
              <tr><th>From</th><th>Asset</th><th>State</th><th>Agreement</th></tr>
            </thead>
            <tbody>
              {received.map((n) => (
                <tr key={n.id} title={n.reason ?? ''}>
                  <td>{n.counterpartyId}</td>
                  <td>{n.assetName}</td>
                  <td><StateBadge state={n.state} /></td>
                  <td className="mono">{n.agreementId ? shortId(n.agreementId) : '–'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <p className="muted small">No requests yet.</p>
        )}
      </div>
    </section>
  )
}

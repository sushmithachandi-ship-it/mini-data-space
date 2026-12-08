import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, CatalogEntry, ConnectorKey, PROVIDER_URL, TransferResult } from './api'
import { PolicyBadge, StateBadge, shortId } from './ui'

const CONSUMERS: { key: ConnectorKey; label: string }[] = [
  { key: 'bmw', label: 'BMW (Catena-X member)' },
  { key: 'startup', label: 'Startup GmbH (not a member)' },
]

export function ConsumerPanel() {
  const [active, setActive] = useState<ConnectorKey>('bmw')

  return (
    <section className="panel consumer">
      <div className="panel-head">
        <span className="panel-kicker">Consumer</span>
        <div className="tabs">
          {CONSUMERS.map((c) => (
            <button key={c.key} className={`tab ${active === c.key ? 'active' : ''}`} onClick={() => setActive(c.key)}>
              {c.label}
            </button>
          ))}
        </div>
        <p className="muted">Wants the data. Can only ask; the provider decides.</p>
      </div>
      {/* Both consumers stay mounted so each keeps its own state. */}
      {CONSUMERS.map((c) => (
        <div key={c.key} hidden={active !== c.key}>
          <ConsumerView connector={c.key} />
        </div>
      ))}
    </section>
  )
}

function ConsumerView({ connector }: { connector: ConnectorKey }) {
  const queryClient = useQueryClient()
  const [transfer, setTransfer] = useState<(TransferResult & { assetLabel: string }) | null>(null)

  const catalog = useMutation({ mutationFn: () => api.catalog(connector, PROVIDER_URL) })
  const negotiations = useQuery({ queryKey: ['negotiations', connector], queryFn: () => api.negotiations(connector) })

  const negotiate = useMutation({
    mutationFn: (offer: CatalogEntry) =>
      api.negotiate(connector, {
        providerUrl: PROVIDER_URL,
        providerId: catalog.data!.participantId,
        offerId: offer.offerId,
        assetName: offer.assetName,
      }),
    onSettled: () => queryClient.invalidateQueries(),
  })

  const requestData = useMutation({
    mutationFn: (args: { offerId: string; agreementId: string | null; assetLabel: string }) =>
      api.transfer(connector, { providerUrl: PROVIDER_URL, offerId: args.offerId, agreementId: args.agreementId }),
    onSuccess: (result, args) => setTransfer({ ...result, assetLabel: args.assetLabel }),
    onSettled: () => queryClient.invalidateQueries(),
  })

  const mine = (negotiations.data ?? []).filter((n) => n.role === 'CONSUMER')

  return (
    <>
      <div className="step">
        <div className="step-title"><span className="step-no">2</span> Discover: fetch the provider's catalog</div>
        <button className="btn secondary" onClick={() => catalog.mutate()} disabled={catalog.isPending}>
          {catalog.isPending ? 'Asking…' : 'Fetch catalog from Supplier A'}
        </button>
        <p className="muted small mono">GET {PROVIDER_URL}/protocol/catalog</p>
        {catalog.isError && <p className="error">{catalog.error.message}</p>}
        {catalog.data && (
          catalog.data.offers.length ? (
            <ul className="list">
              {catalog.data.offers.map((o) => (
                <li key={o.offerId}>
                  <div className="row">
                    <strong>{o.assetName}</strong>
                    <PolicyBadge policy={o.policy} label={o.policyLabel} />
                  </div>
                  <div className="muted small">{o.description}</div>
                  <div className="row gap">
                    <button className="btn primary small" onClick={() => negotiate.mutate(o)} disabled={negotiate.isPending}>
                      Negotiate contract
                    </button>
                    <button
                      className="btn danger-ghost small"
                      onClick={() => requestData.mutate({ offerId: o.offerId, agreementId: null, assetLabel: o.assetName })}
                    >
                      Request data without contract
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <p className="muted small">The provider has not published anything yet.</p>
          )
        )}
      </div>

      <div className="step">
        <div className="step-title"><span className="step-no">3</span> Contract negotiations <span className="muted small">(consumer's database)</span></div>
        {negotiate.isError && <p className="error">{negotiate.error.message}</p>}
        {mine.length ? (
          <ul className="list">
            {mine.map((n) => (
              <li key={n.id}>
                <div className="row">
                  <strong>{n.assetName}</strong>
                  <StateBadge state={n.state} />
                </div>
                <div className="muted small">{n.reason}</div>
                {n.agreementId && (
                  <div className="row gap">
                    <span className="mono small">agreement {shortId(n.agreementId)}</span>
                    <button
                      className="btn primary small"
                      onClick={() => requestData.mutate({ offerId: n.offerId, agreementId: n.agreementId, assetLabel: n.assetName })}
                    >
                      <span className="step-no inline">4</span> Transfer data
                    </button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        ) : (
          <p className="muted small">No negotiations yet.</p>
        )}
      </div>

      {transfer && (
        <div className={`result ${transfer.success ? 'ok' : 'denied'}`}>
          {transfer.success ? (
            <>
              <div className="result-title">✓ Data received: {transfer.assetName}</div>
              <pre className="mono">{prettyJson(transfer.content)}</pre>
            </>
          ) : (
            <>
              <div className="result-title">✕ {transfer.status} Access denied: {transfer.assetLabel}</div>
              <div>The provider's connector said: <em>{transfer.error}</em></div>
            </>
          )}
        </div>
      )}
      {requestData.isError && <p className="error">{requestData.error.message}</p>}
    </>
  )
}

function prettyJson(text?: string) {
  try {
    return JSON.stringify(JSON.parse(text ?? ''), null, 2)
  } catch {
    return text
  }
}

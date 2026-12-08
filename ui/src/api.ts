// Types mirror the Kotlin data classes in connector/src/main/kotlin/.

export type Policy = 'OPEN' | 'CATENA_X_MEMBERS_ONLY'
export type NegotiationState = 'REQUESTED' | 'FINALIZED' | 'TERMINATED'

export interface ParticipantInfo {
  participantId: string
  participantName: string
  memberships: string[]
}

export interface OfferView {
  offerId: string
  assetName: string
  description: string
  content: string
  policy: Policy
  policyLabel: string
}

export interface CatalogEntry {
  offerId: string
  assetId: string
  assetName: string
  description: string
  policy: Policy
  policyLabel: string
}

export interface Catalog {
  participantId: string
  participantName: string
  offers: CatalogEntry[]
}

export interface Negotiation {
  id: string
  role: 'PROVIDER' | 'CONSUMER'
  counterpartyId: string
  offerId: string
  assetName: string
  state: NegotiationState
  agreementId: string | null
  reason: string | null
  createdAt: string
}

export interface MessageLog {
  id: string
  fromParticipant: string
  method: string
  path: string
  status: number
  summary: string
  createdAt: string
}

export interface TransferResult {
  success: boolean
  status: number
  assetName?: string
  content?: string
  error?: string
}

/** Each browser call goes to ONE company's own connector: /api/<connector>/... (routed by nginx / vite). */
export type ConnectorKey = 'supplier' | 'bmw' | 'startup'
export const CONNECTOR_KEYS: ConnectorKey[] = ['supplier', 'bmw', 'startup']
export const HOST_PORTS: Record<ConnectorKey, number> = { supplier: 8081, bmw: 8082, startup: 8083 }

/** How consumer connectors reach the provider connector inside the Docker network. */
export const PROVIDER_URL = 'http://connector-supplier:8080'

async function call<T>(connector: ConnectorKey, path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`/api/${connector}${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json' },
  })
  const text = await res.text()
  if (!res.ok) throw new Error(`${res.status}: ${text || res.statusText}`)
  return (text ? JSON.parse(text) : undefined) as T
}

const post = (body?: unknown): RequestInit => ({ method: 'POST', body: body ? JSON.stringify(body) : undefined })

export const api = {
  me: (c: ConnectorKey) => call<ParticipantInfo>(c, '/management/me'),
  offers: (c: ConnectorKey) => call<OfferView[]>(c, '/management/offers'),
  publishOffer: (c: ConnectorKey, body: { name: string; description: string; content: string; policy: Policy }) =>
    call<OfferView>(c, '/management/offers', post(body)),
  catalog: (c: ConnectorKey, providerUrl: string) =>
    call<Catalog>(c, `/management/catalog?providerUrl=${encodeURIComponent(providerUrl)}`),
  negotiate: (c: ConnectorKey, body: { providerUrl: string; providerId: string; offerId: string; assetName: string }) =>
    call<Negotiation>(c, '/management/negotiations', post(body)),
  negotiations: (c: ConnectorKey) => call<Negotiation[]>(c, '/management/negotiations'),
  transfer: (c: ConnectorKey, body: { providerUrl: string; offerId: string; agreementId: string | null }) =>
    call<TransferResult>(c, '/management/transfers', post(body)),
  messages: (c: ConnectorKey) => call<MessageLog[]>(c, '/management/messages'),
  reset: (c: ConnectorKey) => call<void>(c, '/management/reset', post()),
}

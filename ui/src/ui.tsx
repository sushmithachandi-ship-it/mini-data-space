import { NegotiationState, Policy } from './api'

export const shortId = (id: string) => id.slice(0, 8)

export function StateBadge({ state }: { state: NegotiationState }) {
  const kind = state === 'FINALIZED' ? 'ok' : state === 'TERMINATED' ? 'bad' : 'pending'
  return <span className={`badge ${kind}`}>{state}</span>
}

export function PolicyBadge({ policy, label }: { policy: Policy; label: string }) {
  return <span className={`badge ${policy === 'OPEN' ? 'neutral' : 'policy'}`}>{label}</span>
}

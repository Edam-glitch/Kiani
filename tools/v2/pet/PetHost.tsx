import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { PetScene } from './scene/PetScene'
import { THEME_BY_ID } from './data/themes'
import { getMood, type CareAction, type GrowthStageId, type PetNeeds, type ThemeId } from './game/types'

type HostState = {
  needs: PetNeeds
  action: CareAction | null
  nonce: number
  stage: GrowthStageId
  theme: ThemeId
  active: boolean
  reducedMotion: boolean
}
const initial: HostState = {
  needs: { hunger: 80, joy: 80, hygiene: 80, energy: 80, health: 80 },
  action: null, nonce: 0, stage: 'seedling', theme: 'sakura',
  active: true, reducedMotion: false,
}
declare global {
  interface Window { kianiPetUpdate?: (state: HostState) => void; kianiPetPending?: HostState }
}
function Host() {
  const [state, setState] = useState(initial)
  const [visible, setVisible] = useState(!document.hidden)
  useEffect(() => {
    window.kianiPetUpdate = setState
    if (window.kianiPetPending) setState(window.kianiPetPending)
    const visibility = () => setVisible(!document.hidden)
    document.addEventListener('visibilitychange', visibility)
    return () => {
      delete window.kianiPetUpdate
      document.removeEventListener('visibilitychange', visibility)
    }
  }, [])
  return <PetScene
    theme={THEME_BY_ID[state.theme]}
    mood={getMood(state.needs)}
    lastAction={state.action}
    actionNonce={state.nonce}
    reducedMotion={state.reducedMotion}
    compact={true}
    personality="gentle"
    growthStage={state.stage}
    incidentId={null}
    wearableId={null}
    roomItemId={null}
    active={state.active && visible}
    onPlay={() => {}}
  />
}
createRoot(document.getElementById('root')!).render(<Host />)

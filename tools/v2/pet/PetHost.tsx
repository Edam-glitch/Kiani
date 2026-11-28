import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { PetScene } from './scene/PetScene'
import { KianiRoomDecor, KianiFoodProp, type Room } from './KianiRoomDecor'
import { THEME_BY_ID } from './data/themes'
import { getMood, type CareAction, type GrowthStageId, type PetNeeds, type ThemeId, type KeepsakeId } from './game/types'

type HostState = {
  room: Room
  food: string | null
  wearable: KeepsakeId | null
  decor: KeepsakeId | null
  needs: PetNeeds
  action: CareAction | null
  nonce: number
  stage: GrowthStageId
  theme: ThemeId
  active: boolean
  reducedMotion: boolean
}
const initial: HostState = {
  room: 'home', food: null, wearable: null, decor: null,
  needs: { hunger: 80, joy: 80, hygiene: 80, energy: 80, health: 80 },
  action: null, nonce: 0, stage: 'seedling', theme: 'sakura',
  active: true, reducedMotion: false,
}
declare global {
  interface Window { kianiPetUpdate?: (state: HostState) => void; kianiPetPending?: HostState }
}
function Host() {
  const [state, setState] = useState(initial)
  const [available, setAvailable] = useState<string[]>([])
  useEffect(() => { fetch('./models/catalog.json').then(r => r.ok ? r.json() : []).then(v => { if (Array.isArray(v)) setAvailable(v.filter(x => typeof x === 'string')) }).catch(() => {}) }, [])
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
    roomDecor={available.length ? <KianiRoomDecor room={state.room} available={available}/> : undefined}
    foodDecor={state.food && available.includes(state.food) ? <KianiFoodProp food={state.food} available={available}/> : undefined}
    theme={THEME_BY_ID[state.theme]}
    mood={getMood(state.needs)}
    lastAction={state.action}
    actionNonce={state.nonce}
    reducedMotion={state.reducedMotion}
    compact={true}
    personality="gentle"
    growthStage={state.stage}
    incidentId={null}
    wearableId={state.wearable}
    roomItemId={state.decor}
    active={state.active && visible}
    onPlay={() => {}}
  />
}
createRoot(document.getElementById('root')!).render(<Host />)

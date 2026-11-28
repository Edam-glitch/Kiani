import { Component, Suspense, useMemo, type ReactNode } from 'react'
import { useGLTF } from '@react-three/drei'
import { Box3, Vector3 } from 'three'

export type Room = 'home' | 'bath' | 'school' | 'park' | 'gym' | 'bedroom'

type Placement = { model: string; at: [number, number, number]; size: number; turn?: number }
const rooms: Record<Room, Placement[]> = {
  home: [{model:'table',at:[-1.8,-.84,-.5],size:1.1},{model:'sofa',at:[1.75,-.84,-.8],size:1.6}],
  bath: [{model:'bath',at:[-1.65,-.84,-.7],size:1.55},{model:'sink',at:[1.8,-.84,-.7],size:1.25}],
  school: [{model:'desk',at:[-1.65,-.84,-.5],size:1.35},{model:'chair',at:[1.6,-.84,-.5],size:1.1,turn:-.4}],
  park: [{model:'tree',at:[-2,-.84,-1.1],size:2.5},{model:'bench',at:[1.7,-.84,-.5],size:1.3},{model:'bush',at:[2.2,-.84,-1.3],size:.65}],
  gym: [{model:'bench',at:[-1.7,-.84,-.6],size:1.3}],
  bedroom: [{model:'bed',at:[-1.65,-.84,-.6],size:1.8},{model:'table',at:[1.7,-.84,-.6],size:.9}],
}
class ModelBoundary extends Component<{children:ReactNode},{failed:boolean}> {
  state={failed:false}
  static getDerivedStateFromError(){return {failed:true}}
  render(){return this.state.failed?null:this.props.children}
}
function Model({model,at,size,turn=0}:Placement){
  const {scene}=useGLTF('./models/'+model+'.glb',false,false)
  const fitted=useMemo(()=>{
    const copy=scene.clone(true)
    const box=new Box3().setFromObject(copy)
    const dimensions=box.getSize(new Vector3())
    const center=box.getCenter(new Vector3())
    const scale=size/Math.max(dimensions.x,dimensions.y,dimensions.z,.001)
    copy.position.sub(new Vector3(center.x,box.min.y,center.z))
    return {copy,scale}
  },[scene,size])
  return <group position={at} rotation={[0,turn,0]} scale={fitted.scale}><primitive object={fitted.copy}/></group>
}
export function KianiRoomDecor({room,available}:{room:Room;available:string[]}){
  const placements=rooms[room]
  return <>{placements.filter(p=>available.includes(p.model)).map((p,i)=>
    <ModelBoundary key={room+':'+p.model+':'+i}><Suspense fallback={null}><Model {...p}/></Suspense></ModelBoundary>)}</>
}

export function KianiFoodProp({food,available}:{food:string;available:string[]}) {
  if (!available.includes(food)) return null
  return <ModelBoundary key={food}><Suspense fallback={null}><Model model={food} at={[.52,.14,.7]} size={.36}/></Suspense></ModelBoundary>
}

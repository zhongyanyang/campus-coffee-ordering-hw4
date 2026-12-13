import { ref, computed } from 'vue'
import { router } from './router'
import type { Menu, Order, Draft, Snapshot } from './types'

const savedClient=localStorage.getItem('coffee.client')
export const clientId=savedClient || crypto.randomUUID()
localStorage.setItem('coffee.client',clientId)
export const menu=ref<Menu>({recipes:[],options:[]})
export const order=ref<Order|null>(null)
export const busy=ref(false)
export const connected=ref(true)
export const menuError=ref('')
export const problem=ref({code:'',message:'',recipeId:''})
export const activeOrder=ref(localStorage.getItem('coffee.order')||'')
export const money=(fee:number)=>(fee/100).toFixed(2)
export const summary=(item:Snapshot)=>[item.sizeLabel,item.sweetness,item.temperature,...item.extras.map(x=>x.label)].join(' · ')
export const waiting=computed(()=>order.value && ['PAYMENT_PROCESSING','CANCEL_PENDING','COMPENSATING'].includes(order.value.state))
class ApiError extends Error { constructor(public code:string,message:string){super(message)} }
async function api<T>(path:string,init:RequestInit={}):Promise<T> {
  let response:Response
  try {response=await fetch('/api'+path,{...init,headers:{'Content-Type':'application/json','X-Client-Id':clientId,...init.headers},signal:AbortSignal.timeout(45000)})}
  catch {throw new ApiError('NETWORK_ERROR','暂时无法连接服务，请检查连接后重试')}
  let data
  try{data=await response.json()}catch{throw new ApiError('SERVICE_UNAVAILABLE','服务正在启动或暂不可用，请稍后重试')}
  if(!response.ok)throw new ApiError(data.code||'REQUEST_FAILED',data.message||'请求失败，请重试')
  connected.value=true;return data
}
export async function loadMenu(){try{menu.value=await api<Menu>('/menu');menuError.value=''}catch(e){menuError.value=(e as Error).message}}
export function goOrder(o:Order){
  const suffix=['PAID','MAKING'].includes(o.state)?'progress':o.state==='COMPLETED'?'done':['PENDING_PAYMENT','PAYMENT_PROCESSING'].includes(o.state)?'pay':'problem'
  router.replace('/order/'+o.orderNo+'/'+suffix)
}
function apply(o:Order,navigate=false){
  order.value=o;activeOrder.value=o.orderNo;localStorage.setItem('coffee.order',o.orderNo)
  if(navigate)goOrder(o)
  else if(router.currentRoute.value.path.startsWith('/order/'+o.orderNo+'/') && !['PENDING_PAYMENT','PAYMENT_FAILED'].includes(o.state))goOrder(o)
}
export async function loadOrder(no:string,navigate=false){
  try {apply(await api<Order>('/orders/'+encodeURIComponent(no)),navigate)}
  catch(e){connected.value=false;if((e as ApiError).code==='NOT_FOUND'){clearOrder();showProblem(e)}}
}
export function showProblem(e:unknown,recipeId=''){
  const err=e as ApiError;problem.value={code:err.code||'ERROR',message:err.message||'操作暂时无法完成',recipeId}
  router.push(order.value?'/order/'+order.value.orderNo+'/problem':'/problem')
}
export async function createOrder(draft:Draft){
  if(busy.value)return;busy.value=true
  const serialized=JSON.stringify(draft)
  let saved:{draft:string;key:string}|null=null
  try{saved=JSON.parse(sessionStorage.getItem('coffee.submission')||'null')}catch{/* Ignore stale session metadata. */}
  const key=saved?.draft===serialized?saved.key:crypto.randomUUID()
  sessionStorage.setItem('coffee.submission',JSON.stringify({draft:serialized,key}))
  try{apply(await api<Order>('/orders',{method:'POST',headers:{'Idempotency-Key':key},body:serialized}),true);problem.value={code:'',message:'',recipeId:''}}
  catch(e){showProblem(e,draft.recipeId)}finally{busy.value=false}
}
export async function pay(authCode:string){
  if(!order.value||busy.value)return;busy.value=true
  try{problem.value={code:'',message:'',recipeId:''};apply(await api<Order>('/orders/'+order.value.orderNo+'/payments',{method:'POST',body:JSON.stringify({authCode})}),true)}
  catch(e){await loadOrder(order.value.orderNo);showProblem(e)}finally{busy.value=false}
}
export async function cancel(){
  if(!order.value||busy.value)return;busy.value=true
  try{problem.value={code:'',message:'',recipeId:''};apply(await api<Order>('/orders/'+order.value.orderNo+'/cancel',{method:'POST'}),true)}catch(e){showProblem(e)}finally{busy.value=false}
}
export function clearOrder(){activeOrder.value='';localStorage.removeItem('coffee.order');sessionStorage.removeItem('coffee.submission');order.value=null;problem.value={code:'',message:'',recipeId:''}}
export function home(){clearOrder();router.push('/')}

export async function streamOrder(no:string,signal:AbortSignal){
  while(!signal.aborted){
    try{
      const response=await fetch('/api/orders/'+encodeURIComponent(no)+'/events',{headers:{'X-Client-Id':clientId},signal})
      if(!response.ok||!response.body)throw new Error('stream')
      connected.value=true
      const reader=response.body.getReader(),decoder=new TextDecoder();let buffer=''
      while(!signal.aborted){
        const chunk=await reader.read();if(chunk.done)break
        buffer+=decoder.decode(chunk.value,{stream:true}).replace(/\r\n/g,'\n')
        let end:number
        while((end=buffer.indexOf('\n\n'))>=0){
          const event=buffer.slice(0,end);buffer=buffer.slice(end+2)
          const data=event.split('\n').filter(l=>l.startsWith('data:')).map(l=>l.slice(5).trimStart()).join('\n')
          if(data)apply(JSON.parse(data) as Order)
        }
      }
    }catch{if(signal.aborted)return;connected.value=false}
    await new Promise<void>(resolve=>{const t=setTimeout(resolve,2000);signal.addEventListener('abort',()=>{clearTimeout(t);resolve()},{once:true})})
    if(!signal.aborted)await loadOrder(no)
  }
}

export interface Recipe { id:string; name:string; englishName:string; description:string; basePrice:number; available:boolean; icedAllowed:boolean; version:number; monthlySales:number; color:string }
export interface Option { id:string; category:'SIZE'|'EXTRA'; label:string; description:string; price:number }
export interface Menu { recipes:Recipe[]; options:Option[] }
export interface Draft { recipeId:string; size:string; sweetness:string; temperature:string; extras:string[]; quantity:number }
export interface Snapshot { recipeId:string; recipeName:string; recipeVersion:number; size:string; sizeLabel:string; sweetness:string; temperature:string; extras:Option[]; basePrice:number; sizePrice:number; unitPrice:number; quantity:number }
export type OrderState='PENDING_PAYMENT'|'PAYMENT_PROCESSING'|'PAYMENT_FAILED'|'PAID'|'MAKING'|'COMPLETED'|'CANCEL_PENDING'|'CANCELLED'|'EXPIRED'|'COMPENSATING'|'REFUNDED'
export interface Order { orderNo:string; item:Snapshot; totalFee:number; state:OrderState; message:string; createdAt:number; expiresAt:number; pickup:string; progress:number; remainingSeconds:number; stage:string; canPay:boolean; canCancel:boolean; paymentConfigured:boolean; demoPayment:boolean }

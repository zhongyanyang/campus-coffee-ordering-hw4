import { createRouter, createWebHistory } from 'vue-router'
import MenuForm from './views/MenuForm.vue'
import CustomizeOrderForm from './views/CustomizeOrderForm.vue'
import PaymentForm from './views/PaymentForm.vue'
import ProgressForm from './views/ProgressForm.vue'
import DoneForm from './views/DoneForm.vue'
import ExceptionForm from './views/ExceptionForm.vue'
export const router=createRouter({history:createWebHistory(),routes:[
  {path:'/',component:MenuForm}, {path:'/customize/:id',component:CustomizeOrderForm},
  {path:'/order/:no/pay',component:PaymentForm}, {path:'/order/:no/progress',component:ProgressForm},
  {path:'/order/:no/done',component:DoneForm}, {path:'/order/:no/problem',component:ExceptionForm},
  {path:'/problem',component:ExceptionForm}, {path:'/:pathMatch(.*)*',redirect:'/'}
],scrollBehavior:()=>({top:0})})

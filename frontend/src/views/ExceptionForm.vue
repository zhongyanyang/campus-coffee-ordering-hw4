<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { AlertCircle, ArrowRight, LoaderCircle, RotateCcw } from 'lucide-vue-next'
import { order,problem,busy,waiting,cancel,home,loadOrder } from '../store'
import PageHeader from '../components/PageHeader.vue'
const router=useRouter()
const message=computed(()=>problem.value.message||order.value?.message||'请稍后重试，或选择其他饮品')
const title=computed(()=>{
 if(problem.value.code==='PAYMENT_NOT_CONFIGURED')return '支付服务尚未就绪'
 if(order.value?.state==='REFUNDED')return '款项已退回'
 if(order.value?.state==='CANCELLED')return '订单已取消'
 if(order.value?.state==='EXPIRED')return '订单已超时'
 if(waiting.value)return '正在处理，请稍候'
 if(problem.value.code==='OUT_OF_STOCK')return '这款饮品暂时售罄'
 return '这次没有顺利完成'
})
function retry(){problem.value={code:'',message:'',recipeId:''};router.replace('/order/'+order.value!.orderNo+'/pay')}
function choose(){home()}
</script>
<template><div class="screen exception-screen"><PageHeader title="温馨提示" subtitle="WE'RE HERE TO HELP"/>
  <section class="exception-body"><div class="exception-symbol"><LoaderCircle v-if="waiting" class="spin" :size="36"/><AlertCircle v-else :size="40" :stroke-width="1.5"/></div><span class="eyebrow">TAKE A LITTLE BREATH</span><h2>{{title}}</h2><p class="exception-message">{{message}}</p><div class="exception-detail"><strong>{{problem.code||order?.state||'提示'}}</strong><p>{{waiting?'我们会持续确认处理结果，无需重复操作。':order?.state==='REFUNDED'?'你可以重新选择喜欢的饮品。':'已保存当前订单信息，你可以按下方选项继续。'}}</p></div>
    <template v-if="waiting"><button class="primary full" :disabled="busy" @click="order&&loadOrder(order.orderNo,true)"><RotateCcw :size="17"/>刷新处理结果</button></template>
    <template v-else-if="order?.canPay"><button class="primary full" @click="retry">返回支付<ArrowRight :size="17"/></button><button class="secondary full" :disabled="busy" @click="cancel">{{busy?'正在取消':'取消本次订单'}}</button></template>
    <template v-else><button class="primary full" @click="choose">改选其他饮品<ArrowRight :size="17"/></button><button class="secondary full" @click="home">返回首页</button></template>
    <p class="quiet-note">如需帮助，请联系现场工作人员</p>
  </section>
</div></template>

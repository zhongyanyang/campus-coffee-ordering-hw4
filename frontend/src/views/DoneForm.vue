<script setup lang="ts">
import { onMounted,onUnmounted,ref } from 'vue'
import { Check, ArrowRight, Coffee } from 'lucide-vue-next'
import {order,home,money} from '../store'
import PageHeader from '../components/PageHeader.vue'
const seconds=ref(8);let timer:ReturnType<typeof setInterval>|undefined
onMounted(()=>{timer=setInterval(()=>{if(--seconds.value<=0)home()},1000)})
onUnmounted(()=>{if(timer)clearInterval(timer)})
</script>
<template><div class="screen done-screen"><PageHeader title="这一杯，属于你" subtitle="ENJOY YOUR LITTLE MOMENT"/>
  <section v-if="order" class="done-body"><div class="success-seal"><Check :size="39" :stroke-width="1.7"/></div><span class="eyebrow">YOUR COFFEE IS READY</span><h2>咖啡好了，请取杯。</h2><p>愿这一杯，为你充满能量。</p><div class="pickup-ticket"><span>请前往取杯口</span><strong>{{order.pickup}}</strong><div class="ticket-rule"/><h3><Coffee :size="17"/>{{order.item.recipeName}} <span>×{{order.item.quantity}}</span></h3><div class="ticket-meta"><span>订单尾号 {{order.orderNo.slice(-8).toUpperCase()}}</span><span>¥{{money(order.totalFee)}}</span></div></div><button class="primary full" @click="home">返回首页<ArrowRight :size="18"/></button><p class="auto-return">{{seconds}} 秒后自动返回首页</p></section><div v-else class="inline-empty">正在读取订单…</div>
</div></template>

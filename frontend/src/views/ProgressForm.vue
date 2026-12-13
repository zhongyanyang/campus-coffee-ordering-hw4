<script setup lang="ts">
import { Check, Coffee, Clock3, MapPin } from 'lucide-vue-next'
import { order, cancel, busy } from '../store'
import PageHeader from '../components/PageHeader.vue'
const stages=['支付成功','准备原料','研磨与萃取','加奶与调味','出杯待取']
function index(){if(!order.value||order.value.state==='PAID')return 0;return stages.indexOf(order.value.stage)}
</script>
<template><div class="screen progress-screen"><PageHeader title="好咖啡，正在路上" subtitle="BREWING SOMETHING GOOD"/>
  <section v-if="order" class="progress-body"><div class="progress-heading"><span class="eyebrow">MADE FRESH, JUST FOR YOU.</span><h2>正在为你制作<span class="animated-dots">…</span></h2><p>{{order.item.recipeName}} · {{order.item.quantity}} 杯</p></div>
    <div class="progress-circle"><svg viewBox="0 0 240 240" aria-hidden="true"><circle cx="120" cy="120" r="108" fill="none" stroke="#e9e0d3" stroke-width="7"/><circle cx="120" cy="120" r="108" fill="none" stroke="#76543d" stroke-width="7" stroke-linecap="round" :stroke-dasharray="679" :stroke-dashoffset="679*(1-order.progress/100)" transform="rotate(-90 120 120)"/></svg><div class="progress-circle-content"><Coffee :size="29" :stroke-width="1.2"/><strong>{{order.progress}}<small>%</small></strong><span>{{order.stage}}</span><p v-if="order.remainingSeconds"><Clock3 :size="12"/>预计剩余 {{order.remainingSeconds}} 秒</p><p v-else>很快就好，请稍候</p></div></div>
    <ol class="stage-list"><li v-for="(s,i) in stages" :key="s" :class="{finished:i<index(),current:i===index()}"><span class="stage-marker"><Check v-if="i<index()" :size="13"/><i v-else-if="i===index()"/></span><div><strong>{{s}}</strong><span v-if="i===index()">{{i===0?'已完成，等待制作':'进行中'}}</span><span v-else-if="i<index()">已完成</span></div><span v-if="i===index()" class="stage-label">NOW</span></li></ol>
    <div class="pickup-note"><MapPin :size="19"/><div>请留意 <strong>{{order.pickup}}</strong> 取杯口<small>完成后会在这里提醒你，别走远。</small></div></div><button v-if="order.canCancel" class="text-button cancel-button" :disabled="busy" @click="cancel">取消订单并退回款项</button><p class="quiet-note">制作中无法取消 · 刷新页面可恢复进度</p>
  </section><div v-else class="inline-empty">正在读取制作进度…</div>
</div></template>

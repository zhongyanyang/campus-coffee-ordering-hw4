<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { CreditCard, LockKeyhole, Clock3, LoaderCircle, ShieldCheck } from 'lucide-vue-next'
import { order,money,summary,pay,cancel,busy,waiting,loadOrder } from '../store'
import PageHeader from '../components/PageHeader.vue'
const code=ref(''),now=ref(Date.now());let timer:ReturnType<typeof setInterval>|undefined;let expired=false
const remaining=computed(()=>Math.max(0,Math.ceil(((order.value?.expiresAt||now.value)-now.value)/1000)))
const countdown=computed(()=>String(Math.floor(remaining.value/60)).padStart(2,'0')+':'+String(remaining.value%60).padStart(2,'0'))
onMounted(()=>{timer=setInterval(()=>{now.value=Date.now();if(remaining.value===0&&order.value&&!expired){expired=true;void loadOrder(order.value.orderNo,true)}},1000)})
onUnmounted(()=>{if(timer)clearInterval(timer);code.value=''})
async function submit(){const value=code.value;code.value='';await pay(value)}
</script>
<template><div class="screen payment-screen"><PageHeader title="确认支付" subtitle="ONE STEP TO YOUR COFFEE"/>
  <section v-if="order" class="payment-body">
    <div class="checkout-amount"><span class="eyebrow">距离好咖啡，只差一步</span><h2><small>¥</small>{{money(order.totalFee)}}</h2><span class="countdown"><Clock3 :size="13"/>{{waiting?'正在确认支付结果':'请在 '+countdown+' 内完成支付'}}</span></div>
    <div class="receipt"><div class="receipt-top"><span class="mini-cup">C.</span><div><h3>{{order.item.recipeName}}</h3><p>{{summary(order.item)}}</p></div><b>×{{order.item.quantity}}</b></div><div class="receipt-bottom"><span>订单编号</span><span>{{order.orderNo.slice(-12).toUpperCase()}}</span></div></div>
    <section class="payment-method"><div class="payment-method-title"><span class="wechat-icon"><CreditCard :size="21"/></span><div><h3>{{order.demoPayment?'本地演示支付':'微信付款码支付'}}</h3><p>{{order.demoPayment?'演示模式，不会产生真实扣款':'使用微信中的数字付款码'}}</p></div><span class="method-check">✓</span></div>
      <form @submit.prevent="submit"><label for="auth-code">{{order.demoPayment?'演示验证码':'付款码'}}</label><input id="auth-code" v-model="code" type="password" inputmode="numeric" pattern="[0-9]{18}" maxlength="18" autocomplete="off" :placeholder="order.demoPayment?'演示输入：任意 18 位数字':'请输入 18 位数字付款码'" :disabled="!!waiting||busy||!order.canPay" required/><p class="input-help">{{order.demoPayment?'测试输入仅用于演示流程，不会连接支付平台':'微信「我 → 服务 → 收付款」查看付款码数字'}}</p><button class="primary full" type="submit" :disabled="code.length!==18||!!waiting||busy||!order.canPay"><LoaderCircle v-if="waiting||busy" class="spin" :size="18"/><LockKeyhole v-else :size="16"/>{{waiting?'支付确认中':busy?'正在提交':order.demoPayment?'模拟支付 ¥'+money(order.totalFee):'确认支付 ¥'+money(order.totalFee)}}</button></form>
    </section>
    <div v-if="waiting" class="processing-note" role="status"><LoaderCircle class="spin" :size="17"/><p>{{order.message}}<small>结果确认前请勿重复付款，页面会自动更新。</small></p></div>
    <p class="secure-note"><ShieldCheck :size="14"/>{{order.demoPayment?'本地演示不会扣款，也不会连接微信':'付款码仅用于本次支付，不会被保存'}}</p>
    <button v-if="order.canCancel" class="text-button cancel-button" :disabled="busy||order.state==='CANCEL_PENDING'" @click="cancel">取消订单</button>
    <p class="quiet-note">支付完成后自动制作，请留意取杯提示</p>
  </section><div v-else class="inline-empty">正在读取订单…</div>
</div></template>

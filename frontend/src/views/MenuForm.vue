<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowUpRight, MapPin, Clock3, ArrowRight, RefreshCw } from 'lucide-vue-next'
import CoffeeArt from '../components/CoffeeArt.vue'
import PageHeader from '../components/PageHeader.vue'
import {menu,menuError,loadMenu,money,activeOrder,loadOrder} from '../store'
const router=useRouter()
const sorted=computed(()=>['americano','latte','cappuccino','mocha','chocolate','tea-latte'].map(id=>menu.value.recipes.find(r=>r.id===id)).filter(r=>!!r))
</script>
<template><div class="screen menu-screen">
  <PageHeader title="校园咖啡" subtitle="一杯好咖啡，一点小确幸"/>
  <section class="menu-body">
    <div class="location-line"><span><MapPin :size="13"/>明德楼 · 3 层</span><span><i class="status-dot"/>1号机营业中</span></div>
    <section class="hero"><div class="hero-copy"><span class="eyebrow">A LITTLE PAUSE, A GOOD CUP.</span><h2>忙里偷闲，<br/>喝杯好的。</h2><p>现磨咖啡 · 按你的口味来</p><span class="hero-tag"><Clock3 :size="12"/>约 30 秒，新鲜出杯</span></div><CoffeeArt kind="hero" color="#b99b79"/></section>
    <button v-if="activeOrder" class="resume-banner" @click="loadOrder(activeOrder,true)"><span>你有一笔订单，点此查看进度</span><ArrowRight :size="16"/></button>
    <div class="section-title"><div><span class="eyebrow">OUR MENU</span><h2>今天，想喝点什么？</h2></div><span>{{sorted.length}} 款饮品</span></div>
    <div v-if="menuError" class="inline-empty"><p>{{menuError}}</p><button class="text-button" @click="loadMenu"><RefreshCw :size="15"/>重新加载</button></div>
    <div v-else-if="!sorted.length" class="menu-grid" aria-label="正在加载菜单"><div v-for="i in 6" :key="i" class="skeleton"/></div>
    <div v-else class="menu-grid">
      <button v-for="(r,i) in sorted" :key="r.id" class="drink-card" :class="{sold:!r.available}" :disabled="!r.available" :aria-label="r.available?'定制'+r.name:r.name+'已售罄'" @click="router.push('/customize/'+r.id)">
        <div class="drink-image" :style="{'--drink-color':r.color}"><span v-if="i===1" class="card-tag">人气之选</span><span v-if="!r.available" class="sold-tag">暂时售罄</span><CoffeeArt :kind="r.id" :color="r.color"/></div>
        <div class="drink-info"><span class="drink-english">{{r.englishName}}</span><h3>{{r.name}}</h3><p>{{r.description}}</p><div class="drink-bottom"><strong><small>¥</small>{{money(r.basePrice).replace('.00','')}}<em>起</em></strong><span v-if="r.available" class="card-arrow"><ArrowUpRight :size="17"/></span><span v-else class="unavailable">补货中</span></div></div>
      </button>
    </div>
    <footer class="menu-footer"><span class="footer-rule"/><span>新鲜现磨 · 用心制作</span><span class="footer-rule"/></footer>
  </section>
</div></template>

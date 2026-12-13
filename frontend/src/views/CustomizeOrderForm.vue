<script setup lang="ts">
import { computed, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Minus, Plus, Check, ArrowRight, SlidersHorizontal } from 'lucide-vue-next'
import { menu, money, createOrder, busy } from '../store'
import type { Draft } from '../types'
import PageHeader from '../components/PageHeader.vue'
import CoffeeArt from '../components/CoffeeArt.vue'
const route=useRoute(),router=useRouter()
const draft=reactive<Draft>({recipeId:String(route.params.id),size:'medium',sweetness:'半糖',temperature:'热',extras:[],quantity:1})
const recipe=computed(()=>menu.value.recipes.find(r=>r.id===draft.recipeId))
const sizes=computed(()=>menu.value.options.filter(x=>x.category==='SIZE'))
const extras=computed(()=>menu.value.options.filter(x=>x.category==='EXTRA'))
const unit=computed(()=>(recipe.value?.basePrice||0)+(sizes.value.find(x=>x.id===draft.size)?.price||0)+extras.value.filter(x=>draft.extras.includes(x.id)).reduce((sum,x)=>sum+x.price,0))
const breakdown=computed(()=>[sizes.value.find(x=>x.id===draft.size),...extras.value.filter(x=>draft.extras.includes(x.id))].filter(x=>x && x.price>0).map(x=>x!.label+' +¥'+money(x!.price).replace('.00','')).join(' · '))
function toggle(id:string){if(draft.extras.includes(id))draft.extras=draft.extras.filter(x=>x!==id);else if(draft.extras.length<2)draft.extras.push(id)}
</script>
<template><div class="screen custom-screen"><PageHeader title="定制你的一杯" subtitle="MAKE IT YOURS" :back="()=>router.push('/')"/>
  <div v-if="recipe" class="custom-body">
    <section class="product-intro"><div><span class="eyebrow">{{recipe.englishName}}</span><h2>{{recipe.name}}</h2><p>{{recipe.description}}</p><span class="base-price">基础价 ¥{{money(recipe.basePrice).replace('.00','')}}</span></div><CoffeeArt :kind="recipe.id" :color="recipe.color"/></section>
    <section class="options-panel">
      <div class="option-group"><div class="option-label"><h3>杯型</h3><span>刚刚好的分量</span></div><div class="size-options"><button v-for="s in sizes" :key="s.id" :class="{selected:draft.size===s.id}" @click="draft.size=s.id"><span>{{s.label}} <small>{{s.description}}</small></span><b>{{s.price?'+¥'+money(s.price).replace('.00',''):'标准'}}</b><Check v-if="draft.size===s.id" :size="15"/></button></div></div>
      <div class="option-group"><div class="option-label"><h3>甜度</h3><span>甜一点，也可以</span></div><div class="segments"><button v-for="s in ['无糖','少糖','半糖','标准']" :key="s" :class="{selected:draft.sweetness===s}" @click="draft.sweetness=s">{{s}}</button></div></div>
      <div class="option-group"><div class="option-label"><h3>温度</h3><span>暖心或清爽</span></div><div class="segments"><button v-for="t in ['冰','常温','热']" :key="t" :disabled="t==='冰'&&!recipe.icedAllowed" :class="{selected:draft.temperature===t}" @click="draft.temperature=t">{{t}}</button></div></div>
      <div class="option-group"><div class="option-label"><h3>加点喜欢的</h3><span>可选，最多 2 项</span></div><div class="extra-grid"><button v-for="e in extras" :key="e.id" :aria-pressed="draft.extras.includes(e.id)" :class="{selected:draft.extras.includes(e.id)}" :disabled="draft.extras.length===2&&!draft.extras.includes(e.id)" @click="toggle(e.id)"><span class="extra-check"><Check v-if="draft.extras.includes(e.id)" :size="12"/><Plus v-else :size="12"/></span><strong>{{e.label}} <b>+¥{{money(e.price).replace('.00','')}}</b></strong><small>{{e.description}}</small></button></div></div>
      <div class="quantity-row"><h3>数量</h3><div class="stepper"><button aria-label="减少数量" :disabled="draft.quantity===1" @click="draft.quantity--"><Minus :size="15"/></button><span>{{draft.quantity}}</span><button aria-label="增加数量" :disabled="draft.quantity===5" @click="draft.quantity++"><Plus :size="15"/></button></div></div>
    </section>
    <p class="quiet-note"><SlidersHorizontal :size="13"/>付款前，还可以回来调整口味</p>
  </div>
  <div v-else class="inline-empty">正在准备饮品信息…</div>
  <footer class="action-bar"><div class="price-summary"><span>合计 <small>共 {{draft.quantity}} 杯</small></span><strong><small>¥</small>{{money(unit*draft.quantity)}}</strong><p>{{breakdown||'按你的喜好，现点现做'}}</p></div><button class="primary" :disabled="busy||!recipe?.available" @click="createOrder({...draft,extras:[...draft.extras]})">{{busy?'正在下单':'去支付'}}<ArrowRight :size="18"/></button></footer>
</div></template>

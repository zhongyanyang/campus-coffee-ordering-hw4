<script setup lang="ts">
import { onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { loadMenu, loadOrder, streamOrder, connected } from './store'
const route=useRoute();let stream:AbortController|undefined;let poll:ReturnType<typeof setInterval>|undefined
watch(()=>route.params.no,async no=>{
  stream?.abort();if(poll)clearInterval(poll)
  if(typeof no==='string'){
    await loadOrder(no,true)
    if(route.params.no!==no)return
    stream=new AbortController();void streamOrder(no,stream.signal)
    poll=setInterval(()=>{void loadOrder(no)},10000)
  }
},{immediate:true})
onMounted(loadMenu)
onUnmounted(()=>{stream?.abort();if(poll)clearInterval(poll)})
</script>
<template>
  <main class="phone-app">
    <div v-if="!connected" class="connection" role="status">连接正在恢复，订单会自动同步</div>
    <router-view v-slot="{ Component }"><transition name="page" mode="out-in"><component :is="Component" :key="route.path"/></transition></router-view>
  </main>
</template>

<script setup lang="ts">
import { ArrowLeft, Coffee } from 'lucide-vue-next'
defineProps<{title:string;subtitle?:string;back?:()=>void}>()
</script>
<template><header class="page-header"><button v-if="back" class="icon-button" aria-label="返回" @click="back"><ArrowLeft :size="22"/></button><span v-else class="brand-icon"><Coffee :size="24"/></span><div><h1>{{title}}</h1><p v-if="subtitle">{{subtitle}}</p></div><span class="header-mark">CAMPUS<br/>COFFEE</span></header></template>

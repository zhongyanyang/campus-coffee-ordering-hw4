<script setup lang="ts">
withDefaults(defineProps<{kind?:string;color?:string;large?:boolean}>(),{kind:'latte',color:'#d6b99d',large:false})
</script>
<template>
  <svg class="coffee-art" :class="{large}" viewBox="0 0 240 200" fill="none" aria-hidden="true">
    <defs>
      <linearGradient :id="'cup-'+kind" x1="65" y1="80" x2="175" y2="172" gradientUnits="userSpaceOnUse"><stop stop-color="#fffdf8"/><stop offset="1" :stop-color="color"/></linearGradient>
      <linearGradient :id="'drink-'+kind" x1="90" y1="64" x2="140" y2="108" gradientUnits="userSpaceOnUse"><stop :stop-color="kind==='americano'?'#483329':kind==='chocolate'?'#694734':'#c29163'"/><stop offset="1" stop-color="#80593e"/></linearGradient>
    </defs>
    <ellipse cx="119" cy="177" rx="78" ry="11" fill="#62452f" opacity=".09"/>
    <ellipse cx="117" cy="164" rx="81" ry="16" fill="#fffaf0" stroke="#ded2c1"/>
    <path d="M169 87C208 72 213 127 176 137" stroke="#dfceba" stroke-width="14"/>
    <path d="M169 87C202 78 206 122 178 130" stroke="#fffaf1" stroke-width="6"/>
    <path d="M59 82H177L166 143C162 173 76 176 69 143L59 82Z" :fill="'url(#cup-'+kind+')'" stroke="#ddcbb4" stroke-width="1.5"/>
    <ellipse cx="118" cy="82" rx="59" ry="23" fill="#fffaf2" stroke="#e4d4bf"/>
    <ellipse cx="118" cy="83" rx="51" ry="17" :fill="'url(#drink-'+kind+')'"/>
    <g v-if="kind!=='americano'" stroke="#f6e9d1" stroke-linecap="round" stroke-width="3" opacity=".93">
      <path d="M116 96C103 86 89 85 97 77C104 72 113 78 117 83C123 69 142 76 134 84L116 96Z" fill="#f3e5c9" stroke-width="1"/>
      <path d="M117 92L119 77M108 87L117 88M125 84L119 87" stroke="#b88b61" stroke-width="1.2"/>
    </g>
    <path d="M103 45C88 33 116 29 104 16M128 48C114 35 143 31 131 17M150 48C139 37 160 32 152 22" stroke="#b59b7c" stroke-width="2" stroke-linecap="round" opacity=".5"/>
    <path d="M80 111C88 128 91 143 103 149" stroke="white" stroke-width="4" stroke-linecap="round" opacity=".5"/>
  </svg>
</template>

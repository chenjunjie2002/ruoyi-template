<template>
  <div>
    <i-frame :src="url" title="数据源监控"/>
  </div>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
import iFrame from '@/components/iFrame/index.vue'

/** 嵌入 Druid 数据源监控登录页的地址。 */
const url: Ref<string> = ref<string>(import.meta.env.VITE_APP_BASE_API + '/druid/login.html')
</script>

<template>
  <i-frame v-model:src="url"></i-frame>
</template>

<script setup lang="ts">
import iFrame from '@/components/iFrame/index.vue'

import type {Ref} from 'vue'

/** 嵌入 Swagger 接口调试页的地址。 */
const url: Ref<string> = ref<string>(import.meta.env.VITE_APP_BASE_API + "/swagger-ui/index.html")
</script>

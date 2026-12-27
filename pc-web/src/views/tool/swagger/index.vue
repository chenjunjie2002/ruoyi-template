<template>
  <i-frame v-model:src="url"></i-frame>
</template>

<script setup lang="ts">
import iFrame from '@/components/iFrame/index.vue'

import type {Ref} from 'vue'

const url: Ref<string> = ref<string>(import.meta.env.VITE_APP_BASE_API + "/swagger-ui/index.html")
</script>

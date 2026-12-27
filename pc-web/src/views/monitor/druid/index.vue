<template>
  <div>
    <i-frame v-model:src="url"></i-frame>
  </div>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
import iFrame from '@/components/iFrame/index.vue'

const url: Ref<string> = ref<string>(import.meta.env.VITE_APP_BASE_API + '/druid/login.html')
</script>

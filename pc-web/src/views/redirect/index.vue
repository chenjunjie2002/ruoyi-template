<template>
  <div></div>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded, Router} from 'vue-router'
import {useRoute, useRouter} from 'vue-router'

const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()
const {params, query}: typeof route = route
const {path}: typeof params = params

router.replace({path: '/' + (path as string), query})
</script>
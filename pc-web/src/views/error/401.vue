<template>
  <main class="error-page">
    <section class="error-panel">
      <el-icon class="error-symbol is-permission" aria-hidden="true"><Lock/></el-icon>
      <p class="error-code">401错误!</p>
      <h1>您没有访问权限！</h1>
      <p class="error-info">对不起，您没有访问权限，请不要进行非法操作！您可以返回主页面</p>
      <nav>
        <async-button kind="back" @click="back">返回</async-button>
        <router-link to="/"><el-icon aria-hidden="true"><House/></el-icon>回首页</router-link>
      </nav>
    </section>
  </main>
</template>

<script setup lang="ts">
import type {RouteLocationNormalizedLoaded, Router} from 'vue-router'
const route: RouteLocationNormalizedLoaded = useRoute()
const router: Router = useRouter()

/** 返回上一页，路由要求禁止回退时改为打开首页。 */
function back(): void {
  if (route.query.noGoBack) {
    router.push({path: "/"})
  } else {
    router.go(-1)
  }
}
</script>

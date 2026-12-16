<template>
  <div class="wscn-http404-container">
    <div class="wscn-http404">
      <div class="pic-404">
        <img class="pic-404__parent" src="@/assets/404_images/404.png" alt="404">
      </div>
      <div class="bullshit">
        <div class="bullshit__oops">
          404错误!
        </div>
        <div class="bullshit__headline">
          {{ message }}
        </div>
        <div class="bullshit__info">
          对不起，您正在寻找的页面不存在。尝试检查URL的错误，然后按浏览器上的刷新按钮或尝试在我们的应用程序中找到其他内容。
        </div>
        <router-link to="/index" class="bullshit__return-home">
          返回首页
        </router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
const message = computed(() => {
  return '找不到网页！'
})
</script>

<style lang="scss" scoped>
.wscn-http404-container {
  display: grid;
  place-items: center;
  min-block-size: 65dvh;
  padding: clamp(1rem, 5vw, 3rem);
}

.wscn-http404 {
  background: var(--glass-panel);
  border-radius: var(--admin-panel-radius);
  border: 1px solid var(--glass-edge);
  backdrop-filter: var(--glass-panel-filter);
  box-shadow: var(--glass-shadow);
  padding: clamp(1rem, 4vw, 3rem);
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 17rem), 1fr));
  align-items: center;
  gap: 2rem;
  max-inline-size: 58rem;
  line-height: 1.6;
}

.pic-404__parent {
  display: block;
  inline-size: 100%;
}

.bullshit__oops {
  font-size: 2rem;
  color: var(--el-color-primary);
}

.bullshit__headline {
  font-size: 1.25rem;
}

.bullshit__return-home {
  display: inline-flex;
  align-items: center;
  min-block-size: 44px;
  color: var(--el-color-primary);
}
</style>

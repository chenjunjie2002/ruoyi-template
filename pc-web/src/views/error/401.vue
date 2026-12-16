<template>
  <div class="errPage-container">
    <el-button icon="arrow-left" class="pan-back-btn" @click="back">
      返回
    </el-button>
    <el-row>
      <el-col :xs="24" :sm="12">
        <h1 class="text-jumbo text-ginormous">
          401错误!
        </h1>
        <h2>您没有访问权限！</h2>
        <h6>对不起，您没有访问权限，请不要进行非法操作！您可以返回主页面</h6>
        <ul class="list-unstyled">
          <li class="link-type">
            <router-link to="/">
              回首页
            </router-link>
          </li>
        </ul>
      </el-col>
      <el-col :xs="24" :sm="12">
        <img :src="errGif" width="313" height="428" alt="Girl has dropped her ice cream.">
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import errImage from "@/assets/401_images/401.gif"

const {proxy} = getCurrentInstance()

const errGif = ref<string>(errImage + "?" + +new Date())

function back(): void {
  if (proxy.$route.query.noGoBack) {
    proxy.$router.push({path: "/"})
  } else {
    proxy.$router.go(-1)
  }
}
</script>

<style lang="scss" scoped>
.errPage-container {
  background: var(--glass-panel);
  border-radius: var(--admin-panel-radius);
  border: 1px solid var(--glass-edge);
  backdrop-filter: var(--glass-panel-filter);
  box-shadow: var(--glass-shadow);
  padding: clamp(1rem, 4vw, 3rem);
  width: min(100%, 50rem);
  margin: clamp(1rem, 8vw, 6rem) auto;


  img {
    max-width: 100%;
    height: auto;
  }

  .pan-back-btn {
    background: var(--admin-primary);
    color: #fff;
    border: none !important;
  }

  .pan-gif {
    margin: 0 auto;
    display: block;
  }

  .pan-img {
    display: block;
    margin: 0 auto;
    width: 100%;
  }

  .text-jumbo {
    font-size: clamp(2rem, 6vw, 3.75rem);
    font-weight: 700;
    color: var(--admin-fg);
  }

  .list-unstyled {
    font-size: 14px;

    li {
      padding-bottom: 5px;
    }

    a {
      color: var(--admin-primary);
      text-decoration: none;

      &:hover {
        text-decoration: underline;
      }
    }
  }
}
</style>

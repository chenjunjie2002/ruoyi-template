<template>
  <main class="error-page">
    <section class="error-panel">
      <el-icon class="error-symbol" aria-hidden="true">
        <FolderDelete/>
      </el-icon>
      <p class="error-code">404错误!</p>
      <h1>找不到网页！</h1>
      <p class="error-info">
        对不起，您正在寻找的页面不存在。尝试检查URL的错误，然后按浏览器上的刷新按钮或尝试在我们的应用程序中找到其他内容。</p>
      <nav>
        <router-link to="/index">
          <el-icon aria-hidden="true">
            <House/>
          </el-icon>
          返回首页
        </router-link>
      </nav>
    </section>
  </main>
</template>

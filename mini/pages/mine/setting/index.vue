<template>
  <view class="setting-container">
    <view class="menu-list">
      <view class="list-cell list-cell-arrow" @click="tab.navigateTo('/pages/mine/pwd/index')">
        <uni-icons type="locked" size="22" color="#175cc6" />
        <text>修改密码</text>
      </view>
      <view class="list-cell" @click="cleanCache">
        <uni-icons type="refresh" size="22" color="#175cc6" />
        <text>清理缓存</text>
      </view>
      <view class="list-cell logout" @click="handleLogout">退出登录</view>
    </view>
  </view>
</template>

<script setup>
  import { ref } from 'vue'
  import { useUserStore } from '@/store'
  import useDictStore from '@/store/modules/dict'
  import { showConfirm } from '@/utils/common'
  import modal from '@/plugins/modal'
  import tab from '@/plugins/tab'

  const loggingOut = ref(false)

  function cleanCache() {
    useDictStore().cleanDict()
    modal.msgSuccess('清理成功')
  }

  async function handleLogout() {
    if (loggingOut.value || !(await showConfirm('确定注销并退出系统吗？')).confirm) return
    loggingOut.value = true
    try {
      await useUserStore().logOut()
    } catch (error) {
      modal.msg(error.message || '后端接口连接异常')
    } finally {
      loggingOut.value = false
      tab.reLaunch('/pages/login')
    }
  }
</script>

<style scoped>
  .setting-container { max-width: 660px; margin: auto; padding: 16px; }
  .logout { color: #c83c46; justify-content: center; }
</style>

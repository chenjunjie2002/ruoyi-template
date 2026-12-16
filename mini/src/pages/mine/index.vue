<template>
  <view class="mine-container">
    <view class="menu-list">
      <view class="profile">
        <image class="profile-avatar" :src="user.avatar" mode="aspectFill" @click="open('avatar/index')" />
        <view class="profile-info" @click="open('info/index')">
          <text class="user-name">{{ user.name }}</text>
          <text>个人信息</text>
        </view>
        <uni-icons type="right" size="18" color="#fff" @click="open('info/index')" />
      </view>
      <view v-for="item in items" :key="item.path" class="list-cell list-cell-arrow" @click="open(item.path)">
        <uni-icons :type="item.icon" size="22" color="#175cc6" />
        <text>{{ item.title }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
  import { useUserStore } from '@/store'
  import tab from '@/plugins/tab'

  const user = useUserStore()
  const items = [
    { title: '编辑资料', icon: 'compose', path: 'info/edit' },
    { title: '修改头像', icon: 'camera', path: 'avatar/index' },
    { title: '常见问题', icon: 'help', path: 'help/index' },
    { title: '关于我们', icon: 'info', path: 'about/index' },
    { title: '应用设置', icon: 'gear', path: 'setting/index' }
  ]

  function open(path) {
    tab.navigateTo('/pages/mine/' + path)
  }
</script>

<style scoped>
  .mine-container { max-width: 660px; margin: auto; padding: 16px; }
  .profile {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 28px 20px;
    background: linear-gradient(120deg, #102d61, #175ac3 68%, #087e9e);
    color: #fff;
  }
  .profile-avatar {
    flex-shrink: 0;
    width: 64px;
    height: 64px;
    border: 2px solid #fff;
    border-radius: 50%;
  }
  .profile-info { flex: 1; min-width: 0; font-size: 14px; }
  .user-name { display: block; font-size: 21px; font-weight: 600; margin-bottom: 4px; overflow-wrap: anywhere; }
</style>

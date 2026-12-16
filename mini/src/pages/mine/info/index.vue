<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="mobile-panel menu-list">
    <button v-if="failed" class="page-retry" @click="getUser">重新加载</button>
    <uni-list v-else>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'person-filled'}" title="昵称"
                     :rightText="user.nickName"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'phone-filled'}" title="手机号码"
                     :rightText="user.phonenumber"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'email-filled'}" title="邮箱" :rightText="user.email"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'auth-filled'}" title="岗位" :rightText="postGroup"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'staff-filled'}" title="角色" :rightText="roleGroup"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'calendar-filled'}" title="创建日期"
                     :rightText="user.createTime"/>
    </uni-list>
  </view>
</template>

<script setup>
import {getUserProfile} from "@/api/system/user"
import {ref} from "vue"
import {onShow} from "@dcloudio/uni-app"

const failed = ref(false)
const user = ref({})
const roleGroup = ref("")
const postGroup = ref("")

async function getUser() {
  failed.value = false
  try {
    const response = await getUserProfile()
    user.value = response.data
    roleGroup.value = response.roleGroup
    postGroup.value = response.postGroup
  } catch {
    failed.value = true
  }
}

onShow(getUser)
</script>

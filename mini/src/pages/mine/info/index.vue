<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="mobile-panel menu-list" :class="{'actions-dark': $appearance.dark}">
    <view v-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
    <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="getUser">
      <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="inherit"/>重新加载
    </button>
    <view v-else-if="loading" class="page-state">加载中</view>
    <uni-list v-else>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'person-filled'}" title="昵称"
                     :rightText="user.nickName"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'phone-filled'}" title="手机号码"
                     :rightText="formatPhone(user.phonenumber)"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'email-filled'}" title="邮箱" :rightText="user.email"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'auth-filled'}" title="岗位" :rightText="postGroup"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'staff-filled'}" title="角色" :rightText="roleGroup"/>
      <uni-list-item :showExtraIcon="true" :extraIcon="{type: 'calendar-filled'}" title="创建日期"
                     :rightText="parseTime(user.createTime) || user.createTime"/>
    </uni-list>
  </view>
  <page-feedback/>
</template>

<script setup>
import {buttonActions} from '@shared/button-actions.js'
import {formatPhone, parseTime, loadFailure} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code.js'
import PageFeedback from '@/components/PageFeedback.vue'
import {getUserProfile} from "@/api/system/user"
import {ref} from "vue"
import {onShow} from "@dcloudio/uni-app"

const loading = ref(false)
const failed = ref(false)
const user = ref({})
const roleGroup = ref("")
const postGroup = ref("")

async function getUser() {
  if (loading.value) return
  loading.value = true
  failed.value = false
  try {
    const {data} = await getUserProfile()
    user.value = data.user
    roleGroup.value = data.roleGroup
    postGroup.value = data.postGroup
  } catch (error) {
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

onShow(getUser)
</script>

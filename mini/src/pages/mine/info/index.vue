<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="个人信息" back>
    <view class="mobile-panel menu-list profile-details">
      <view v-if="failed === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <button v-else-if="failed" class="page-retry mobile-action" :class="buttonActions.refresh.tone" @click="getUser">
        <uni-icons :type="buttonActions.refresh.mobileIcon" size="18" color="var(--action-tone)"/>重新加载
      </button>
      <view v-else-if="loading" class="page-state">加载中</view>
      <view v-else>
        <view v-for="field in fields" :key="field.label" class="list-cell">
          <field-label :label="field.label"/>
          <text class="profile-value" selectable>{{ field.value || '—' }}</text>
        </view>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import type {R} from '@/utils/request'
import FieldLabel from '@/components/FieldLabel.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import {buttonActions} from '@shared/button-actions'
import {formatPhone, parseTime, loadFailure} from '@/utils/common'
import {forbiddenMessage} from '@shared/error-code'
import PageFeedback from '@/components/PageFeedback.vue'
import {type UserProfile, type ProfileUser, getUserProfile} from "@/api/system/user"
import {computed, ref, type Ref, type ComputedRef} from 'vue'
import {onShow} from "@dcloudio/uni-app"

const loading: Ref<boolean> = ref<boolean>(false)
const failed: Ref<false | ReturnType<typeof loadFailure>> = ref<false | ReturnType<typeof loadFailure>>(false)
const user: Ref<Partial<ProfileUser>> = ref<Partial<ProfileUser>>({})
const roleGroup: Ref<string> = ref<string>("")
const postGroup: Ref<string> = ref<string>("")

/** 个人信息页面展示的一行资料。 */
type ProfileField = {
  /** 资料项名称。 */
  label: string;
  /** 对应的显示文本。 */
  value: string | undefined
}
const fields: ComputedRef<ProfileField[]> = computed<ProfileField[]>((): ProfileField[] => [
  {label: '登录账号', value: user.value.userName},
  {label: '昵称', value: user.value.nickName},
  {label: '手机号码', value: formatPhone(user.value.phonenumber)},
  {label: '邮箱', value: user.value.email},
  {label: '所属部门', value: user.value.dept?.deptName},
  {label: '岗位', value: postGroup.value},
  {label: '角色', value: roleGroup.value},
  {label: '创建日期', value: parseTime(user.value.createTime) || user.value.createTime}
])

/**
 * 读取当前用户资料并更新加载和失败状态。
 *
 * @returns 个人资料回显任务
 */
async function getUser(): Promise<void> {
  if (loading.value) return
  loading.value = true
  failed.value = false
  try {
    const {data}: R<UserProfile> = await getUserProfile()
    user.value = data.user
    roleGroup.value = data.roleGroup
    postGroup.value = data.postGroup
  } catch (error: unknown) {
    failed.value = loadFailure(error)
  } finally {
    loading.value = false
  }
}

onShow(getUser)
</script>

<style scoped>
.profile-details { padding: 0; }
.profile-value {
  flex: 1;
  min-width: 0;
  color: var(--admin-body);
  font-size: 14px;
  text-align: right;
  overflow-wrap: anywhere;
}
</style>

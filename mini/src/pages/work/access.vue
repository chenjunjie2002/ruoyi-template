<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation :title="title" back fallback-tab="/pages/work/index" :before-back="guard.leave" :modified="guard.dirty.value">
    <view class="work-panel">
      <view v-if="!authorized || failure === 'forbidden'" class="page-state">{{ forbiddenMessage }}</view>
      <view v-else-if="loading" class="page-state">加载中</view>
      <button v-else-if="failure" class="mobile-action page-retry" :class="buttonActions.refresh.tone" @click="load">
        <uni-icons :type="buttonActions.refresh.mobileIcon" color="var(--action-tone)" size="18"/>重新加载
      </button>
      <view v-else class="work-card">
        <view class="account"><field-label label="用户名称"/>{{ account || userId }}</view>
        <uni-forms v-if="reset" :model="form" label-position="top">
          <uni-forms-item name="password" label="新密码" required :error-message="error">
            <template #label><field-label label="新密码" required form/></template>
            <uni-easyinput v-model="form.password" type="password" :maxlength="passwordLength.max" :disabled="busy"
                           @blur="form.password = $event.detail.value" @confirm="submit"/>
          </uni-forms-item>
        </uni-forms>
        <template v-else>
          <view class="work-tools-row">
            <button v-for="key in actions" :key="key" class="mobile-action" :class="buttonActions[key].tone"
                    :disabled="busy" @click="select(key)">
              <uni-icons :type="buttonActions[key].mobileIcon" color="var(--action-tone)" size="18"/>{{ buttonActions[key].label }}
            </button>
          </view>
          <view v-if="!options.length" class="page-state">暂无数据</view>
          <label v-for="item in options" :key="item.roleId" class="work-tools-row role-row">
            <checkbox-group @change="select('invert', [item.roleId])">
              <checkbox :checked="selected.includes(item.roleId)" :disabled="item.disabled || busy" :value="item.roleId"/>
            </checkbox-group>
            <text>{{ item.roleName }} · {{ item.roleKey }}</text>
            <text v-if="item.disabled" class="tone-red">停用</text>
          </label>
        </template>
        <view class="work-tools-row actions">
          <button :disabled="busy" @click="cancel">取消</button>
          <button :disabled="busy" :loading="busy" class="primary" @click="submit">确定</button>
        </view>
      </view>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {computed, reactive, ref, type Ref, type ComputedRef} from 'vue'
import {onLoad} from '@dcloudio/uni-app'
import {buttonActions} from '@shared/button-actions'
import {adminUserId, adminRoleId, normalStatus, pageSelection} from '@shared/ui-fields'
import {fieldError, passwordRequired, passwordLength, passwordPolicy, newPasswordLength} from '@shared/utils/form'
import {forbiddenMessage, missingVersionError, isNotified} from '@shared/error-code'
import type {UserAuthRoleResult, SysRole} from '@shared/types'
import {getInfo} from '@/api/login'
import {userApi} from '@/api/system/user'
import {protectEditor, loadFailure, showConfirm} from '@/utils/common'
import auth from '@/plugins/auth'
import tab from '@/plugins/tab'
import modal from '@/plugins/modal'
import PageFeedback from '@/components/PageFeedback.vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import FieldLabel from '@/components/FieldLabel.vue'

/** 角色选项保留服务端编号和停用状态。 */
type Option = SysRole & {
  /** 角色编号。 */
  roleId: string
  /** 停用的角色仅回显。 */
  disabled: boolean
}
const userId: Ref<string> = ref<string>('')
const authorized: Ref<boolean> = ref<boolean>(false)
const reset: Ref<boolean> = ref<boolean>(false)
const account: Ref<string> = ref<string>('')
const busy: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<ReturnType<typeof loadFailure> | undefined> = ref<ReturnType<typeof loadFailure>>()
const options: Ref<Option[]> = ref<Option[]>([])
const selected: Ref<string[]> = ref<string[]>([])
const version: Ref<number | undefined> = ref<number>()
const policy: Ref<string> = ref<string>('')
const form: {password: string} = reactive<{password: string}>({password: ''})
const error: Ref<string> = ref<string>('')
const actions: readonly ('all' | 'invert' | 'deselect')[] = ['all', 'invert', 'deselect']
const title: ComputedRef<string> = computed<string>((): string => reset.value ? '重置密码' : '分配角色')
const guard: ReturnType<typeof protectEditor> = protectEditor(
  (): string => reset.value ? form.password : JSON.stringify([...selected.value].sort()), (): boolean => busy.value)

/**
 * 按操作加载密码策略或用户及角色，不向仅有重置权限的用户请求管理详情。
 *
 * @returns 初始选项和版本加载任务
 */
async function load(): Promise<void> {
  if (!authorized.value || loading.value) return
  failure.value = undefined
  loading.value = true
  try {
    if (reset.value) {
      policy.value = (await getInfo()).data.pwdChrtype
    } else {
      const data: UserAuthRoleResult = (await userApi.getAuthRole(userId.value)).data
      if (data.user.userId !== userId.value || data.user.admin || typeof data.user.version !== 'number') throw new Error(missingVersionError)
      version.value = data.user.version
      account.value = data.user.userName || ''
      options.value = data.roles.flatMap((item: UserAuthRoleResult['roles'][number]): Option[] =>
          item.roleId && item.roleId !== adminRoleId ? [{...item, roleId: item.roleId, disabled: item.status !== normalStatus}] : [])
      selected.value = data.roles.flatMap((item: UserAuthRoleResult['roles'][number]): string[] =>
          item.flag && item.roleId && item.roleId !== adminRoleId ? [item.roleId] : [])
    }
    guard.begin()
  } catch (reason: unknown) {
    failure.value = loadFailure(reason)
  } finally {
    loading.value = false
  }
}

/**
 * 更新可编辑角色，保留停用项回显。
 *
 * @param action - 全选、反选或清空
 * @param ids - 单行操作时传入角色编号
 */
function select(action: 'all' | 'invert' | 'deselect', ids?: string[]): void {
  if (busy.value) return
  const enabled: string[] = options.value.filter((item: Option): boolean => !item.disabled && (!ids || ids.includes(item.roleId)))
    .map((item: Option): string => item.roleId)
  selected.value = pageSelection(selected.value, enabled, action === 'deselect' ? 'clear' : action)
}

/**
 * 校验并确认目标账号，按版本提交完整角色列表或重置密码。
 *
 * @returns 保存及返回任务
 */
async function submit(): Promise<void> {
  if (!authorized.value || loading.value || busy.value || failure.value) return
  if (reset.value) {
    error.value = fieldError(form.password, [passwordRequired, newPasswordLength, passwordPolicy(policy.value)])
    if (error.value) return
  }
  busy.value = true
  try {
    if (!(await showConfirm('确认为用户“' + (account.value || userId.value) + '”' + title.value + '？')).confirm) return
    if (reset.value) await userApi.resetUserPwd(userId.value, form.password)
    else if (version.value !== undefined) await userApi.updateAuthRole({userId: userId.value, roleIds: [...selected.value], version: version.value})
    else throw new Error(missingVersionError)
    guard.finish()
    form.password = ''
    modal.msgSuccess(title.value + '成功')
    await tab.navigateBack('/pages/work/index')
  } catch (reason: unknown) {
    if (!isNotified(reason)) modal.msgError('操作失败，请重试')
  } finally {
    busy.value = false
  }
}

/**
 * 离开前保护未保存的授权或密码。
 *
 * @returns 确认与返回任务
 */
async function cancel(): Promise<void> {
  if (await guard.leave()) await tab.navigateBack('/pages/work/index')
}

onLoad((params: {id?: string; type?: string} = {}): void => {
  if (!params.id || !/^[1-9]\d{0,19}$/.test(params.id) || params.id === adminUserId) return
  reset.value = params.type === 'password'
  if (!reset.value && params.type !== 'assignRole') return
  userId.value = params.id
  authorized.value = auth.hasPermi('system:user:list') && (reset.value ? auth.hasPermi('system:user:resetPwd')
    : auth.hasPermiAnd(['system:user:query', 'system:user:edit']))
  uni.setNavigationBarTitle({title: title.value})
  void load()
})
</script>

<style scoped>
.account, .role-row { display: flex; align-items: center; min-height: 48px; gap: 10px; }
.role-row { border-bottom: 1px solid var(--glass-line); }
.role-row text:first-of-type { flex: 1; min-width: 0; }
.actions { justify-content: flex-end; margin-top: 18px; }
.actions button { margin: 0; background: transparent; color: var(--admin-fg); }
.actions button.primary { font-weight: 600; color: var(--mac-blue); }
</style>

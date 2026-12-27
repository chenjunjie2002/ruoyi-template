<template>
  <div class="app-container profile-page">
    <el-result v-if="failure" icon="warning" :title="failure === 'forbidden' ? '暂无权限' : '加载失败'">
      <template #extra><async-button kind="refresh" :action="getUser">重新加载</async-button></template>
    </el-result>
    <el-tabs v-else v-loading="loading" :inert="loading || undefined" v-model="selectedTab" class="profile-tabs">
      <el-tab-pane name="profile">
        <template #label><svg-icon icon-class="user"/>个人信息</template>
        <div>
          <div class="text-center">
            <userAvatar ref="avatar" @saved="getUser(true)"/>
          </div>
          <ul class="profile-details">
            <li>
              <svg-icon icon-class="user"/>
              用户名称
              <span>{{ state.user.userName }}</span>
            </li>
            <li>
              <svg-icon icon-class="phone"/>
              手机号码
              <span>{{ formatPhone(state.user.phonenumber) }}</span>
            </li>
            <li>
              <svg-icon icon-class="email"/>
              用户邮箱
              <span>{{ state.user.email }}</span>
            </li>
            <li>
              <svg-icon icon-class="tree"/>
              所属部门
              <span v-if="state.user.dept">{{ state.user.dept.deptName }} / {{
                  state.postGroup
                }}
              </span>
            </li>
            <li>
              <svg-icon icon-class="peoples"/>
              所属角色
              <span>{{ state.roleGroup }}</span>
            </li>
            <li>
              <svg-icon icon-class="date"/>
              创建日期
              <span>{{ state.user.createTime }}</span>
            </li>
          </ul>
        </div>
      </el-tab-pane>
      <el-tab-pane name="userinfo">
        <template #label><svg-icon icon-class="edit"/>基本资料</template>
        <userInfo ref="info" :user="state.user" @reload="getUser()"/>
      </el-tab-pane>
      <el-tab-pane name="resetPwd">
        <template #label><svg-icon icon-class="password"/>修改密码</template>
        <resetPwd ref="password" @saved="getUser(true)"/>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts" name="Profile">
import type {RouteLocationNormalizedLoaded} from 'vue-router'
import type {UserProfileResult, R} from '@/types'
import type {Ref} from 'vue'
import {formatPhone} from '@shared/ui-fields'
import {protectEditor} from '@/plugins/modal'
import {queryFailure} from '@/utils/ruoyi'
import useUserStore from '@/store/modules/user'
import userAvatar from "./userAvatar.vue"
import userInfo from "./userInfo.vue"
import resetPwd from "./resetPwd.vue"
import {getUserProfile} from "@/api/system/user"
import type {SysUser} from '@/types/api/system/user'

const route: RouteLocationNormalizedLoaded = useRoute()
const account: ReturnType<typeof useUserStore> = useUserStore()
const selectedTab: Ref<string> = ref<string>("userinfo")

/** 当前账号的个人中心资料。 */
interface UserProfileState {
  /** 个人基本资料和版本号 */
  user: SysUser
  /** 所属角色名称 */
  roleGroup: string
  /** 所属岗位名称 */
  postGroup: string
}

const state: UserProfileState = reactive<UserProfileState>({
  user: {} as SysUser,
  roleGroup: '',
  postGroup: ''
})

/** 切换资料页签前用于检查编辑状态的组件接口。 */
interface ProfileEditor {
  /**
   * 检查当前页签是否有待保存的修改。
   *
   * @returns 有未保存内容时为 true
   */
  changed(): boolean
  /** 是否正在保存 */
  saving: boolean
  /** 丢弃本页签尚未提交的编辑内容。 */
  reset(): void
}
const info: Ref<ProfileEditor | undefined> = ref<ProfileEditor>()
const password: Ref<ProfileEditor | undefined> = ref<ProfileEditor>()
const avatar: Ref<ProfileEditor | undefined> = ref<ProfileEditor>()
/**
 * 收集基本资料、密码和头像的编辑器引用。
 *
 * @returns 所有编辑器，尚未挂载的组件为空
 */
function editors(): (ProfileEditor | undefined)[] {
  return [info.value, password.value, avatar.value]
}
protectEditor((): boolean => editors().some((editor: ProfileEditor | undefined): boolean | undefined => editor?.changed()),
  (): boolean => editors().some((editor: ProfileEditor | undefined): boolean | undefined => editor?.saving),
  (): void => editors().forEach((editor: ProfileEditor | undefined): void => editor?.reset()))

const loading: Ref<boolean> = ref<boolean>(false)
const failure: Ref<'forbidden' | 'failed' | undefined> = ref<'forbidden' | 'failed'>()
/**
 * 读取当前账号资料并忽略过时的版本，头像或密码保存后保护基本资料草稿。
 *
 * @param afterAccountChange - 是否由头像或密码保存触发刷新
 * @returns 资料查询与编辑状态同步任务
 */
async function getUser(afterAccountChange: boolean = false): Promise<void> {
  if (loading.value) return
  loading.value = true
  failure.value = undefined
  try {
    const {data}: R<UserProfileResult> = await getUserProfile()
    if (data.user.userId !== account.id || data.user.version < (state.user.version ?? 0)) return
    if (afterAccountChange && info.value?.changed()) {
      // 头像和密码也会递增版本。基本资料仍与编辑前一致时可沿用草稿。
      const fields: readonly ["nickName", "phonenumber", "email", "sex"] = ['nickName', 'phonenumber', 'email', 'sex'] as const
      if (fields.every((key: 'nickName' | 'email' | 'phonenumber' | 'sex'): boolean => data.user[key] === state.user[key])) state.user.version = data.user.version
      return
    }
    account.nickName = data.user.nickName ?? ''
    if (data.user.avatar) account.avatar = data.user.avatar
    state.user = data.user
    state.roleGroup = data.roleGroup
    state.postGroup = data.postGroup
  } catch (error: unknown) {
    if (!state.user.userId) failure.value = queryFailure(error)
  } finally {
    loading.value = false
  }
}

watch((): string | string[] => route.params.activeTab, (activeTab: string | string[]): void => {
  if (route.name !== 'Profile') return
  selectedTab.value = activeTab === 'profile' || activeTab === 'resetPwd' ? activeTab : 'userinfo'
}, {immediate: true})

onMounted((): Promise<void> => getUser())
</script>

<style scoped lang="scss">
.profile-page {
  max-width: 52rem;
  margin-inline: auto;

  .profile-tabs {
    padding: clamp(.75rem, 2.4vw, 2rem);
    box-shadow: var(--glass-shadow);
    :deep(.el-tabs__nav-wrap:not(.is-scrollable) .el-tabs__nav-scroll) {
      display: flex;
      justify-content: safe center;
      .el-tabs__nav { flex: none; }
    }
    :deep(.el-tabs__item) {
      gap: .5rem;
      .svg-icon { color: var(--icon-color); font-size: 1rem; }
    }
  }

  :deep(.el-tab-pane) {
    padding: .5rem 0 .25rem;
    max-width: 38rem;
    margin-inline: auto;
  }

  :deep(.el-form) {
    --el-input-height: 40px;
    .el-form-item { margin-bottom: 1.5rem; }
    .el-form-item__label { align-items: center; height: auto; }
    .el-input__wrapper { min-height: 40px; }
    .el-input__prefix { color: var(--mac-blue); }
    .el-form-item:last-child {
      margin: 0;
      padding-top: 1rem;
      border-top: 1px solid var(--glass-line);
      .el-form-item__content {
        margin-inline-start: 0 !important;
        justify-content: flex-end;
      }
    }
  }
}

.profile-details {
  padding: 0 1rem;
  list-style: none;
  margin: 1.25rem 0 0;
  border-radius: .875rem;
  background: var(--glass-inset);
  box-shadow: var(--glass-rim);

  li {
    display: grid;
    grid-template-columns: max-content minmax(0, 1fr);
    align-items: center;
    gap: .625rem;
    padding-block: .8125rem;
    color: var(--admin-muted);
    border-bottom: 1px solid var(--glass-line);

    &:last-child { border: 0; }
    > span:last-child:not(.field-caption) {
      text-align: end;
      overflow-wrap: anywhere;
      color: var(--admin-fg);
      font-weight: 500;
    }
  }
}

@media (max-width: 600px) {
  .profile-page .profile-tabs :deep(.el-tabs__item) {
    padding-inline: .625rem;
    .svg-icon { display: none; }
  }

  .profile-page :deep(.el-form) {
    .el-form-item:not(:last-child) {
      display: grid;
      grid-template-columns: minmax(0, 1fr);
      gap: .25rem;
      .el-form-item__label { width: auto !important; justify-content: start; }
    }
    .el-input__wrapper { min-height: 44px; }
  }

  .profile-details { padding-inline: .75rem; }
}
</style>

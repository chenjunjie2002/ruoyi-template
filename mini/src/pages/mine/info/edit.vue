<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <view class="container">
    <button v-if="failed" class="page-retry" @click="getUser">重新加载</button>
    <view v-else class="mobile-panel">
      <uni-forms ref="form" :model="user" :rules="rules" labelWidth="80px">
        <uni-forms-item label="用户昵称" name="nickName" required>
          <uni-easyinput v-model="user.nickName" placeholder="请输入昵称"/>
        </uni-forms-item>
        <uni-forms-item label="手机号码" name="phonenumber" required>
          <uni-easyinput v-model="user.phonenumber" placeholder="请输入手机号码"/>
        </uni-forms-item>
        <uni-forms-item label="邮箱" name="email" required>
          <uni-easyinput v-model="user.email" placeholder="请输入邮箱"/>
        </uni-forms-item>
        <uni-forms-item label="性别" name="sex">
          <uni-data-checkbox class="mac-options" mode="tag" v-model="user.sex" :localdata="sexs"/>
        </uni-forms-item>
      </uni-forms>
      <button type="primary" :loading="submitting" :disabled="submitting || loading" @click="submit">提交</button>
    </view>
  </view>
</template>

<script setup>
import {getUserProfile, updateUserProfile} from "@/api/system/user"
import {useDict} from '@/utils/dict'
import {getCurrentInstance, ref} from "vue"

const {proxy} = getCurrentInstance()
const user = ref({
  nickName: "",
  phonenumber: "",
  email: "",
  sex: ""
})
const sexs = ref([])
const submitting = ref(false)
const loading = ref(false)
const failed = ref(false)
const rules = ref({
  nickName: {
    rules: [{
      required: true,
      errorMessage: '用户昵称不能为空'
    }]
  },
  phonenumber: {
    rules: [{
      required: true,
      errorMessage: '手机号码不能为空'
    }, {
      pattern: /^1[3-9][0-9]\d{8}$/,
      errorMessage: '请输入正确的手机号码'
    }]
  },
  email: {
    rules: [{
      required: true,
      errorMessage: '邮箱地址不能为空'
    }, {
      format: 'email',
      errorMessage: '请输入正确的邮箱地址'
    }]
  }
})

async function getUser() {
  loading.value = true
  failed.value = false
  try {
    const [profile, dict] = await Promise.all([getUserProfile(), useDict('sys_user_sex')])
    const {nickName, phonenumber, email, sex} = profile.data
    user.value = {nickName, phonenumber, email, sex}
    sexs.value = dict.sys_user_sex
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (loading.value || submitting.value) return
  submitting.value = true
  try {
    await proxy.$refs.form.validate()
    await updateUserProfile(user.value)
    proxy.$modal.msgSuccess('修改成功')
    proxy.$tab.navigateBack()
  } catch (error) {
    if (!Array.isArray(error)) proxy.$modal.msg(error.message || '修改失败')
  } finally {
    submitting.value = false
  }
}

getUser()
</script>

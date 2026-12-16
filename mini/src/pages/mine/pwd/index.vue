<template>
  <view class="pwd-retrieve-container">
    <uni-forms ref="form" :model="user" labelWidth="80px">
      <uni-forms-item required name="oldPassword" label="旧密码">
        <uni-easyinput type="password" v-model="user.oldPassword" placeholder="请输入旧密码" />
      </uni-forms-item>
      <uni-forms-item required name="newPassword" label="新密码">
        <uni-easyinput type="password" v-model="user.newPassword" placeholder="请输入新密码" />
      </uni-forms-item>
      <uni-forms-item required name="confirmPassword" label="确认密码">
        <uni-easyinput type="password" v-model="user.confirmPassword" placeholder="请确认新密码" />
      </uni-forms-item>
      <button type="primary" :loading="submitting" :disabled="submitting" @click="submit">提交</button>
    </uni-forms>
  </view>
</template>

<script setup>
  import { updateUserPwd } from "@/api/system/user"
  import { ref, reactive , getCurrentInstance } from "vue"
  import { onReady } from "@dcloudio/uni-app"
  import { passwordLength } from '@/utils/constant'

  const { proxy } = getCurrentInstance()
  const submitting = ref(false)
  const user = reactive({
    oldPassword: undefined,
    newPassword: undefined,
    confirmPassword: undefined
  })
  const rules = ref({
    oldPassword: {
      rules: [{
        required: true,
        errorMessage: '旧密码不能为空'
      }]
    },
    newPassword: {
      rules: [{
        required: true,
        errorMessage: '新密码不能为空',
      }, {
        minLength: passwordLength.min,
        maxLength: passwordLength.max,
        errorMessage: '长度在 6 到 20 个字符'
      }]
    },
    confirmPassword: {
      rules: [{
        required: true,
        errorMessage: '确认密码不能为空'
      }, {
        validateFunction: (rule, value, data) => user.newPassword === value,
        errorMessage: '两次输入的密码不一致'
      }]
    }
  })

  onReady(() => {
    proxy.$refs.form.setRules(rules.value)
  })

  async function submit() {
    if (submitting.value) return
    submitting.value = true
    try {
      await proxy.$refs.form.validate()
      await updateUserPwd(user.oldPassword, user.newPassword)
      proxy.$modal.msgSuccess('修改成功')
      proxy.$tab.navigateBack()
    } catch (error) {
      if (!Array.isArray(error)) proxy.$modal.msg(error.message || '修改失败')
    } finally {
      submitting.value = false
    }
  }
</script>

<style lang="scss" scoped>
  page {
    background-color: #ffffff;
  }

  .pwd-retrieve-container {
    padding-top: 36rpx;
    padding: 15px;
  }
</style>

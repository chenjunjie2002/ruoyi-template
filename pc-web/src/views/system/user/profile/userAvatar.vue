<template>
  <div class="user-info-head">
    <img :src="userStore.avatar" role="button" tabindex="0" @click="editCropper" @keydown.enter="editCropper"
         @keydown.space.prevent="editCropper" alt="点击上传头像" title="点击上传头像" class="img-circle img-lg"/>
    <el-dialog :title="title" v-model="open" append-to-body @opened="modalOpened" @close="closeDialog">
      <el-row>
        <el-col :xs="24" :md="12" :style="{ height: 'clamp(14rem, 40dvh, 24rem)' }">
          <vue-cropper
              ref="cropper"
              :img="options.img"
              :info="true"
              :autoCrop="options.autoCrop"
              :autoCropWidth="options.autoCropWidth"
              :autoCropHeight="options.autoCropHeight"
              :fixedBox="options.fixedBox"
              :outputType="options.outputType"
              @realTime="realTime"
              v-if="visible"
          />
        </el-col>
        <el-col :xs="24" :md="12" class="avatar-preview-column">
          <div class="avatar-upload-preview">
            <img :src="options.previews.url" :style="options.previews.img"/>
          </div>
        </el-col>
      </el-row>
      <div class="avatar-controls">
        <el-upload
            :show-file-list="false"
            :before-upload="beforeUpload"
            :disabled="uploading"
        >
          <el-button :disabled="uploading">选择
            <el-icon class="el-icon--right">
              <Upload/>
            </el-icon>
          </el-button>
        </el-upload>
        <el-button aria-label="放大" icon="Plus" @click="changeScale(1)"/>
        <el-button aria-label="缩小" icon="Minus" @click="changeScale(-1)"/>
        <el-button aria-label="向左旋转" icon="RefreshLeft" @click="rotateLeft"/>
        <el-button aria-label="向右旋转" icon="RefreshRight" @click="rotateRight"/>
        <el-button type="primary" :loading="uploading" @click="uploadImg">提 交</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import "vue-cropper/dist/index.css"
import {VueCropper} from "vue-cropper"
import {uploadAvatar} from "@/api/system/user"
import axios from 'axios'
import useUserStore from "@/store/modules/user"

const userStore = useUserStore()
const {proxy} = getCurrentInstance()

const open = ref<boolean>(false)
const visible = ref<boolean>(false)
const uploading = ref(false)
const title = ref<string>("修改头像")

//图片裁剪数据
const options = reactive<any>({
  img: userStore.avatar,     // 裁剪图片的地址
  autoCrop: true,            // 是否默认生成截图框
  autoCropWidth: 200,        // 默认生成截图框宽度
  autoCropHeight: 200,       // 默认生成截图框高度
  fixedBox: true,            // 固定截图框大小 不允许改变
  outputType: "png",         // 默认生成截图为PNG格式
  previews: {}               //预览数据
})

/** 编辑头像 */
function editCropper() {
  if (uploading.value) return
  options.img = userStore.avatar
  open.value = true
}

/** 打开弹出层结束时的回调 */
function modalOpened() {
  visible.value = true
}

/** 向左旋转 */
function rotateLeft() {
  proxy.$refs.cropper.rotateLeft()
}

/** 向右旋转 */
function rotateRight() {
  proxy.$refs.cropper.rotateRight()
}

/** 图片缩放 */
function changeScale(num: number) {
  num = num || 1
  proxy.$refs.cropper.changeScale(num)
}

/** 上传预处理 */
function beforeUpload(file: File) {
  if (!["image/jpeg", "image/png"].includes(file.type)) {
    proxy.$modal.msgError("文件格式错误，请上传图片类型,如：JPG，PNG后缀的文件。")
  } else {
    const reader = new FileReader()
    reader.onload = () => {
      if (open.value) options.img = reader.result
    }
    reader.onerror = () => proxy.$modal.msgError("上传图片失败")
    reader.readAsDataURL(file)
  }
  return false
}

/** 上传图片 */
function uploadImg() {
  if (uploading.value || !proxy.$refs.cropper) return
  uploading.value = true
  proxy.$refs.cropper.getCropBlob((data: Blob) => {
    if (!data?.size) {
      uploading.value = false
      proxy.$modal.msgError("上传图片失败")
      return
    }
    const owner = userStore.id
    uploadAvatar(data).then(response => {
      if (owner !== userStore.id) return
      open.value = false
      options.img = response.data.url
      userStore.avatar = options.img
      proxy.$modal.msgSuccess("修改成功")
      visible.value = false
    }).catch((error: unknown) => {
      if (!axios.isCancel(error)) proxy.$modal.msgError("上传图片失败")
    }).finally(() => {
      uploading.value = false
    })
  })
}

/** 实时预览 */
function realTime(data: any) {
  options.previews = data
}

/** 关闭窗口 */
function closeDialog() {
  options.img = userStore.avatar
  visible.value = false
}
</script>

<style lang='scss' scoped>
.avatar-preview-column {
  display: grid;
  place-items: center;
  @media (max-width: 991px) {
    display: none;
  }
}

.avatar-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: .5rem;
  margin-top: 1rem;

  .el-button {
    margin: 0;
    min-height: 44px;
  }
}

.user-info-head {
  position: relative;
  display: inline-grid;
  height: 120px;

  > img {
    grid-area: 1 / 1;
  }
}

.user-info-head:hover:after {
  pointer-events: none;
  content: "+";
  grid-area: 1 / 1;
  color: #eee;
  background: rgba(0, 0, 0, 0.5);
  font-size: 24px;
  font-style: normal;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  cursor: pointer;
  line-height: 110px;
  border-radius: 50%;
}
</style>
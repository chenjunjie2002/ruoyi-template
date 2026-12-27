import {createPostApi, type PostApi} from '@shared/api/system/post'
import {apiClient} from '@/utils/request'

export const {listPost, getPost, addPost, updatePost, delPost}: PostApi = createPostApi(apiClient())

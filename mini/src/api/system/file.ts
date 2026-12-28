import {apiClient} from '@/utils/request'
import {createFileApi, type FileApi} from '@shared/api/system/file'

export const {listFiles, findUploadedFile, syncFiles, fileLinks, fileReferences, renameFile, changeFileTrash, purgeFile}: FileApi = createFileApi(apiClient())

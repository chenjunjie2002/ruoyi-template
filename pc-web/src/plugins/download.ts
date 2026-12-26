import {saveAs} from 'file-saver'
import {download} from '@/utils/request'

export default {
    name(fileName: string, isDelete = true) {
        return download('/common/download', {fileName, delete: isDelete})
    },
    resource(resource: string) {
        return download('/common/download/resource', {resource})
    },
    zip(url: string, name: string) {
        return download(url, {}, name)
    },
    saveAs
}

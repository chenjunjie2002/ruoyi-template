import {saveAs} from 'file-saver'
import {download} from '@/utils/request'

export default {
    name(fileName: string, isDelete: boolean = true): Promise<void> {
        return download('/common/download', {fileName, delete: isDelete})
    },
    resource(resource: string): Promise<void> {
        return download('/common/download/resource', {resource})
    },
    zip(url: string, name: string): Promise<void> {
        return download(url, {}, name)
    },
    saveAs
}

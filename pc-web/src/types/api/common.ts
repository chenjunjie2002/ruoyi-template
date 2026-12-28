import type {ButtonAction} from '@shared/button-actions'

/** 表格列的字段绑定、显示样式和排序选项。 */
export interface TableColumn {
    /** 列对应的字段名 */
    key: string
    /** 表头标题 */
    title?: string
    /** 表头图标 */
    icon?: string
    /** 可用宽度的分配权重 */
    weight?: number
    /** 是否支持按该列排序 */
    sortable?: boolean
    /** 单元格对齐方式 */
    align?: string
    /** 列样式类名 */
    class?: string
}

/**
 * 行操作映射，false 隐藏入口，null 暂时禁用，回调表示可执行。
 *
 * @see {@link ButtonAction}
 */
export type RowActions = Partial<Record<ButtonAction, false | null | (() => unknown)>>
/** 筛选器的草稿及已应用条件重置入口。 */
export interface FilterControls {
    /** 重置筛选草稿 */
    resetFields: () => void
    /** 重置已提交的筛选条件 */
    resetApplied: () => void
}

export type * from '@shared/types/common'
export type {UploadFileResult, UploadSource} from '@shared/types/upload'

/** 显隐列信息 */
export interface TableColumnMenu {
    /** 按显示顺序排列的列设置 */
    items: {
        /** 列标识 */
        key: string,
        /** 列名称 */
        label: string,
        /** 是否显示 */
        visible: boolean,
        /** 是否禁止隐藏 */
        locked: boolean
    }[]
    /** 切换指定列的可见性 */
    toggle: (key: string) => void
    /** 恢复列的默认可见性 */
    reset: () => void
    /** 多选统计及本页清空操作 */
    selection?: {
        /** 当前选中记录总数 */
        total: number,
        /** 本页可取消选择的记录数 */
        clearable: number,
        /** 仅取消本页可编辑的选择 */
        clearPage: () => void
    }
}

export type * from '@shared/types/system/file'

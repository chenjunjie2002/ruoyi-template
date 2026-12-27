package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 字典数据表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_dict_data`")
public class SysDictData extends BaseEntity {
    /**
     * 字典编码
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "字典编码最大长度要小于 32")
    private String id;

    /**
     * 字典排序
     */
    @TableField(value = "`dict_sort`")
    private Long dictSort;

    /**
     * 字典标签
     */
    @TableField(value = "`dict_label`")
    @Size(max = 100, message = "字典标签最大长度要小于 100")
    private String dictLabel;

    /**
     * 字典键值
     */
    @TableField(value = "`dict_value`")
    @Size(max = 100, message = "字典键值最大长度要小于 100")
    private String dictValue;

    /**
     * 样式属性（其他样式扩展）
     */
    @TableField(value = "`css_class`")
    @Size(max = 100, message = "样式属性（其他样式扩展）最大长度要小于 100")
    private String cssClass;

    /**
     * 字典标签的列表显示样式
     *
     * @see com.ruoyi.common.enums.DictListClass
     */
    @TableField(value = "`list_class`")
    @Size(max = 100, message = "表格回显样式最大长度要小于 100")
    private String listClass;

    /**
     * 是否为默认字典项
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    @TableField(value = "`is_default`")
    @Size(max = 1, message = "是否默认（Y是 N否）最大长度要小于 1")
    private String isDefault;

    /**
     * 字典项状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "状态（0正常 1停用）最大长度要小于 1")
    private String status;

    /**
     * 字典类型，关联 sys_dict_type.id
     */
    @TableField(value = "`sys_dict_type_id`")
    @Size(max = 32, message = "字典类型，关联 sys_dict_type.id最大长度要小于 32")
    @NotBlank(message = "字典类型，关联 sys_dict_type.id不能为空")
    private String sysDictTypeId;

    /** 字典类型标识，例如 sys_user_sex */
    @TableField(exist = false)
    private String dictType;

    /**
     * 判断当前字典项是否为默认选项。
     *
     * @return 默认标记为 Y 时返回 true
     */
    public boolean getDefault() {
        return UserConstants.YES.equals(isDefault);
    }

    /** 字典编码对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 字典排序对应的数据库列名 */
    public static final String COL_DICT_SORT = "dict_sort";
    /** 字典标签对应的数据库列名 */
    public static final String COL_DICT_LABEL = "dict_label";
    /** 字典键值对应的数据库列名 */
    public static final String COL_DICT_VALUE = "dict_value";
    /** 样式属性对应的数据库列名 */
    public static final String COL_CSS_CLASS = "css_class";
    /** 表格回显样式对应的数据库列名 */
    public static final String COL_LIST_CLASS = "list_class";
    /** 是否默认对应的数据库列名 */
    public static final String COL_IS_DEFAULT = "is_default";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 字典类型对应的数据库列名 */
    public static final String COL_SYS_DICT_TYPE_ID = "sys_dict_type_id";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
}
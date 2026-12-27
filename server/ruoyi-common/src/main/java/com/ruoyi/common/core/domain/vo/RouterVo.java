package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/**
 * 路由配置信息
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class RouterVo {
    /** 路由名称 */
    private String name;

    /** 前端路由地址 */
    private String path;

    /** 是否在侧边栏隐藏路由 */
    private boolean hidden;

    /** 重定向地址，noRedirect 表示面包屑不可点击 */
    private String redirect;

    /** 前端路由组件路径或布局标识 */
    private String component;

    /** 路由默认参数的 JSON 对象字符串 */
    private String query;

    /** 只有一个子路由时是否仍显示父级菜单 */
    private Boolean alwaysShow;

    /** 标题、图标、页面缓存及内链配置 */
    private MetaVo meta;

    /** 嵌套子路由列表 */
    private List<RouterVo> children;

    /**
     * 按路由协议读取隐藏标记。
     *
     * @return 为 true 时不在侧边栏展示此路由
     */
    public boolean getHidden() {
        return hidden;
    }
}

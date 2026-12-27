package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.domain.dto.SysPostCreateDto;
import com.ruoyi.common.core.domain.dto.SysPostEditDto;
import com.ruoyi.common.core.domain.dto.SysPostExportDto;
import com.ruoyi.common.core.domain.dto.SysPostListDto;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.pojo.SysPostExportPojo;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
import com.ruoyi.common.core.domain.vo.SysPostDetailVo;
import com.ruoyi.common.core.domain.vo.SysPostListVo;
import com.ruoyi.common.core.domain.vo.SysPostOptionVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import lombok.experimental.UtilityClass;

/** 映射岗位查询条件、表单资料、用户岗位选项和导出行。 */
@UtilityClass
public class SysPostConverter {

    /**
     * 提取岗位列表请求中的筛选条件。
     *
     * @param source 岗位列表请求
     * @return 供岗位查询使用的条件对象
     */
    public SysPostQueryPojo sysPostListDtoToSysPostQueryPojo(SysPostListDto source) {
        SysPostQueryPojo result = new SysPostQueryPojo();
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setStatus(source.getStatus());
        result.setFilterPostId(source.getFilterPostId());
        result.setFilterPostSort(source.getFilterPostSort());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        return result;
    }

    /**
     * 提取岗位导出请求中的筛选条件。
     *
     * @param source 岗位导出请求
     * @return 供岗位查询使用的条件对象
     */
    public SysPostQueryPojo sysPostExportDtoToSysPostQueryPojo(SysPostExportDto source) {
        SysPostQueryPojo result = new SysPostQueryPojo();
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setStatus(source.getStatus());
        result.setFilterPostId(source.getFilterPostId());
        result.setFilterPostSort(source.getFilterPostSort());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        return result;
    }

    /**
     * 从新增表单提取岗位的可写字段。
     *
     * @param source 岗位新增请求
     * @return 待新增的岗位实体
     */
    public SysPost sysPostCreateDtoToSysPost(SysPostCreateDto source) {
        SysPost result = new SysPost();
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    /**
     * 将岗位编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 岗位编辑请求
     * @return 带主键和版本号的岗位实体
     */
    public SysPost sysPostEditDtoToSysPost(SysPostEditDto source) {
        SysPost result = new SysPost();
        result.setId(source.getPostId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    /**
     * 提取岗位列表所需的展示字段。
     *
     * @param source 岗位实体
     * @return 岗位列表项，源对象为空时返回 null
     */
    public SysPostListVo sysPostToSysPostListVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysPostListVo result = new SysPostListVo();
        result.setPostId(source.getId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setFlag(source.isFlag());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    /**
     * 将岗位实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 岗位实体
     * @return 岗位详情，源对象为空时返回 null
     */
    public SysPostDetailVo sysPostToSysPostDetailVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysPostDetailVo result = new SysPostDetailVo();
        result.setPostId(source.getId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setFlag(source.isFlag());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    /**
     * 提取岗位选择器需要的字段。
     *
     * @param source 岗位实体
     * @return 岗位选项，源对象为空时返回 null
     */
    public SysPostOptionVo sysPostToSysPostOptionVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysPostOptionVo result = new SysPostOptionVo();
        result.setPostId(source.getId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setFlag(source.isFlag());
        return result;
    }

    /**
     * 提取用户详情中的岗位选项。
     *
     * @param source 岗位实体
     * @return 岗位选项，源对象为空时返回 null
     */
    public SysUserDetailVo.PostVo sysPostToSysUserDetailVoPostVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysUserDetailVo.PostVo result = new SysUserDetailVo.PostVo();
        result.setPostId(source.getId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setFlag(source.isFlag());
        return result;
    }

    /**
     * 按 Excel 模板组装岗位导出行。
     *
     * @param source 岗位实体
     * @return 一行岗位导出数据
     */
    public SysPostExportPojo sysPostToSysPostExportPojo(SysPost source) {
        SysPostExportPojo row = new SysPostExportPojo();
        row.setPostId(source.getId());
        row.setPostCode(source.getPostCode());
        row.setPostName(source.getPostName());
        row.setPostSort(source.getPostSort());
        row.setStatus(ChangeLogConstants.label(SysPost.Fields.status, source.getStatus()));
        return row;
    }
}

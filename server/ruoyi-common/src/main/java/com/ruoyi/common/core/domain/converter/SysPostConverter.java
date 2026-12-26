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

@UtilityClass
public class SysPostConverter {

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

    public SysPost sysPostCreateDtoToSysPost(SysPostCreateDto source) {
        SysPost result = new SysPost();
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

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

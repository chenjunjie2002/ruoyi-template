package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysPostCreateDto;
import com.ruoyi.common.core.domain.dto.SysPostEditDto;
import com.ruoyi.common.core.domain.dto.SysPostExportDto;
import com.ruoyi.common.core.domain.dto.SysPostListDto;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.vo.SysPostDetailVo;
import com.ruoyi.common.core.domain.vo.SysPostListVo;
import com.ruoyi.common.core.domain.vo.SysPostOptionVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysPostConverter {

    public SysPost sysPostListDtoToSysPost(SysPostListDto source) {
        SysPost result = new SysPost();
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setStatus(source.getStatus());
        result.getParams().put(SysPostListDto.Fields.filterPostId, source.getFilterPostId());
        result.getParams().put(SysPostListDto.Fields.filterPostSort, source.getFilterPostSort());
        result.getParams().put(SysPostListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysPostListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysPostListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysPostListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysPostListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysPostListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysPostListDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysPost sysPostExportDtoToSysPost(SysPostExportDto source) {
        SysPost result = new SysPost();
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setStatus(source.getStatus());
        result.getParams().put(SysPostExportDto.Fields.filterPostId, source.getFilterPostId());
        result.getParams().put(SysPostExportDto.Fields.filterPostSort, source.getFilterPostSort());
        result.getParams().put(SysPostExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysPostExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysPostExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysPostExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysPostExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysPostExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysPostExportDto.Fields.filterRemark, source.getFilterRemark());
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
        result.setPostId(source.getPostId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysPostListVo sysPostToSysPostListVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysPostListVo result = new SysPostListVo();
        result.setPostId(source.getPostId());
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
        return result;
    }

    public SysPostDetailVo sysPostToSysPostDetailVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysPostDetailVo result = new SysPostDetailVo();
        result.setPostId(source.getPostId());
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
        return result;
    }

    public SysPostOptionVo sysPostToSysPostOptionVo(SysPost source) {
        if (source == null) {
            return null;
        }
        SysPostOptionVo result = new SysPostOptionVo();
        result.setPostId(source.getPostId());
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
        result.setPostId(source.getPostId());
        result.setPostCode(source.getPostCode());
        result.setPostName(source.getPostName());
        result.setPostSort(source.getPostSort());
        result.setStatus(source.getStatus());
        result.setFlag(source.isFlag());
        return result;
    }
}

package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysNoticeCreateDto;
import com.ruoyi.common.core.domain.dto.SysNoticeEditDto;
import com.ruoyi.common.core.domain.dto.SysNoticeListDto;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.vo.SysNoticeDetailVo;
import com.ruoyi.common.core.domain.vo.SysNoticeListVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysNoticeConverter {

    public SysNotice sysNoticeListDtoToSysNotice(SysNoticeListDto source) {
        SysNotice result = new SysNotice();
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setCreateBy(source.getCreateBy());
        result.getParams().put(SysNoticeListDto.Fields.filterNoticeId, source.getFilterNoticeId());
        result.getParams().put(SysNoticeListDto.Fields.filterStatus, source.getFilterStatus());
        result.getParams().put(SysNoticeListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysNoticeListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysNoticeListDto.Fields.filterNoticeContent, source.getFilterNoticeContent());
        result.getParams().put(SysNoticeListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysNoticeListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysNoticeListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysNoticeListDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysNotice sysNoticeCreateDtoToSysNotice(SysNoticeCreateDto source) {
        SysNotice result = new SysNotice();
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysNotice sysNoticeEditDtoToSysNotice(SysNoticeEditDto source) {
        SysNotice result = new SysNotice();
        result.setNoticeId(source.getNoticeId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysNoticeListVo sysNoticeToSysNoticeListVo(SysNotice source) {
        if (source == null) {
            return null;
        }
        SysNoticeListVo result = new SysNoticeListVo();
        result.setNoticeId(source.getNoticeId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysNoticeDetailVo sysNoticeToSysNoticeDetailVo(SysNotice source) {
        if (source == null) {
            return null;
        }
        SysNoticeDetailVo result = new SysNoticeDetailVo();
        result.setNoticeId(source.getNoticeId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysNoticeTopVo.NoticeVo sysNoticeToSysNoticeTopVoNoticeVo(SysNotice source) {
        if (source == null) {
            return null;
        }
        SysNoticeTopVo.NoticeVo result = new SysNoticeTopVo.NoticeVo();
        result.setNoticeId(source.getNoticeId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setIsRead(source.getIsRead());
        return result;
    }
}

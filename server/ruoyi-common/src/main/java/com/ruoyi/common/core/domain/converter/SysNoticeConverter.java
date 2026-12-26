package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysNoticeCreateDto;
import com.ruoyi.common.core.domain.dto.SysNoticeEditDto;
import com.ruoyi.common.core.domain.dto.SysNoticeListDto;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.pojo.SysNoticeQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeDetailVo;
import com.ruoyi.common.core.domain.vo.SysNoticeListVo;
import com.ruoyi.common.core.domain.vo.SysNoticeTopVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysNoticeConverter {

    public SysNoticeQueryPojo sysNoticeListDtoToSysNoticeQueryPojo(SysNoticeListDto source) {
        SysNoticeQueryPojo result = new SysNoticeQueryPojo();
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setCreateBy(source.getCreateBy());
        result.setFilterNoticeId(source.getFilterNoticeId());
        result.setFilterStatus(source.getFilterStatus());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterNoticeContent(source.getFilterNoticeContent());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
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
        result.setId(source.getNoticeId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysNoticeListVo sysNoticeToSysNoticeListVo(SysNotice source) {
        if (source == null) {
            return null;
        }
        SysNoticeListVo result = new SysNoticeListVo();
        result.setNoticeId(source.getId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysNoticeDetailVo sysNoticeToSysNoticeDetailVo(SysNotice source) {
        if (source == null) {
            return null;
        }
        SysNoticeDetailVo result = new SysNoticeDetailVo();
        result.setNoticeId(source.getId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysNoticeTopVo.NoticeVo sysNoticeToSysNoticeTopVoNoticeVo(SysNotice source) {
        if (source == null) {
            return null;
        }
        SysNoticeTopVo.NoticeVo result = new SysNoticeTopVo.NoticeVo();
        result.setNoticeId(source.getId());
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setStatus(source.getStatus());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setIsRead(source.getIsRead());
        return result;
    }
}

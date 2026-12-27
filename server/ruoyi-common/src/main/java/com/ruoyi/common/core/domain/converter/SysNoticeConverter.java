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

/** 转换公告查询条件、正文和首页阅读状态。 */
@UtilityClass
public class SysNoticeConverter {

    /**
     * 提取通知公告列表请求中的筛选条件。
     *
     * @param source 通知公告列表请求
     * @return 供通知公告查询使用的条件对象
     */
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

    /**
     * 从新增表单提取通知公告的可写字段。
     *
     * @param source 通知公告新增请求
     * @return 待新增的通知公告实体
     */
    public SysNotice sysNoticeCreateDtoToSysNotice(SysNoticeCreateDto source) {
        SysNotice result = new SysNotice();
        result.setNoticeTitle(source.getNoticeTitle());
        result.setNoticeType(source.getNoticeType());
        result.setNoticeContent(source.getNoticeContent());
        result.setStatus(source.getStatus());
        result.setRemark(source.getRemark());
        return result;
    }

    /**
     * 将通知公告编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 通知公告编辑请求
     * @return 带主键和版本号的通知公告实体
     */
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

    /**
     * 提取通知公告列表所需的展示字段。
     *
     * @param source 通知公告实体
     * @return 通知公告列表项，源对象为空时返回 null
     */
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

    /**
     * 将通知公告实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 通知公告实体
     * @return 通知公告详情，源对象为空时返回 null
     */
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

    /**
     * 将公告转换为带当前用户已读状态的首页摘要。
     *
     * @param source 包含阅读标记的公告
     * @return 首页公告项，源对象为空时返回 null
     */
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

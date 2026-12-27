package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysNoticeReadListDto;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import lombok.experimental.UtilityClass;

/** 将公告阅读明细的筛选条件转换为内部查询对象。 */
@UtilityClass
public class SysNoticeReadConverter {

    /**
     * 提取公告已读记录列表请求中的筛选条件。
     *
     * @param source 公告已读记录列表请求
     * @return 供公告已读记录查询使用的条件对象
     */
    public SysNoticeReadQueryPojo sysNoticeReadListDtoToSysNoticeReadQueryPojo(SysNoticeReadListDto source) {
        SysNoticeReadQueryPojo result = new SysNoticeReadQueryPojo();
        result.setNoticeId(source.getNoticeId());
        result.setKeyword(source.getKeyword());
        result.setFilterUserName(source.getFilterUserName());
        result.setFilterNickName(source.getFilterNickName());
        result.setFilterDeptName(source.getFilterDeptName());
        result.setFilterPhonenumber(source.getFilterPhonenumber());
        result.setBeginReadTime(source.getBeginReadTime());
        result.setEndReadTime(source.getEndReadTime());
        result.setFilterReadId(source.getFilterReadId());
        result.setFilterUserId(source.getFilterUserId());
        return result;
    }
}

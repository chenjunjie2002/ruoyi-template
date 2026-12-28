package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysLogininforExportDto;
import com.ruoyi.common.core.domain.dto.SysLogininforListDto;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.pojo.SysLogininforExportPojo;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import com.ruoyi.common.core.domain.vo.SysLogininforListVo;
import com.ruoyi.common.enums.LoginStatus;
import lombok.experimental.UtilityClass;

/** 将登录日志筛选条件、列表项和导出行转换为各自的接口格式。 */
@UtilityClass
public class SysLogininforConverter {

    /**
     * 提取登录日志列表请求中的筛选条件。
     *
     * @param source 登录日志列表请求
     * @return 供登录日志查询使用的条件对象
     */
    public SysLogininforQueryPojo sysLogininforListDtoToSysLogininforQueryPojo(SysLogininforListDto source) {
        SysLogininforQueryPojo result = new SysLogininforQueryPojo();
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterInfoId(source.getFilterInfoId());
        result.setFilterLoginLocation(source.getFilterLoginLocation());
        result.setFilterOs(source.getFilterOs());
        result.setFilterBrowser(source.getFilterBrowser());
        result.setFilterMsg(source.getFilterMsg());
        result.setBeginLoginTime(source.getBeginLoginTime());
        result.setEndLoginTime(source.getEndLoginTime());
        result.setOrderByColumn(source.getOrderByColumn());
        result.setIsAsc(source.getIsAsc());
        return result;
    }

    /**
     * 提取登录日志导出请求中的筛选条件。
     *
     * @param source 登录日志导出请求
     * @return 供登录日志查询使用的条件对象
     */
    public SysLogininforQueryPojo sysLogininforExportDtoToSysLogininforQueryPojo(SysLogininforExportDto source) {
        SysLogininforQueryPojo result = new SysLogininforQueryPojo();
        result.setUserName(source.getUserName());
        result.setIpaddr(source.getIpaddr());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterInfoId(source.getFilterInfoId());
        result.setFilterLoginLocation(source.getFilterLoginLocation());
        result.setFilterOs(source.getFilterOs());
        result.setFilterBrowser(source.getFilterBrowser());
        result.setFilterMsg(source.getFilterMsg());
        result.setBeginLoginTime(source.getBeginLoginTime());
        result.setEndLoginTime(source.getEndLoginTime());
        result.setOrderByColumn(source.getOrderByColumn());
        result.setIsAsc(source.getIsAsc());
        return result;
    }

    /**
     * 提取登录日志列表所需的展示字段。
     *
     * @param source 登录日志实体
     * @return 登录日志列表项，源对象为空时返回 null
     */
    public SysLogininforListVo sysLogininforToSysLogininforListVo(SysLogininfor source) {
        if (source == null) {
            return null;
        }
        SysLogininforListVo result = new SysLogininforListVo();
        result.setInfoId(source.getId());
        result.setUserName(source.getUserName());
        result.setStatus(source.getStatus());
        result.setIpaddr(source.getIpaddr());
        result.setLoginLocation(source.getLoginLocation());
        result.setBrowser(source.getBrowser());
        result.setOs(source.getOs());
        result.setMsg(source.getMsg());
        result.setLoginTime(source.getLoginTime());
        return result;
    }

    /**
     * 按 Excel 模板组装登录日志导出行。
     *
     * @param source 登录日志实体
     * @return 一行登录日志导出数据
     */
    public SysLogininforExportPojo sysLogininforToSysLogininforExportPojo(SysLogininfor source) {
        SysLogininforExportPojo row = new SysLogininforExportPojo();
        row.setInfoId(source.getId());
        row.setUserName(source.getUserName());
        row.setStatus(LoginStatus.SUCCESS.getValue().equals(source.getStatus())
                ? LoginStatus.SUCCESS.getLabel() : LoginStatus.FAILURE.getLabel());
        row.setIpaddr(source.getIpaddr());
        row.setLoginLocation(source.getLoginLocation());
        row.setBrowser(source.getBrowser());
        row.setOs(source.getOs());
        row.setMsg(source.getMsg());
        row.setLoginTime(source.getLoginTime());
        return row;
    }
}

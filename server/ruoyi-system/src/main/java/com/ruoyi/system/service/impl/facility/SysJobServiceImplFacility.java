package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysJob;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysJobServiceImplFacility {
    public void checkParameters(SysJob job, boolean create, boolean validCron) {
        String action = (create ? "新增" : "修改") + "任务'" + job.getJobName() + "'失败，";
        if (!validCron) {
            throw new ServiceException(action + "Cron表达式不正确");
        }
        String target = job.getInvokeTarget();
        if (StrUtil.containsIgnoreCase(target, Constants.LOOKUP_RMI)) {
            throw new ServiceException(action + "目标字符串不允许'rmi'调用");
        }
        if (StringUtils.containsAnyIgnoreCase(target, Constants.LOOKUP_LDAP, Constants.LOOKUP_LDAPS)) {
            throw new ServiceException(action + "目标字符串不允许'ldap(s)'调用");
        }
        if (StringUtils.containsAnyIgnoreCase(target, Constants.HTTP, Constants.HTTPS)) {
            throw new ServiceException(action + "目标字符串不允许'http(s)'调用");
        }
        if (StrUtil.isBlank(target) || StringUtils.containsAnyIgnoreCase(target, Constants.JOB_ERROR_STR)) {
            throw new ServiceException(action + "目标字符串存在违规");
        }
    }

    public void checkAllowed(SysJob job, boolean create, boolean allowed) {
        if (!allowed) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "任务'" + job.getJobName() + "'失败，目标字符串不在白名单内");
        }
    }

    public SysJob requireJob(SysJob job) {
        checkExisting(job != null);
        return job;
    }

    public void checkIds(Long[] ids) {
        if (ArrayUtil.isEmpty(ids) || ArrayUtil.hasNull(ids)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
    }

    public void checkExisting(boolean exists) {
        if (!exists) {
            throw new ServiceException("任务不存在或已过期！");
        }
    }
}

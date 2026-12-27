package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysLogininforMapper;
import com.ruoyi.system.service.ISysLogininforService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 记录和查询登录日志，支持批量删除和清空。
 *
 * @author ruoyi
 */
@Service
public class SysLogininforServiceImpl extends ServiceImpl<SysLogininforMapper, SysLogininfor> implements ISysLogininforService {

    /**
     * 将登录时间设为当前时间并保存登录日志。
     *
     * @param logininfor 待记录的登录结果与客户端信息
     */
    @Override
    public void insertLogininfor(SysLogininfor logininfor) {
        logininfor.setLoginTime(new Date());
        int rows = baseMapper.insert(logininfor);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
    }

    /**
     * 按条件查询全部登录日志，用于导出等不分页的场景。
     *
     * @param logininfor 登录日志筛选条件
     * @return 匹配的登录日志列表
     */
    @Override
    public List<SysLogininfor> selectLogininforList(SysLogininforQueryPojo logininfor) {
        return baseMapper.selectLogininforList(logininfor, null);
    }

    /**
     * 分页查询登录日志。
     *
     * @param logininfor 登录日志筛选条件
     * @param page 请求页码和每页条数
     * @return 填入登录日志列表和总数的分页对象
     */
    @Override
    public IPage<SysLogininfor> selectLogininforList(SysLogininforQueryPojo logininfor, IPage<SysLogininfor> page) {
        return page.setRecords(baseMapper.selectLogininforList(logininfor, page));
    }

    /**
     * 校验并去重编号后批量删除登录日志。
     *
     * @param infoIds 登录日志编号数组
     * @return 实际删除的日志数
     */
    @Override
    public int deleteLogininforByIds(String[] infoIds) {
        if (infoIds == null || infoIds.length == 0 || Arrays.stream(infoIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(infoIds).distinct().sorted().toList();
        return baseMapper.deleteByIds(ids);
    }

    /** 清除创建时间不晚于当前时刻的登录日志。 */
    @Override
    public void cleanLogininfor() {
        baseMapper.delete(Wrappers.<SysLogininfor>lambdaQuery().le(SysLogininfor::getCreateTime, LocalDateTime.now()));
    }

    /**
     * 批量插入登录日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的登录日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysLogininfor> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除登录日志，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的登录日志主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新登录日志，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysLogininfor> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增登录日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的登录日志列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysLogininfor> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入登录日志，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的登录日志
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysLogininfor record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入登录日志，遇到重复键时更新相应字段。
     *
     * @param record 待写入的登录日志，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysLogininfor record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}

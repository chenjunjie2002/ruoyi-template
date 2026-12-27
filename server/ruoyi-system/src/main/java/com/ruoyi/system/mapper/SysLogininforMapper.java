package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 保存登录日志并按登录信息筛选记录。
 *
 * @author ruoyi
 */
public interface SysLogininforMapper extends BaseMapper<SysLogininfor> {
    /**
     * 按条件查询登录日志。
     *
     * @param query 登录日志筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的登录日志列表
     */
    List<SysLogininfor> selectLogininforList(@Param("query") SysLogininforQueryPojo query, @Param("page") IPage<SysLogininfor> page);

    /**
     * 批量插入登录日志，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的登录日志列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysLogininfor> list);

    /**
     * 按主键批量物理删除登录日志，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的登录日志主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新登录日志，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysLogininfor> list);

    /**
     * 批量新增登录日志，空值字段使用数据库列的默认值。
     *
     * @param list 非空的登录日志列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysLogininfor> list);

    /**
     * 插入登录日志，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的登录日志
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysLogininfor record);

    /**
     * 仅使用有值的字段插入登录日志，遇到重复键时更新相应字段。
     *
     * @param record 待写入的登录日志，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysLogininfor record);
}

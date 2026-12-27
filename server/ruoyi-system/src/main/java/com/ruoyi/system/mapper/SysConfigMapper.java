package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 读取和维护系统参数，删除时按主键顺序锁定待检查的配置。
 *
 * @author ruoyi
 */
public interface SysConfigMapper extends BaseMapper<SysConfig> {
    /**
     * 按条件查询系统参数。
     *
     * @param query 系统参数筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的系统参数列表
     */
    List<SysConfig> selectConfigList(@Param("query") SysConfigQueryPojo query, @Param("page") IPage<SysConfig> page);

    /**
     * 按主键顺序锁定尚未删除的系统参数，供删除前校验。
     *
     * @param ids 待删除的系统参数编号列表
     * @return 锁定的系统参数，不含已删除或不存在的记录
     */
    List<SysConfig> lockForRemoval(@Param("ids") List<String> ids);

    /**
     * 批量插入系统参数，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的系统参数列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysConfig> list);

    /**
     * 按主键批量物理删除系统参数，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的系统参数主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新系统参数，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysConfig> list);

    /**
     * 批量新增系统参数，空值字段使用数据库列的默认值。
     *
     * @param list 非空的系统参数列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysConfig> list);

    /**
     * 插入系统参数，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的系统参数
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysConfig record);

    /**
     * 仅使用有值的字段插入系统参数，遇到重复键时更新相应字段。
     *
     * @param record 待写入的系统参数，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysConfig record);
}

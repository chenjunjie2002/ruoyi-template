package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/** 维护公历日期及跨年放假、补班安排。 */
public interface SysHolidayMapper extends BaseMapper<SysHoliday> {
    /**
     * 锁定年度放假安排涉及的日期，包含跨年及已撤销的安排。
     *
     * @param year 公告所属公历年
     * @return 供比较本次公告变化的日期记录
     */
    List<SysHoliday> lockSchedule(@Param("year") int year);

    /**
     * 批量写入放假和补班安排，已有日期保留原编号及创建信息。
     *
     * @param list 待同步的日期记录
     * @return 数据库返回的受影响行数
     */
    int saveSchedule(@Param("list") List<SysHoliday> list);

    /**
     * 补齐日历日期，保留已存在日期的安排。
     *
     * @param list 需要保证存在的日期列表
     * @return 数据库返回的受影响行数
     */
    int ensureDays(@Param("list") List<SysHoliday> list);

    /**
     * 批量插入日历日期，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的日历日期列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysHoliday> list);

    /**
     * 按主键批量物理删除日历日期，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的日历日期主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新日历日期，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysHoliday> list);

    /**
     * 批量新增日历日期，空值字段使用数据库列的默认值。
     *
     * @param list 非空的日历日期列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysHoliday> list);

    /**
     * 插入日历日期，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的日历日期
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysHoliday record);

    /**
     * 仅使用有值的字段插入日历日期，遇到重复键时更新相应字段。
     *
     * @param record 待写入的日历日期，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysHoliday record);
}

package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;

import java.util.List;

/** 按公历年查询日历并同步外部节假日公告。 */
public interface ISysHolidayService extends IService<SysHoliday> {
    /**
     * 读取公历年日历，按需补齐缺失日期和本地历法事件，查询期间不访问外部公告接口。
     *
     * @param year 待查询的公历年
     * @return 包含节日、节气和调休安排的年度日历
     */
    HolidayCalendarVo getYear(int year);

    /**
     * 拉取并校验年度公告，锁定日期后同步放假、补班和事件，防止覆盖较新的同步结果。
     *
     * @param year 需要同步的公告年份
     * @return 同步后的年度日历
     */
    HolidayCalendarVo refreshYear(int year);

    /**
     * 批量插入日历日期，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的日历日期列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysHoliday> list);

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
    int updateBatch(List<SysHoliday> list);

    /**
     * 批量新增日历日期，空值字段使用数据库列的默认值。
     *
     * @param list 非空的日历日期列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysHoliday> list);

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

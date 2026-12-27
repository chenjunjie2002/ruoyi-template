package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.dto.RegionEditDto;
import com.ruoyi.common.core.domain.dto.RegionStatusDto;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.core.domain.vo.RegionDetailVo;
import com.ruoyi.common.core.domain.vo.RegionListVo;
import com.ruoyi.common.core.domain.vo.RegionOptionVo;

import java.util.List;

/** 按行政区划代码维护地区层级和启停状态。 */
public interface ISysRegionService extends IService<SysRegion>{


    /**
     * 按主键批量更新地区，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(List<SysRegion> list);

    /**
     * 逐条拼接地区更新语句，仅写入有值的字段。
     *
     * @param list 非空地区列表，每项需有主键和至少一个更新值
     * @return 驱动返回的更新计数
     */
    int updateBatchUseMultiQuery(List<SysRegion> list);

    /**
     * 批量插入地区，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的地区列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysRegion> list);

    /**
     * 按主键批量物理删除地区，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的地区主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 批量新增地区，空值字段使用数据库列的默认值。
     *
     * @param list 非空的地区列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysRegion> list);

    /**
     * 插入地区，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的地区
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysRegion record);

    /**
     * 仅使用有值的字段插入地区，遇到重复键时更新相应字段。
     *
     * @param record 待写入的地区，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysRegion record);


    /**
     * 查询未删除的各级行政区划。
     *
     * @return 按显示顺序和行政区划代码排序的地区列表
     */
    List<RegionListVo> listRegions();

    /**
     * 查询地区选择器所需的层级、状态、邮编及中心点等信息。
     *
     * @return 按显示顺序和行政区划代码排序的地区选项
     */
    List<RegionOptionVo> options();

    /**
     * 校验行政区划代码并读取地区编辑资料。
     *
     * @param code 行政区划代码
     * @return 包含版本号的地区详情
     */
    RegionDetailVo detail(String code);

    /**
     * 校验行政区划代码、中心点和上下级关系后新增地区。
     *
     * @param regionCreateDto 地区新增请求
     */
    void addRegion(RegionCreateDto regionCreateDto);

    /**
     * 锁定并校验行政层级后按版本更新地区，允许清空简称、邮编和中心点。
     *
     * @param regionEditDto 包含区划代码和原版本号的地区编辑请求
     */
    void editRegion(RegionEditDto regionEditDto);

    /**
     * 按行政区划代码和版本号调整启停状态。
     *
     * @param regionStatusDto 包含区划代码、目标状态和原版本号的请求
     */
    void changeStatus(RegionStatusDto regionStatusDto);
}

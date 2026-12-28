package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ReUtil;
import com.ruoyi.common.core.domain.dto.RegionCreateDto;
import com.ruoyi.common.core.domain.entity.SysRegion;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.RegionLevel;
import com.ruoyi.common.exception.ServiceException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

import java.util.List;
import java.util.Set;

import static com.ruoyi.common.constant.RegionConstants.*;

/** 校验地区代码、坐标和行政层级。 */
@UtilityClass
public class SysRegionServiceImplFacility {
    /**
     * 对新增、编辑和启停地区的请求执行注解校验，优先返回区划代码错误。
     *
     * @param <T> 待校验的地区请求类型
     * @param validator 请求字段校验器
     * @param dto 待校验的地区请求
     * @throws ServiceException 地区代码或其他请求字段不符合约束
     */
    public <T> void checkParameters(Validator validator, T dto) {
        Set<ConstraintViolation<T>> errors = validator.validate(dto);
        if (errors.isEmpty()) {
            return;
        }
        if (errors.stream().anyMatch((ConstraintViolation<T> error) ->
                RegionCreateDto.Fields.regionCode.equals(error.getPropertyPath().toString()))) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_INVALID);
        }
        throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT).setMessage(errors.iterator().next().getMessage());
    }

    /**
     * 校验中心经纬度同时填写或同时清空。
     *
     * @param region 待保存的地区
     * @throws ServiceException 仅填写了一个坐标分量
     */
    public void checkCenter(SysRegion region) {
        if ((region.getCenterLongitude() == null) != (region.getCenterLatitude() == null)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT).setMessage("中心经度和纬度须同时填写或同时清空");
        }
    }

    /**
     * 校验行政区划代码为首位非零的六位数字。
     *
     * @param code 地区代码原文
     * @throws ServiceException 地区代码缺失或格式不正确
     */
    public void checkCode(String code) {
        if (code == null || !ReUtil.isMatch(CODE, code)) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_INVALID);
        }
    }

    /**
     * 确认行政区划记录仍存在。
     *
     * @param region 按代码查到的记录
     * @return 已确认存在的地区
     * @throws ServiceException 地区不存在
     */
    public SysRegion requireRegion(SysRegion region) {
        if (region == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_NOT_FOUND);
        }
        return region;
    }

    /**
     * 校验地区代码和行政层级。新增或迁入时还要检查上级路径是否启用。
     *
     * @param region 待保存的地区
     * @param rows 锁定的当前地区、上级及其上级记录
     * @param create 是否为新增操作
     * @return 已有地区的行政级别发生变化时返回 true
     * @throws ServiceException 代码冲突、地区缺失或上级路径无效
     */
    public boolean validateHierarchy(SysRegion region, List<SysRegion> rows, boolean create) {
        String code = region.getId();
        SysRegion current = rows.stream().filter((SysRegion r) -> code.equals(r.getId())).findFirst().orElse(null);
        if (create && current != null) {
            throw new ServiceException(ErrorCodeEnums.REGION_CODE_EXISTS);
        }
        if (!create) {
            requireRegion(current);
        }
        SysRegion parent = rows.stream().filter((SysRegion r) -> region.getSysRegionId().equals(r.getId())).findFirst().orElse(null);
        checkParent(region, parent);
        // 停用路径仍可用于原有记录的回显、改名，不允许后续新增或迁入。
        if (parent != null && (current == null || !parent.getId().equals(current.getSysRegionId()))) {
            boolean activePath = ROOT.equals(parent.getSysRegionId()) || rows.stream()
                    .anyMatch((SysRegion row) -> row.getId().equals(parent.getSysRegionId()) && EnableStatus.NORMAL.getValue().equals(row.getStatus()));
            if (!EnableStatus.NORMAL.getValue().equals(parent.getStatus()) || !activePath) {
                throw new ServiceException(ErrorCodeEnums.REGION_PARENT_NOT_FOUND).setMessage("上级地区已停用，请重新选择");
            }
        }
        return current != null && !current.getRegionLevel().equals(region.getRegionLevel());
    }

    /**
     * 校验调整行政级别后下级仍处于更低层级。
     *
     * @param conflict 是否存在级别冲突的下级
     * @throws ServiceException 需先调整下级地区的行政级别
     */
    public void checkChildLevel(boolean conflict) {
        if (conflict) {
            throw new ServiceException(ErrorCodeEnums.REGION_CHILD_LEVEL_CONFLICT);
        }
    }

    /**
     * 校验省级节点挂在根下，其他地区的上级必须具有更高行政级别。
     *
     * @param region 待保存的地区
     * @param parent 目标上级，省级地区可为空
     * @throws ServiceException 上级缺失、自引用或行政级别不符合要求
     */
    private void checkParent(SysRegion region, SysRegion parent) {
        if (RegionLevel.PROVINCE.getValue().equals(region.getRegionLevel())) {
            if (!ROOT.equals(region.getSysRegionId())) {
                throw new ServiceException(ErrorCodeEnums.REGION_PROVINCE_HAS_PARENT);
            }
            return;
        }
        if (parent == null) {
            throw new ServiceException(ErrorCodeEnums.REGION_PARENT_NOT_FOUND);
        }
        // 每条边严格从低级别指向高级别，允许省直管区县，不允许自引用或环。
        if (region.getId().equals(region.getSysRegionId())
                || parent.getRegionLevel() >= region.getRegionLevel()) {
            throw new ServiceException(ErrorCodeEnums.REGION_PARENT_LEVEL_INVALID);
        }
    }
}

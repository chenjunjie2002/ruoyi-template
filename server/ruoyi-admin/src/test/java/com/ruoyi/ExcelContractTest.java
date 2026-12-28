package com.ruoyi;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.converter.SysConfigConverter;
import com.ruoyi.common.core.domain.converter.SysDictDataConverter;
import com.ruoyi.common.core.domain.converter.SysDictTypeConverter;
import com.ruoyi.common.core.domain.converter.SysLogininforConverter;
import com.ruoyi.common.core.domain.converter.SysOperLogConverter;
import com.ruoyi.common.core.domain.converter.SysPostConverter;
import com.ruoyi.common.core.domain.converter.SysRoleConverter;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.SysUserImportTemplateDto;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.SysOperLogExportPojo;
import com.ruoyi.common.core.domain.pojo.SysOperLogPartPojo;
import com.ruoyi.common.core.domain.pojo.SysUserExportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.LogSource;
import com.ruoyi.common.enums.LoginStatus;
import com.ruoyi.common.enums.OperatorType;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.common.enums.YesNo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.impl.facility.SysOperLogServiceImplFacility;
import com.ruoyi.web.controller.business.SysUserController;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 以实际的 XLSX 字节验证表头、转换、长编号和日志分段。 */
class ExcelContractTest {
    /** 用于检验表格编号精度的测试主键。 */
    private static final String ID = "1234567890123456789";

    /**
     * 验证导入按模板表头绑定并保留部门和电话的文本格式。
     *
     * @throws IOException 读写 Excel 测试工作簿失败时
     */
    @Test
    void importUsesTemplateHeadersAndPreservesDepartmentAndPhoneAsText() throws IOException {
        MockHttpServletResponse template = new MockHttpServletResponse();
        new SysUserController().importTemplate(new SysUserImportTemplateDto(), template);
        assertThat(template.getHeader("Content-Disposition")).contains(".xlsx");
        List<Map<Integer, String>> rows = EasyExcel.read(new ByteArrayInputStream(template.getContentAsByteArray()))
                .headRowNumber(0).sheet().doReadSync();
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst().values()).containsExactly("部门编号", "登录名称", "用户名称", "用户邮箱", "手机号码", "用户性别", "账号状态");

        SysUserImportPojo input = new SysUserImportPojo(ID, "alex", "小明", "a@example.test", "13800000000", "男", "正常");
        SysUserImportPojo row = roundTrip(input);
        SysUser user = SysUserConverter.sysUserImportPojoToSysUser(row);
        assertThat(user.getSysDeptId()).isEqualTo(ID);
        assertThat(user.getUserName()).isEqualTo("alex");
        assertThat(user.getPhonenumber()).isEqualTo(input.getPhonenumber());
        assertThat(user.getStatus()).isEqualTo(UserStatus.OK.getValue());
        assertThat(user.getPassword()).isNull();

        user.setId(ID);
        user.setDept(new SysDept().setDeptName("研发部").setLeader("王先生"));
        user.setLoginDate(new Date());
        SysUserExportPojo exported = roundTrip(SysUserConverter.sysUserToSysUserExportPojo(user));
        assertThat(exported.getUserId()).isEqualTo(ID);
        assertThat(exported.getSex()).isEqualTo("男");
        assertThat(exported.getStatus()).isEqualTo("正常");
        assertThat(exported.getDeptName()).isEqualTo("研发部");
        assertThat(exported.getLeader()).isEqualTo("王先生");
        row.setSex("不正确");
        assertThatThrownBy(() -> SysUserConverter.sysUserImportPojoToSysUser(row))
                .isInstanceOf(ServiceException.class).hasMessageContaining("用户性别");
    }

    /**
     * 验证管理数据导出后使用可读的业务值。
     *
     * @throws IOException 读写 Excel 测试工作簿失败时
     */
    @Test
    void managementExportsHaveReadableBusinessValues() throws IOException {
        SysConfig config = new SysConfig().setId(ID).setConfigType(YesNo.YES.getValue());
        assertThat(roundTrip(SysConfigConverter.sysConfigToSysConfigExportPojo(config)).getConfigType()).isEqualTo("是");
        SysDictData data = new SysDictData().setId(ID).setIsDefault(YesNo.YES.getValue());
        assertThat(roundTrip(SysDictDataConverter.sysDictDataToSysDictDataExportPojo(data)).getIsDefault()).isEqualTo("是");
        SysDictType type = new SysDictType().setId(ID).setStatus(EnableStatus.NORMAL.getValue());
        assertThat(roundTrip(SysDictTypeConverter.sysDictTypeToSysDictTypeExportPojo(type)).getStatus()).isEqualTo("正常");
        SysPost post = new SysPost().setId(ID).setStatus(UserStatus.DISABLE.getValue());
        assertThat(roundTrip(SysPostConverter.sysPostToSysPostExportPojo(post)).getStatus()).isEqualTo("停用");
        SysRole role = new SysRole().setId(ID).setStatus(EnableStatus.DISABLED.getValue());
        assertThat(roundTrip(SysRoleConverter.sysRoleToSysRoleExportPojo(role)).getStatus()).isEqualTo("停用");
        SysLogininfor log = new SysLogininfor().setId(ID).setStatus(LoginStatus.SUCCESS.getValue());
        assertThat(roundTrip(SysLogininforConverter.sysLogininforToSysLogininforExportPojo(log)).getStatus()).isEqualTo("成功");
    }

    /** 验证跨工作表的日志摘要和分段详情保留顺序及 Unicode 字符。 */
    @Test
    void logSummariesAndDetailPartsKeepOrderAndUnicodeAcrossSheets() {
        String content = "a".repeat(OperLogConstants.CELL_TEXT_LIMIT - 1) + "😀结尾";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ExcelWriter writer = EasyExcel.write(out).build()) {
            WriteSheet summary = SysOperLogServiceImplFacility.summarySheet(0);
            SysOperLog entry = new SysOperLog().setId(ID).setBusinessType(BusinessType.EXPORT.getValue())
                    .setOperatorType(OperatorType.MANAGE.getValue()).setLogSource(LogSource.CONTROLLER.getValue());
            writer.write(List.of(SysOperLogConverter.sysOperLogToSysOperLogExportPojo(entry)), summary);
            AtomicLong index = new AtomicLong(OperLogConstants.SHEET_DATA_ROWS - 1);
            SysOperLogServiceImplFacility.writeParts(writer, index, ID, "请求体", content);
            SysOperLogServiceImplFacility.writeParts(writer, index, ID, "响应体", null);
            writer.write(List.of(SysOperLogConverter.sysOperLogToSysOperLogExportPojo(entry.setId("2"))), summary);
        }
        List<SysOperLogExportPojo> rows = EasyExcel.read(new ByteArrayInputStream(out.toByteArray()))
                .head(SysOperLogExportPojo.class).sheet("操作日志").doReadSync();
        assertThat(rows).extracting(SysOperLogExportPojo::getOperId).containsExactly(ID, "2");
        assertThat(rows.getFirst().getBusinessType()).isEqualTo("导出");
        assertThat(rows.getFirst().getOperatorType()).isEqualTo("后台用户");
        SysOperLogPartPojo first = part(out, "报文明细1");
        SysOperLogPartPojo last = part(out, "报文明细2");
        assertThat(first.getOperId()).isEqualTo(ID);
        assertThat(first.getPart()).isOne();
        assertThat(last.getPart()).isEqualTo(2);
        assertThat(first.getContent() + last.getContent()).isEqualTo(content);
    }

    /**
     * 从指定工作表读取并核对唯一一行日志详情。
     *
     * @param out 导出工作簿的字节缓冲区
     * @param sheet 从零开始的工作表序号
     * @return 工作表内的日志详情分段
     */
    private SysOperLogPartPojo part(ByteArrayOutputStream out, String sheet) {
        List<SysOperLogPartPojo> parts = EasyExcel.read(new ByteArrayInputStream(out.toByteArray()))
                .head(SysOperLogPartPojo.class).sheet(sheet).doReadSync();
        assertThat(parts).hasSize(1);
        return parts.getFirst();
    }

    /**
     * 将一行数据导出为 Excel 后按原类型重新读取。
     *
     * @param <T> Excel 数据行的模型类型
     * @param row 用于往返校验的数据行
     * @return 重新读取的数据行
     * @throws IOException 读写 Excel 测试工作簿失败时
     */
    private <T> T roundTrip(T row) throws IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();
        @SuppressWarnings("unchecked")
        Class<T> type = (Class<T>) row.getClass();
        FileUtils.writeExcel(response, "数据", type, List.of(row));
        List<T> rows = EasyExcel.read(new ByteArrayInputStream(response.getContentAsByteArray()))
                .head(type).sheet().doReadSync();
        assertThat(rows).hasSize(1);
        return rows.getFirst();
    }
}

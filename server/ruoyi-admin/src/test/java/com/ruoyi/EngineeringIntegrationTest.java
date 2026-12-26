package com.ruoyi;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysDictDataQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysDictTypeQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysDictDataMapper;
import com.ruoyi.system.mapper.SysDictTypeMapper;
import com.ruoyi.system.mapper.SysMenuMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysPostService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 对 doc/sql/init.sql 和工程改造增量脚本初始化的隔离库检查映射、权限及写入行为。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_ENGINEERING_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:(?!3306/)[0-9]+/.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class, properties = "xxl.job.enabled=false")
@Transactional
class EngineeringIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ISysUserService users;
    @Autowired private ISysRoleService roles;
    @Autowired private ISysDeptService depts;
    @Autowired private ISysMenuService menus;
    @Autowired private SysMenuMapper menuMapper;
    @Autowired private SysDictTypeMapper dictTypes;
    @Autowired private SysDictDataMapper dictData;
    @Autowired private SysUserMapper userMapper;
    @Autowired private SysUserRoleMapper links;

    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    private void login(SysUser user) {
        var viewer = new LoginUser(user.getId(), user.getSysDeptId(), user, Set.of(Constants.ALL_PERMISSION));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(viewer, null, List.of()));
    }

    @Test
    void allManagedTablesMatchTheDatabaseAndUseTheInheritedAuditFields() {
        var tables = new HashSet<>(jdbc.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name NOT IN
                    ('gen_table', 'gen_table_column', 'sys_job', 'sys_job_log')
                """, String.class));
        assertThat(tables).hasSize(23);
        for (var info : TableInfoHelper.getTableInfos()) {
            String table = info.getTableName().replace("`", "");
            if (!table.startsWith("sys_")) {
                continue;
            }
            assertThat(tables.remove(table)).as(table).isTrue();
            assertThat(BaseEntity.class.isAssignableFrom(info.getEntityType())).as(table).isTrue();
            assertThat(info.isWithVersion()).as(table).isTrue();
            assertThat(info.isWithLogicDelete()).as(table)
                    .isEqualTo(!Set.of("sys_oper_log", "sys_logininfor").contains(table));
            var columns = new HashSet<String>();
            info.getFieldList().forEach(field -> columns.add(field.getColumn().replace("`", "")));
            if (info.havePK()) {
                assertThat(info.getKeyProperty()).as(table).isEqualTo("id");
                columns.add(info.getKeyColumn().replace("`", ""));
            } else {
                assertThat(table).isIn("sys_role_dept", "sys_role_menu", "sys_user_role", "sys_user_post");
            }
            assertThat(columns).as(table).containsExactlyInAnyOrderElementsOf(jdbc.queryForList("""
                    SELECT column_name FROM information_schema.columns
                    WHERE table_schema = DATABASE() AND table_name = ?
                    """, String.class, table));
        }
        assertThat(tables).isEmpty();
    }

    @Test
    void pageAndExportUseTheSameFiltersAndServerSidePermissions() {
        SysUser admin = users.selectUserById(UserConstants.ADMIN_USER_ID);
        login(admin);
        var filter = new SysUserQueryPojo();
        var all = users.selectUserList(filter);
        var result = PageRes.from(users.selectUserList(filter, new Page<>(2, 1)), SysUser::getId);
        assertThat(result.getTotal()).isEqualTo(all.size());
        assertThat(result.getPages()).isEqualTo(all.size());
        assertThat(result.getData()).containsExactly(all.get(1).getId());
        assertThat(roles.selectRoleList(new SysRoleQueryPojo(), new Page<>(1, 1)).getTotal()).isPositive();
        assertThat(depts.selectDeptList(new SysDeptQueryPojo())).isNotEmpty();
        assertThat(menus.selectMenuList(new SysMenuQueryPojo(), admin.getId())).isNotEmpty();
        SysUser viewer = users.selectUserById("2");
        var role = new SysRole("2").setStatus(UserConstants.ROLE_NORMAL);
        viewer.setRoles(List.of(role));
        login(viewer);
        filter.setScope(new DataScopePojo().setUnrestricted(true));
        assertThat(users.selectUserList(filter)).isEmpty();
        role.setDataScope(Constants.Dept.DATA_SCOPE_SELF);
        assertThat(users.selectUserList(filter, new Page<>(1, 10)).getRecords())
                .extracting(SysUser::getId).containsExactly(viewer.getId());
        assertThat(users.selectUserList(filter.setFilterUserId(admin.getId()))).isEmpty();
        assertThat(depts.selectDeptList(new SysDeptQueryPojo())).isEmpty();
        role.setDataScope(Constants.Dept.DATA_SCOPE_DEPT);
        assertThat(depts.selectDeptList(new SysDeptQueryPojo())).hasSize(1);
        role.setDataScope(Constants.Dept.DATA_SCOPE_DEPT_AND_CHILD);
        viewer.setSysDeptId("100");
        assertThat(users.selectUserList(new SysUserQueryPojo())).hasSize(all.size());
        role.setDataScope(Constants.Dept.DATA_SCOPE_CUSTOM);
        assertThat(users.selectUserList(new SysUserQueryPojo())).isNotEmpty();
        assertThat(roles.selectRoleList(new SysRoleQueryPojo(), new Page<>(1, 10)).getTotal()).isPositive();
    }

    @Test
    void endTimesIncludeTheWholeSelectedSecondButRespectExplicitMilliseconds() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        String end = "2098-07-01 23:59:59";
        String last = end + ".999";
        String next = "2098-07-02 00:00:00";
        jdbc.update("update sys_user set create_time = ?, update_time = ? where id = '2'", last, last);
        jdbc.update("update sys_user set create_time = ?, update_time = ? where id = ?", next, next, UserConstants.ADMIN_USER_ID);
        jdbc.update("update sys_role set create_time = ?, update_time = ? where id = '2'", last, last);
        jdbc.update("update sys_dept set create_time = ?, update_time = ? where id = '100'", last, last);
        jdbc.update("update sys_menu set create_time = ?, update_time = ? where id = '100'", last, last);

        var user = new SysUserQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(users.selectUserList(user)).extracting(SysUser::getId).containsExactly("2");
        assertThat(users.selectUserList(user, new Page<>(1, 10)).getTotal()).isOne();
        assertThat(users.selectUserList(user.setEndCreateTime(end + ".998"))).isEmpty();
        assertThat(users.selectUserList(user.setEndCreateTime(last).setEndUpdateTime(last))).hasSize(1);
        var role = new SysRoleQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(roles.selectRoleList(role, new Page<>(1, 10)).getTotal()).isOne();
        assertThat(roles.selectRoleList(role.setEndUpdateTime(end + ".998"))).isEmpty();
        var dept = new SysDeptQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(depts.selectDeptList(dept)).hasSize(1);
        assertThat(depts.selectDeptList(dept.setEndCreateTime(end + ".998"))).isEmpty();
        var menu = new SysMenuQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(menus.selectMenuList(menu, UserConstants.ADMIN_USER_ID)).hasSize(1);
        assertThat(menus.selectMenuList(menu.setEndUpdateTime(end + ".998"), UserConstants.ADMIN_USER_ID)).isEmpty();
    }

    @Test
    void dictionaryFiltersRespectSecondAndMillisecondBoundsForPagesAndExports() {
        String end = "2097-07-01 23:59:59";
        String last = end + ".999";
        String next = "2097-07-02 00:00:00";
        jdbc.update("update sys_dict_type set create_time = ?, update_time = ? where id = '1'", last, last);
        jdbc.update("update sys_dict_data set create_time = ?, update_time = ? where id = '1'", last, last);
        jdbc.update("update sys_dict_type set create_time = ?, update_time = ? where id = '2'", next, next);
        jdbc.update("update sys_dict_data set create_time = ?, update_time = ? where id = '2'", next, next);

        var type = new SysDictTypeQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        var data = new SysDictDataQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(dictTypes.selectDictTypeList(type, new Page<>(1, 10))).extracting(SysDictType::getId).containsExactly("1");
        assertThat(dictData.selectDictDataList(data, new Page<>(1, 10))).extracting(SysDictData::getId).containsExactly("1");
        assertThat(dictTypes.selectDictTypeList(type.setEndCreateTime(end + ".998"), null)).isEmpty();
        assertThat(dictData.selectDictDataList(data.setEndCreateTime(end + ".998"), null)).isEmpty();
        assertThat(dictTypes.selectDictTypeList(type.setEndCreateTime(last).setEndUpdateTime(end + ".998"), null)).isEmpty();
        assertThat(dictData.selectDictDataList(data.setEndCreateTime(last).setEndUpdateTime(end + ".998"), null)).isEmpty();
        assertThat(dictTypes.selectDictTypeList(type.setEndUpdateTime(last), null)).extracting(SysDictType::getId).containsExactly("1");
        assertThat(dictData.selectDictDataList(data.setEndUpdateTime(last), null)).extracting(SysDictData::getId).containsExactly("1");
    }

    @Test
    void invalidExcelLabelsOnlyRejectTheirOwnRows() throws IOException {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var output = new ByteArrayOutputStream();
        EasyExcel.write(output, SysUserImportPojo.class).sheet().doWrite(List.of(
                new SysUserImportPojo("100", "sheetSex", "错误性别", null, null, "填错", "正常"),
                new SysUserImportPojo("100", "sheetValid", "有效行", null, null, "男", "正常"),
                new SysUserImportPojo("100", "sheetStatus", "错误状态", null, null, "女", "填错")));
        var request = new SysUserImportDto(output.toByteArray(), false);
        assertThatThrownBy(() -> users.importData(request)).isInstanceOf(ServiceException.class)
                .hasMessageContainingAll("成功 1 条，失败 2 条", "sheetSex", "用户性别", "sheetStatus", "账号状态");
        assertThat(jdbc.queryForList("select user_name from sys_user where user_name in (?, ?, ?)",
                String.class, "sheetSex", "sheetStatus", "sheetValid")).containsExactly("sheetValid");
    }

    @Test
    void importingADeletedDepartmentRejectsOnlyTheAffectedAccount() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var dept = new SysDept().setDeptName("待移除的导入部门").setSysDeptId("100").setOrderNum(1)
                .setStatus(UserConstants.DEPT_NORMAL);
        depts.insertDept(dept);
        depts.deleteDeptById(dept.getId());
        var rows = List.of(new SysUserImportPojo(dept.getId(), "deadDept", "无效部门", null, null, "男", "正常"),
                new SysUserImportPojo("100", "liveDept", "有效部门", null, null, "女", "正常"));
        assertThatThrownBy(() -> users.importUser(rows, false)).isInstanceOf(ServiceException.class)
                .hasMessageContainingAll("成功 1 条，失败 1 条", "deadDept", "所属部门不存在");
        assertThat(users.selectUserByUserName("deadDept")).isNull();
        assertThat(users.selectUserByUserName("liveDept").getSysDeptId()).isEqualTo("100");
    }

    @Test
    void deletedOptionsCannotBeAssignedByStaleEditors(@Autowired ISysPostService posts) {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var role = new SysRole().setRoleName("待删除角色").setRoleKey("deleted_role_it").setRoleSort(1)
                .setMenuIds(new String[0]).setStatus(UserConstants.ROLE_NORMAL);
        roles.insertRole(role);
        var post = new SysPost().setPostName("待删除岗位").setPostCode("deleted_post_it").setPostSort(1)
                .setStatus(UserConstants.NORMAL);
        posts.insertPost(post);
        var user = new SysUser().setUserName("stale_assignment_it").setNickName("旧表单").setStatus(UserConstants.NORMAL);
        userMapper.insert(user);
        String[] chosen = {"2", role.getId()};
        roles.deleteRoleById(role.getId());
        posts.deletePostById(post.getId());
        assertThatThrownBy(() -> users.insertUserAuth(user.getId(), chosen, user.getVersion()))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThatThrownBy(() -> roles.insertAuthUsers(role.getId(), new String[]{user.getId()}))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        user.setPostIds(new String[]{post.getId()});
        assertThatThrownBy(() -> users.updateUser(user))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThat(userMapper.selectById(user.getId()).getVersion()).isZero();
        assertThat(userMapper.selectDetailRoles(user.getId())).isEmpty();
    }

    @Test
    void staleDepartmentTreesRejectRemovedParentsAndCycles() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var parent = new SysDept().setDeptName("上级回归").setSysDeptId("100").setOrderNum(1)
                .setStatus(UserConstants.DEPT_NORMAL);
        depts.insertDept(parent);
        var child = new SysDept().setDeptName("下级回归").setSysDeptId(parent.getId()).setOrderNum(1)
                .setStatus(UserConstants.DEPT_NORMAL);
        depts.insertDept(child);
        var row = depts.selectDeptById(parent.getId()).setSysDeptId(child.getId());
        assertThatThrownBy(() -> depts.updateDept(row)).isInstanceOf(ServiceException.class)
                .hasMessageContaining("下级部门");
        depts.deleteDeptById(child.getId());
        assertThatThrownBy(() -> depts.updateDept(row)).isInstanceOf(ServiceException.class)
                .hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThat(depts.selectDeptById(parent.getId()).getSysDeptId()).isEqualTo("100");
    }

    @Test
    void menuListAndDetailExposeTheSameAuditFieldsAndAllowClearingRemarks() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var menu = new SysMenu().setMenuName("菜单回归").setMenuType(UserConstants.TYPE_MENU)
                .setSysMenuId(UserConstants.MENU_ROOT_ID).setOrderNum(1);
        menu.setRemark("测试备注");
        assertThat(menuMapper.insertMenu(menu)).isOne();
        var detail = menuMapper.selectMenuById(menu.getId());
        assertThat(detail.getRemark()).isEqualTo(menu.getRemark());
        assertThat(detail.getCreateBy()).isNotBlank();
        assertThat(detail.getUpdateBy()).isEqualTo(detail.getCreateBy());
        var query = new SysMenuQueryPojo().setFilterMenuId(detail.getId());
        assertThat(menuMapper.selectMenuList(query)).singleElement().satisfies(item -> {
            assertThat(item.getRemark()).isEqualTo(detail.getRemark());
            assertThat(item.getUpdateTime()).isEqualTo(detail.getUpdateTime()).isNotNull();
        });
        detail.setRemark("");
        assertThat(menuMapper.updateMenu(detail)).isOne();
        assertThat(menuMapper.selectMenuById(menu.getId()).getRemark()).isEmpty();
    }

    @Test
    void renamingADictionaryTypePreservesLinksAndDeletedValuesCanBeReused() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var type = new SysDictType().setDictType("it_before").setDictName("回归字典").setStatus(UserConstants.DICT_NORMAL);
        assertThat(dictTypes.insert(type)).isOne();
        var item = new SysDictData().setSysDictTypeId(type.getId()).setDictLabel("回归值")
                .setDictValue("test").setStatus(UserConstants.DICT_NORMAL);
        assertThat(dictData.insert(item)).isOne();
        type.setDictType("it_after");
        assertThat(dictTypes.updateById(type)).isOne();
        var linked = dictData.selectDictDataById(item.getId());
        assertThat(linked.getDictType()).isEqualTo(type.getDictType());
        assertThat(linked.getSysDictTypeId()).isEqualTo(type.getId());
        assertThat(dictData.deleteDictDataByIds(List.of(linked), type.getUpdateBy())).isOne();
        assertThat(dictData.selectDictDataById(item.getId())).isNull();
        item.setId(null);
        assertThat(dictData.insert(item)).isOne();
        assertThat(item.getId()).isNotEqualTo(linked.getId());
    }

    @Test
    void sortingRejectsVersionsFromBeforeAnotherSave() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        String[] ids = {"100"};
        Integer[] deptVersions = {depts.selectDeptById(ids[0]).getVersion()};
        Integer[] menuVersions = {menus.selectMenuById(ids[0]).getVersion()};
        depts.updateDeptSort(ids, new String[]{"41"}, deptVersions);
        menus.updateMenuSort(ids, new String[]{"42"}, menuVersions);

        assertThatThrownBy(() -> depts.updateDeptSort(ids, new String[]{"43"}, deptVersions))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThatThrownBy(() -> menus.updateMenuSort(ids, new String[]{"44"}, menuVersions))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThat(depts.selectDeptById(ids[0]).getOrderNum()).isEqualTo(41);
        assertThat(menus.selectMenuById(ids[0]).getOrderNum()).isEqualTo(42);
    }

    @Test
    void aStaleUserEditOrAssignmentCannotRestoreRevokedRoles() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var row = new SysUser().setUserName("role_version_it").setNickName("授权回归").setStatus(UserConstants.NORMAL);
        assertThat(userMapper.insert(row)).isOne();
        String id = row.getId();
        String[] ids = {id};
        String[] roleIds = {"2"};
        users.insertUserAuth(id, roleIds, row.getVersion());
        var original = users.selectUserById(id);
        original.setRoleIds(roleIds);
        var options = users.roleOptions(id);
        assertThat(options.getUser().getVersion()).isEqualTo(original.getVersion()).isOne();

        assertThat(roles.deleteAuthUser(new SysUserRole().setSysUserId(id).setSysRoleId("2"))).isOne();
        assertThat(users.selectUserById(id).getVersion()).isEqualTo(2);
        assertThatThrownBy(() -> users.updateUser(original))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThatThrownBy(() -> users.insertUserAuth(id, roleIds, options.getUser().getVersion()))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThat(userMapper.selectDetailRoles(id)).isEmpty();

        assertThat(roles.insertAuthUsers("2", ids)).isPositive();
        assertThat(users.selectUserById(id).getVersion()).isEqualTo(3);
        assertThat(roles.deleteAuthUsers("2", ids)).isOne();
        assertThat(users.selectUserById(id).getVersion()).isEqualTo(4);
        assertThat(userMapper.selectDetailRoles(id)).isEmpty();
    }

    @Test
    void staleWriteIsRejectedAndSoftDeletedMembershipCanBeRestoredRepeatedly() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        var row = new SysUser().setUserName("engineering_it").setNickName("隔离回归").setStatus(UserConstants.NORMAL);
        assertThat(userMapper.insert(row)).isOne();
        var before = userMapper.selectById(row.getId());
        assertThat(before.getVersion()).isZero();
        assertThat(before.getCreateBy()).isNotBlank();
        var patch = new SysUser(row.getId()).setStatus(UserConstants.USER_DISABLE);
        patch.setVersion(before.getVersion());
        assertThat(userMapper.updateUserStatus(patch)).isOne();
        assertThat(userMapper.updateUserStatus(patch)).isZero();
        assertThat(userMapper.selectById(row.getId()).getVersion()).isOne();

        var member = new SysUserRole().setSysUserId(row.getId()).setSysRoleId("2");
        for (int i = 0; i < 2; i++) {
            assertThat(links.batchUserRole(List.of(member))).isPositive();
            assertThat(links.deleteUserRole(null)).isZero();
            assertThat(links.deleteUserRole(new String[0])).isZero();
            assertThat(links.deleteUserRoleInfos("2", new String[0])).isZero();
            assertThat(userMapper.selectDetailRoles(row.getId())).hasSize(1);
            assertThat(links.deleteUserRoleInfo(member)).isOne();
            assertThat(userMapper.selectDetailRoles(row.getId())).isEmpty();
        }
        assertThat(userMapper.deleteUserById(row.getId())).isOne();
        assertThat(userMapper.selectById(row.getId())).isNull();
        assertThat(jdbc.queryForObject("SELECT version FROM sys_user WHERE id = ? AND del_flag = ?",
                Integer.class, row.getId(), Constants.DELETED)).isEqualTo(2);
    }
}

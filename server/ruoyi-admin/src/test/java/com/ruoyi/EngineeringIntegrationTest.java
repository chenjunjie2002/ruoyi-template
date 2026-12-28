package com.ruoyi;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.dto.SysDictDataCreateDto;
import com.ruoyi.common.core.domain.dto.SysDictDataEditDto;
import com.ruoyi.common.core.domain.dto.SysPostCreateDto;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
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
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.DataScopeType;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.MenuCache;
import com.ruoyi.common.enums.MenuType;
import com.ruoyi.common.enums.UserStatus;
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
import jakarta.validation.Validator;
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

/** 对已完成工程改造的隔离库检查映射、权限及写入行为。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_ENGINEERING_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:(?!3306/)[0-9]+/.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class, properties = "xxl.job.enabled=false")
@Transactional
class EngineeringIntegrationTest {
    /** 查询隔离库表结构及校验写入结果的 JDBC 模板。 */
    @Autowired private JdbcTemplate jdbc;
    /** 用户导入、编辑和授权服务。 */
    @Autowired private ISysUserService users;
    /** 角色维护及授权服务。 */
    @Autowired private ISysRoleService roles;
    /** 部门树维护服务。 */
    @Autowired private ISysDeptService depts;
    /** 菜单维护和查询服务。 */
    @Autowired private ISysMenuService menus;
    /** 检查菜单持久化字段的映射器。 */
    @Autowired private SysMenuMapper menuMapper;
    /** 字典类型数据映射器。 */
    @Autowired private SysDictTypeMapper dictTypes;
    /** 字典条目数据映射器。 */
    @Autowired private SysDictDataMapper dictData;
    /** 校验用户实际入库值的数据映射器。 */
    @Autowired private SysUserMapper userMapper;
    /** 校验用户角色关联的数据映射器。 */
    @Autowired private SysUserRoleMapper links;

    /** 清空用例绑定的认证上下文。 */
    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    /**
     * 将指定用户以全权限登录主体绑定到测试线程。
     *
     * @param user 模拟登录的用户
     */
    private void login(SysUser user) {
        LoginUser viewer = new LoginUser(user.getId(), user.getSysDeptId(), user, Set.of(Constants.ALL_PERMISSION));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(viewer, null, List.of()));
    }

    /** 核对实体与实际表结构并验证审计字段由公共基类提供。 */
    @Test
    void allManagedTablesMatchTheDatabaseAndUseTheInheritedAuditFields() {
        HashSet<String> tables = new HashSet<String>(jdbc.queryForList("""
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name NOT IN
                    ('gen_table', 'gen_table_column', 'sys_job', 'sys_job_log')
                """, String.class));
        assertThat(tables).hasSize(23);
        for (TableInfo info : TableInfoHelper.getTableInfos()) {
            String table = info.getTableName().replace("`", "");
            if (!table.startsWith("sys_")) {
                continue;
            }
            assertThat(tables.remove(table)).as(table).isTrue();
            assertThat(BaseEntity.class.isAssignableFrom(info.getEntityType())).as(table).isTrue();
            assertThat(info.isWithVersion()).as(table).isTrue();
            assertThat(info.isWithLogicDelete()).as(table)
                    .isEqualTo(!Set.of("sys_oper_log", "sys_logininfor").contains(table));
            HashSet<String> columns = new HashSet<String>();
            info.getFieldList().forEach((TableFieldInfo field) -> columns.add(field.getColumn().replace("`", "")));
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

    /** 验证列表与导出使用相同筛选条件和服务端权限范围。 */
    @Test
    void pageAndExportUseTheSameFiltersAndServerSidePermissions() {
        SysUser admin = users.selectUserById(UserConstants.ADMIN_USER_ID);
        login(admin);
        SysUserQueryPojo filter = new SysUserQueryPojo();
        List<SysUser> all = users.selectUserList(filter);
        PageRes<String> result = PageRes.from(users.selectUserList(filter, new Page<SysUser>(2, 1)), SysUser::getId);
        assertThat(result.getTotal()).isEqualTo(all.size());
        assertThat(result.getPages()).isEqualTo(all.size());
        assertThat(result.getData()).containsExactly(all.get(1).getId());
        assertThat(roles.selectRoleList(new SysRoleQueryPojo(), new Page<SysRole>(1, 1)).getTotal()).isPositive();
        assertThat(depts.selectDeptList(new SysDeptQueryPojo())).isNotEmpty();
        assertThat(menus.selectMenuList(new SysMenuQueryPojo(), admin.getId())).isNotEmpty();
        SysUser viewer = users.selectUserById("2");
        SysRole role = new SysRole("2").setStatus(EnableStatus.NORMAL.getValue());
        viewer.setRoles(List.of(role));
        login(viewer);
        filter.setScope(new DataScopePojo().setUnrestricted(true));
        assertThat(users.selectUserList(filter)).isEmpty();
        role.setDataScope(DataScopeType.SELF.getValue());
        assertThat(users.selectUserList(filter, new Page<SysUser>(1, 10)).getRecords())
                .extracting(SysUser::getId).containsExactly(viewer.getId());
        assertThat(users.selectUserList(filter.setFilterUserId(admin.getId()))).isEmpty();
        assertThat(depts.selectDeptList(new SysDeptQueryPojo())).isEmpty();
        role.setDataScope(DataScopeType.DEPT.getValue());
        assertThat(depts.selectDeptList(new SysDeptQueryPojo())).hasSize(1);
        role.setDataScope(DataScopeType.DEPT_AND_CHILD.getValue());
        viewer.setSysDeptId("100");
        assertThat(users.selectUserList(new SysUserQueryPojo())).hasSize(all.size());
        role.setDataScope(DataScopeType.CUSTOM.getValue());
        assertThat(users.selectUserList(new SysUserQueryPojo())).isNotEmpty();
        assertThat(roles.selectRoleList(new SysRoleQueryPojo(), new Page<SysRole>(1, 10)).getTotal()).isPositive();
    }

    /** 验证秒级结束时间包含整秒，显式毫秒精度保持不变。 */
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

        SysUserQueryPojo user = new SysUserQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(users.selectUserList(user)).extracting(SysUser::getId).containsExactly("2");
        assertThat(users.selectUserList(user, new Page<SysUser>(1, 10)).getTotal()).isOne();
        assertThat(users.selectUserList(user.setEndCreateTime(end + ".998"))).isEmpty();
        assertThat(users.selectUserList(user.setEndCreateTime(last).setEndUpdateTime(last))).hasSize(1);
        SysRoleQueryPojo role = new SysRoleQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(roles.selectRoleList(role, new Page<SysRole>(1, 10)).getTotal()).isOne();
        assertThat(roles.selectRoleList(role.setEndUpdateTime(end + ".998"))).isEmpty();
        SysDeptQueryPojo dept = new SysDeptQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(depts.selectDeptList(dept)).hasSize(1);
        assertThat(depts.selectDeptList(dept.setEndCreateTime(end + ".998"))).isEmpty();
        SysMenuQueryPojo menu = new SysMenuQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(menus.selectMenuList(menu, UserConstants.ADMIN_USER_ID)).hasSize(1);
        assertThat(menus.selectMenuList(menu.setEndUpdateTime(end + ".998"), UserConstants.ADMIN_USER_ID)).isEmpty();
    }

    /** 核对字典分页与导出查询在秒和毫秒边界上的筛选结果。 */
    @Test
    void dictionaryFiltersRespectSecondAndMillisecondBoundsForPagesAndExports() {
        String end = "2097-07-01 23:59:59";
        String last = end + ".999";
        String next = "2097-07-02 00:00:00";
        jdbc.update("update sys_dict_type set create_time = ?, update_time = ? where id = '1'", last, last);
        jdbc.update("update sys_dict_data set create_time = ?, update_time = ? where id = '1'", last, last);
        jdbc.update("update sys_dict_type set create_time = ?, update_time = ? where id = '2'", next, next);
        jdbc.update("update sys_dict_data set create_time = ?, update_time = ? where id = '2'", next, next);

        SysDictTypeQueryPojo type = new SysDictTypeQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        SysDictDataQueryPojo data = new SysDictDataQueryPojo().setBeginCreateTime(end).setEndCreateTime(end).setEndUpdateTime(end);
        assertThat(dictTypes.selectDictTypeList(type, new Page<SysDictType>(1, 10))).extracting(SysDictType::getId).containsExactly("1");
        assertThat(dictData.selectDictDataList(data, new Page<SysDictData>(1, 10))).extracting(SysDictData::getId).containsExactly("1");
        assertThat(dictTypes.selectDictTypeList(type.setEndCreateTime(end + ".998"), null)).isEmpty();
        assertThat(dictData.selectDictDataList(data.setEndCreateTime(end + ".998"), null)).isEmpty();
        assertThat(dictTypes.selectDictTypeList(type.setEndCreateTime(last).setEndUpdateTime(end + ".998"), null)).isEmpty();
        assertThat(dictData.selectDictDataList(data.setEndCreateTime(last).setEndUpdateTime(end + ".998"), null)).isEmpty();
        assertThat(dictTypes.selectDictTypeList(type.setEndUpdateTime(last), null)).extracting(SysDictType::getId).containsExactly("1");
        assertThat(dictData.selectDictDataList(data.setEndUpdateTime(last), null)).extracting(SysDictData::getId).containsExactly("1");
    }

    /**
     * 验证导入表中的无效字典标签只导致所在行失败。
     *
     * @throws IOException 构造或读取导入工作簿失败时
     */
    @Test
    void invalidExcelLabelsOnlyRejectTheirOwnRows() throws IOException {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        EasyExcel.write(output, SysUserImportPojo.class).sheet().doWrite(List.of(
                new SysUserImportPojo("100", "sheetSex", "错误性别", null, null, "填错", "正常"),
                new SysUserImportPojo("100", "sheetValid", "有效行", null, null, "男", "正常"),
                new SysUserImportPojo("100", "sheetStatus", "错误状态", null, null, "女", "填错")));
        SysUserImportDto request = new SysUserImportDto(output.toByteArray(), false);
        assertThatThrownBy(() -> users.importData(request)).isInstanceOf(ServiceException.class)
                .hasMessageContainingAll("成功 1 条，失败 2 条", "sheetSex", "用户性别", "sheetStatus", "账号状态");
        assertThat(jdbc.queryForList("select user_name from sys_user where user_name in (?, ?, ?)",
                String.class, "sheetSex", "sheetStatus", "sheetValid")).containsExactly("sheetValid");
    }

    /** 验证引用已删除部门的账号导入失败且不影响其他行。 */
    @Test
    void importingADeletedDepartmentRejectsOnlyTheAffectedAccount() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysDept dept = new SysDept().setDeptName("待移除的导入部门").setSysDeptId("100").setOrderNum(1)
                .setStatus(EnableStatus.NORMAL.getValue());
        depts.insertDept(dept);
        depts.deleteDeptById(dept.getId());
        List<SysUserImportPojo> rows = List.of(new SysUserImportPojo(dept.getId(), "deadDept", "无效部门", null, null, "男", "正常"),
                new SysUserImportPojo("100", "liveDept", "有效部门", null, null, "女", "正常"));
        assertThatThrownBy(() -> users.importUser(rows, false)).isInstanceOf(ServiceException.class)
                .hasMessageContainingAll("成功 1 条，失败 1 条", "deadDept", "所属部门不存在");
        assertThat(users.selectUserByUserName("deadDept")).isNull();
        assertThat(users.selectUserByUserName("liveDept").getSysDeptId()).isEqualTo("100");
    }

    /**
     * 验证未刷新的编辑表单无法分配已删除的角色和岗位。
     *
     * @param posts 用于建立并删除测试岗位的服务
     */
    @Test
    void deletedOptionsCannotBeAssignedByStaleEditors(@Autowired ISysPostService posts) {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysRole role = new SysRole().setRoleName("待删除角色").setRoleKey("deleted_role_it").setRoleSort(1)
                .setMenuIds(new String[0]).setStatus(EnableStatus.NORMAL.getValue());
        roles.insertRole(role);
        SysPost post = new SysPost().setPostName("待删除岗位").setPostCode("deleted_post_it").setPostSort(1)
                .setStatus(EnableStatus.NORMAL.getValue());
        posts.insertPost(post);
        SysUser user = new SysUser().setUserName("stale_assignment_it").setNickName("旧表单").setStatus(UserStatus.OK.getValue());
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

    /** 验证旧部门树不能引用已删除的上级或形成循环关系。 */
    @Test
    void staleDepartmentTreesRejectRemovedParentsAndCycles() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysDept parent = new SysDept().setDeptName("上级回归").setSysDeptId("100").setOrderNum(1)
                .setStatus(EnableStatus.NORMAL.getValue());
        depts.insertDept(parent);
        SysDept child = new SysDept().setDeptName("下级回归").setSysDeptId(parent.getId()).setOrderNum(1)
                .setStatus(EnableStatus.NORMAL.getValue());
        depts.insertDept(child);
        SysDept row = depts.selectDeptById(parent.getId()).setSysDeptId(child.getId());
        assertThatThrownBy(() -> depts.updateDept(row)).isInstanceOf(ServiceException.class)
                .hasMessageContaining("下级部门");
        depts.deleteDeptById(child.getId());
        assertThatThrownBy(() -> depts.updateDept(row)).isInstanceOf(ServiceException.class)
                .hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThat(depts.selectDeptById(parent.getId()).getSysDeptId()).isEqualTo("100");
    }

    /** 验证跨会话修改个人资料时使用读取版本防止覆盖。 */
    @Test
    void profileEditsUseTheReadVersionAcrossSessions() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysUser account = new SysUser().setUserName("profile_it").setNickName("原资料")
                .setSysDeptId("105").setStatus(UserStatus.OK.getValue());
        userMapper.insert(account);
        LoginUser desktop = new LoginUser(account.getId(), account.getSysDeptId(), users.selectUserById(account.getId()), Set.of());
        LoginUser mobile = new LoginUser(account.getId(), account.getSysDeptId(), users.selectUserById(account.getId()), Set.of());
        int original = users.currentProfile(desktop).getUser().getVersion();
        UpdateUserProfileDto edit = new UpdateUserProfileDto().setVersion(original).setNickName("手机保存")
                .setEmail("profile-it@example.invalid").setPhonenumber("13900567157").setSex("1");
        users.updateCurrentProfile(mobile, edit);
        assertThat(users.currentProfile(desktop).getUser().getNickName()).isEqualTo("手机保存");
        assertThatThrownBy(() -> users.updateCurrentProfile(desktop, edit.setNickName("旧草稿")))
                .isInstanceOf(ServiceException.class).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        SysProfileVo.UserVo current = users.currentProfile(desktop).getUser();
        assertThat(current.getNickName()).isEqualTo("手机保存");
        assertThat(current.getVersion()).isEqualTo(original + 1);
        assertThat(current.getDeptId()).isEqualTo(account.getSysDeptId());
        users.updateCurrentProfile(desktop, edit.setVersion(current.getVersion()).setNickName("重新加载后保存"));
        assertThat(users.currentProfile(mobile).getUser().getNickName()).isEqualTo("重新加载后保存");
    }

    /** 验证切换菜单类型会清理隐藏字段并保持树结构有效。 */
    @Test
    void changingMenuTypesClearsHiddenValuesAndProtectsTheTree() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysMenu page = new SysMenu().setMenuName("路由类型回归").setMenuType(MenuType.MENU.getValue())
                .setSysMenuId(UserConstants.MENU_ROOT_ID).setOrderNum(Integer.MAX_VALUE).setPath("it-page")
                .setRouteName("ItPage").setComponent("system/post/index").setQuery("{}")
                .setPerms("test:menu:list").setIsCache(MenuCache.NO_CACHE.getValue()).setIcon("tree");
        menus.insertMenu(page);
        // 提交使用独立对象，不让测试赋值改掉 MyBatis 当前事务缓存的查询结果。
        SysMenu invalid = new SysMenu().setId(page.getId()).setSysMenuId(page.getSysMenuId())
                .setMenuType(MenuType.MENU.getValue()).setMenuName(page.getMenuName()).setPath(page.getPath());
        invalid.setVersion(menus.selectMenuById(page.getId()).getVersion());
        for (String query : List.of("tab=1", "[]", "null", "{} {}", "true")) {
            assertThatThrownBy(() -> menus.updateMenu(invalid.setQuery(query)))
                    .isInstanceOf(ServiceException.class).hasMessageContaining("JSON 对象");
        }
        SysMenu subRoute = new SysMenu().setMenuName("菜单下的目录").setMenuType(MenuType.DIRECTORY.getValue())
                .setSysMenuId(page.getId()).setOrderNum(0).setPath("it-sub");
        assertThatThrownBy(() -> menus.insertMenu(subRoute)).isInstanceOf(ServiceException.class)
                .hasMessageContaining("菜单下只能添加按钮");
        SysMenu directory = menus.selectMenuById(page.getId()).setMenuType(MenuType.DIRECTORY.getValue());
        assertThat(directory.getQuery()).isEqualTo("{}");
        menus.updateMenu(directory);
        SysMenu saved = menus.selectMenuById(page.getId());
        assertThat(saved.getComponent()).isEmpty();
        assertThat(saved.getRouteName()).isEmpty();
        assertThat(saved.getQuery()).isEmpty();
        assertThat(saved.getPerms()).isEmpty();
        assertThat(saved.getIsCache()).isEqualTo(MenuCache.CACHE.getValue());
        SysMenu child = new SysMenu().setMenuName("子节点").setMenuType(MenuType.DIRECTORY.getValue())
                .setSysMenuId(page.getId()).setOrderNum(0).setPath("it-child");
        menus.insertMenu(child);
        assertThatThrownBy(() -> menus.updateMenu(saved.setMenuType(MenuType.MENU.getValue())))
                .isInstanceOf(ServiceException.class).hasMessageContaining("下级目录和菜单");
        saved.setMenuType(MenuType.BUTTON.getValue()).setPerms("test:menu:read");
        assertThatThrownBy(() -> menus.updateMenu(saved)).isInstanceOf(ServiceException.class).hasMessageContaining("存在子菜单");
        assertThat(menus.selectMenuById(page.getId()).getMenuType()).isEqualTo(MenuType.DIRECTORY.getValue());
        menus.deleteMenuById(child.getId());
        menus.updateMenu(saved);
        SysMenu button = menus.selectMenuById(page.getId());
        assertThat(button.getPerms()).isEqualTo("test:menu:read");
        assertThat(button.getPath()).isEmpty();
        assertThat(button.getIcon()).isEqualTo(UserConstants.MENU_DEFAULT_ICON);
        assertThatThrownBy(() -> menus.insertMenu(child)).isInstanceOf(ServiceException.class)
                .hasMessageContaining("按钮不能作为上级菜单");
    }

    /**
     * 验证排序值不会被小数截断，批量排序会拒绝非法条目。
     *
     * @param mapper 反序列化请求的 JSON 映射器
     * @param validator 校验单条和批量请求的验证器
     */
    @Test
    void sortOrderRejectsTruncationAndInvalidBatchEntries(@Autowired ObjectMapper mapper, @Autowired Validator validator) {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        assertThatThrownBy(() -> mapper.readValue("{\"postSort\":1.7}", SysPostCreateDto.class))
                .isInstanceOf(MismatchedInputException.class);
        for (long order : new long[]{-1, 0, Integer.MAX_VALUE, (long) Integer.MAX_VALUE + 1}) {
            boolean valid = order >= 0 && order <= Integer.MAX_VALUE;
            assertThat(validator.validateProperty(new SysDictDataCreateDto().setDictSort(order), "dictSort").isEmpty())
                    .isEqualTo(valid);
            assertThat(validator.validateProperty(new SysDictDataEditDto().setDictSort(order), "dictSort").isEmpty())
                    .isEqualTo(valid);
        }
        String[] ids = {"100", "101"};
        SysMenu first = menus.selectMenuById(ids[0]);
        SysDept dept = depts.selectDeptById(ids[0]);
        for (String bad : List.of("-1", "1.7", "2147483648", "")) {
            String[] orders = {"4", bad};
            assertThatThrownBy(() -> menus.updateMenuSort(ids, orders, new Integer[]{first.getVersion(), 0}))
                    .isInstanceOf(ServiceException.class).hasMessageContaining("顺序");
            assertThatThrownBy(() -> depts.updateDeptSort(ids, orders, new Integer[]{dept.getVersion(), 0}))
                    .isInstanceOf(ServiceException.class).hasMessageContaining("顺序");
        }
        assertThat(menus.selectMenuById(first.getId()).getVersion()).isEqualTo(first.getVersion());
        assertThat(depts.selectDeptById(dept.getId()).getVersion()).isEqualTo(dept.getVersion());
    }

    /** 核对菜单列表与详情的审计字段并验证备注可清空。 */
    @Test
    void menuListAndDetailExposeTheSameAuditFieldsAndAllowClearingRemarks() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysMenu menu = new SysMenu().setMenuName("菜单回归").setMenuType(MenuType.MENU.getValue())
                .setSysMenuId(UserConstants.MENU_ROOT_ID).setOrderNum(1);
        menu.setRemark("测试备注");
        assertThat(menuMapper.insertMenu(menu)).isOne();
        SysMenu detail = menuMapper.selectMenuById(menu.getId());
        assertThat(detail.getRemark()).isEqualTo(menu.getRemark());
        assertThat(detail.getCreateBy()).isNotBlank();
        assertThat(detail.getUpdateBy()).isEqualTo(detail.getCreateBy());
        SysMenuQueryPojo query = new SysMenuQueryPojo().setFilterMenuId(detail.getId());
        assertThat(menuMapper.selectMenuList(query)).singleElement().satisfies((SysMenu item) -> {
            assertThat(item.getRemark()).isEqualTo(detail.getRemark());
            assertThat(item.getUpdateTime()).isEqualTo(detail.getUpdateTime()).isNotNull();
        });
        detail.setRemark("");
        assertThat(menuMapper.updateMenu(detail)).isOne();
        assertThat(menuMapper.selectMenuById(menu.getId()).getRemark()).isEmpty();
    }

    /** 验证字典类型改名后关联仍有效，已删除值可再次使用。 */
    @Test
    void renamingADictionaryTypePreservesLinksAndDeletedValuesCanBeReused() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysDictType type = new SysDictType().setDictType("it_before").setDictName("回归字典").setStatus(EnableStatus.NORMAL.getValue());
        assertThat(dictTypes.insert(type)).isOne();
        SysDictData item = new SysDictData().setSysDictTypeId(type.getId()).setDictLabel("回归值")
                .setDictValue("test").setStatus(EnableStatus.NORMAL.getValue());
        assertThat(dictData.insert(item)).isOne();
        type.setDictType("it_after");
        assertThat(dictTypes.updateById(type)).isOne();
        SysDictData linked = dictData.selectDictDataById(item.getId());
        assertThat(linked.getDictType()).isEqualTo(type.getDictType());
        assertThat(linked.getSysDictTypeId()).isEqualTo(type.getId());
        assertThat(dictData.deleteDictDataByIds(List.of(linked), type.getUpdateBy())).isOne();
        assertThat(dictData.selectDictDataById(item.getId())).isNull();
        item.setId(null);
        assertThat(dictData.insert(item)).isOne();
        assertThat(item.getId()).isNotEqualTo(linked.getId());
    }

    /** 验证其他保存操作会使原有排序版本失效。 */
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

    /** 验证使用过期版本编辑用户或分配角色不会恢复已撤销的权限。 */
    @Test
    void aStaleUserEditOrAssignmentCannotRestoreRevokedRoles() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysUser row = new SysUser().setUserName("role_version_it").setNickName("授权回归").setStatus(UserStatus.OK.getValue());
        assertThat(userMapper.insert(row)).isOne();
        String id = row.getId();
        String[] ids = {id};
        String[] roleIds = {"2"};
        users.insertUserAuth(id, roleIds, row.getVersion());
        SysUser original = users.selectUserById(id);
        original.setRoleIds(roleIds);
        SysUserAuthRoleVo options = users.roleOptions(id);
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

    /** 验证旧版本写入被拒绝，逻辑删除的关联可多次恢复。 */
    @Test
    void staleWriteIsRejectedAndSoftDeletedMembershipCanBeRestoredRepeatedly() {
        login(users.selectUserById(UserConstants.ADMIN_USER_ID));
        SysUser row = new SysUser().setUserName("engineering_it").setNickName("隔离回归").setStatus(UserStatus.OK.getValue());
        assertThat(userMapper.insert(row)).isOne();
        SysUser before = userMapper.selectById(row.getId());
        assertThat(before.getVersion()).isZero();
        assertThat(before.getCreateBy()).isNotBlank();
        SysUser patch = new SysUser(row.getId()).setStatus(UserStatus.DISABLE.getValue());
        patch.setVersion(before.getVersion());
        assertThat(userMapper.updateUserStatus(patch)).isOne();
        assertThat(userMapper.updateUserStatus(patch)).isZero();
        assertThat(userMapper.selectById(row.getId()).getVersion()).isOne();

        SysUserRole member = new SysUserRole().setSysUserId(row.getId()).setSysRoleId("2");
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
                Integer.class, row.getId(), DeleteFlag.DELETED.getValue())).isEqualTo(2);
    }
}

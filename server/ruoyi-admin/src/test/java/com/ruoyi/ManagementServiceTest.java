package com.ruoyi;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.*;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.FileBusinessType;
import com.ruoyi.common.enums.MenuType;
import com.ruoyi.common.enums.NoticeStatus;
import com.ruoyi.common.enums.YesNo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.*;
import com.ruoyi.system.service.ISysFileReferenceService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.*;
import com.ruoyi.system.service.impl.facility.*;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 用内存对象和模拟 Mapper 校验系统管理表单、授权及写入冲突。 */
class ManagementServiceTest {
    /** 用户和角色两侧均不能修改内置管理员的授权关系。 */
    @Test
    void protectsBuiltInGrantsOnBothScreens() {
        SysRoleServiceImpl roles = new SysRoleServiceImpl();
        SysUserServiceImpl users = new SysUserServiceImpl();
        assertThatThrownBy(() -> users.insertUserAuth(UserConstants.ADMIN_USER_ID, new String[0], 0))
                .isInstanceOf(ServiceException.class).hasMessageContaining("超级管理员用户");
        assertThatThrownBy(() -> roles.checkRoleAssignment(UserConstants.ADMIN_ROLE_ID))
                .isInstanceOf(ServiceException.class).hasMessageContaining("超级管理员角色");
        assertThatThrownBy(() -> roles.deleteAuthUsers(UserConstants.ADMIN_ROLE_ID, new String[]{"2"}))
                .isInstanceOf(ServiceException.class).hasMessageContaining("超级管理员角色");
        assertThatThrownBy(() -> SysUserServiceImplFacility.checkRemovable("2", "2"))
                .isInstanceOf(ServiceException.class).hasMessageContaining("当前用户");
    }

    /** 授权、单条取消及批量取消均须在修改版本之前核准整批用户。 */
    @Test
    void requiresUserScopeBeforeUpdatingVersions() {
        SysRoleServiceImpl service = spy(new SysRoleServiceImpl());
        doNothing().when(service).checkRoleDataScope("2");
        ISysUserService users = mock(ISysUserService.class);
        SysRoleMapper roles = mock(SysRoleMapper.class);
        SysUserMapper records = mock(SysUserMapper.class);
        SysUserRoleMapper links = mock(SysUserRoleMapper.class);
        ReflectionTestUtils.setField(service, "roleMapper", roles);
        ReflectionTestUtils.setField(service, "userService", users);
        ReflectionTestUtils.setField(service, "userMapper", records);
        ReflectionTestUtils.setField(service, "userRoleMapper", links);
        when(roles.lockReferences(List.of("2"))).thenReturn(List.of("2"));
        doThrow(new ServiceException("不可见")).when(users).checkUserDataScope("3", "4");
        doThrow(new ServiceException("不可见")).when(users).checkUserDataScope("4");
        String[] ids = {"3", "4"};
        assertThatThrownBy(() -> service.insertAuthUsers("2", ids)).hasMessage("不可见");
        assertThatThrownBy(() -> service.deleteAuthUsers("2", ids)).hasMessage("不可见");
        assertThatThrownBy(() -> service.deleteAuthUser(new SysUserRole("4", "2"))).hasMessage("不可见");
        assertThatThrownBy(() -> service.insertAuthUsers("2", new String[]{UserConstants.ADMIN_USER_ID}))
                .hasMessageContaining("超级管理员用户");
        verify(roles, times(4)).lockReferences(List.of("2"));
        verifyNoInteractions(records, links);
    }

    /** 角色消失时菜单、部门授权树返回版本冲突，正常角色遵守各自的勾选设置。 */
    @Test
    void validatesRoleBeforeLoadingEitherTree() {
        ISysRoleService roles = mock(ISysRoleService.class);
        SysMenuServiceImpl menus = new SysMenuServiceImpl();
        SysDeptServiceImpl departments = new SysDeptServiceImpl();
        SysMenuMapper menu = mock(SysMenuMapper.class);
        SysDeptMapper dept = mock(SysDeptMapper.class);
        ReflectionTestUtils.setField(menus, "roleService", roles);
        ReflectionTestUtils.setField(departments, "roleService", roles);
        ReflectionTestUtils.setField(menus, "menuMapper", menu);
        ReflectionTestUtils.setField(departments, "deptMapper", dept);
        assertThatThrownBy(() -> menus.selectMenuListByRoleId("2")).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        assertThatThrownBy(() -> departments.selectDeptListByRoleId("2")).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        verifyNoInteractions(menu, dept);
        when(roles.selectRoleById("2")).thenReturn(new SysRole("2").setMenuCheckStrictly(true).setDeptCheckStrictly(false));
        when(menu.selectMenuListByRoleId("2", true)).thenReturn(List.of("3"));
        when(dept.selectDeptListByRoleId("2", false)).thenReturn(List.of("4"));
        assertThat(menus.selectMenuListByRoleId("2")).containsExactly("3");
        assertThat(departments.selectDeptListByRoleId("2")).containsExactly("4");
        verify(roles, times(4)).checkRoleDataScope("2");
    }

    /** 角色、部门和用户均不允许用部分可见的结果批准整批请求。 */
    @Test
    void scopeChecksAllRequestedIds() {
        List<String> ids = List.of("2", "3");
        assertThatThrownBy(() -> SysRoleServiceImplFacility.checkDataScope(ids, List.of(new SysRole("2"))))
                .isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> SysDeptServiceImplFacility.checkDataScope(ids, List.of(new SysDept().setId("3"))))
                .isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> SysUserServiceImplFacility.checkDataScope(ids, List.of(new SysUser("2"))))
                .isInstanceOf(ServiceException.class);
        SysUserServiceImplFacility.checkDataScope(ids, List.of(new SysUser("3"), new SysUser("2")));
    }

    /** 节点不得挂入自己的子树，筛选后缺失的父节点不影响树形展示。 */
    @Test
    void rejectsHierarchyCyclesAndRebuildsFilteredTree() {
        SysMenu root = new SysMenu().setId("10").setSysMenuId("9").setMenuType(MenuType.DIRECTORY.getValue());
        SysMenu page = new SysMenu().setId("11").setSysMenuId("10").setMenuType(MenuType.MENU.getValue());
        List<SysMenu> rows = List.of(page, root);
        assertThat(new SysMenuServiceImpl().buildMenuTree(rows)).containsExactly(root);
        assertThat(root.getChildren()).containsExactly(page);
        root.setSysMenuId("11");
        assertThatThrownBy(() -> SysMenuServiceImplFacility.checkHierarchy(root, rows)).isInstanceOf(ServiceException.class);
        SysDept branch = new SysDept().setId("20").setSysDeptId("21");
        SysDept child = new SysDept().setId("21").setAncestors("0,20");
        assertThatThrownBy(() -> SysDeptServiceImplFacility.checkParent(branch, child)).isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> SysDeptServiceImplFacility.checkNoRole(1)).isInstanceOf(ServiceException.class);
    }

    /** 目录与菜单须拒绝无效路由参数和缺失版本的排序提交。 */
    @Test
    void validatesRoutesAndVersionedSorts() {
        SysMenu menu = new SysMenu().setPath("example").setMenuType(MenuType.MENU.getValue()).setQuery("[]");
        assertThatThrownBy(() -> SysMenuServiceImplFacility.prepareMenu(menu, null)).hasMessageContaining("JSON");
        SysMenuServiceImplFacility.prepareMenu(menu.setQuery("{}"), null);
        String[] ids = {"9007199254740999"};
        assertThat(SysMenuServiceImplFacility.sortChanges(ids, new String[]{"0"}, new Integer[]{0}).getFirst().getId())
                .isEqualTo(ids[0]);
        assertThatThrownBy(() -> SysDeptServiceImplFacility.sortChanges(ids, new String[]{"0"}, new Integer[0]))
                .isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> SysMenuServiceImplFacility.sortChanges(ids, new String[]{"-1"}, new Integer[]{0}))
                .isInstanceOf(ServiceException.class);
    }

    /** 岗位编码不允许重复，已分配的岗位不能移除。 */
    @Test
    void validatesPostAssignmentAndUniqueCode() {
        SysPost post = new SysPost().setId("9").setPostName("采购").setPostCode("BUY");
        SysPostServiceImplFacility.checkCodeUnique(post, post, false);
        assertThatThrownBy(() -> SysPostServiceImplFacility.checkCodeUnique(post, post, true)).hasMessageContaining("编码");
        assertThatThrownBy(() -> SysPostServiceImplFacility.checkRemovable(List.of(post),
                List.of(new SysUserPost().setSysPostId("9")))).hasMessageContaining("采购");
        assertThatThrownBy(() -> new SysPostServiceImpl().deletePostByIds(new String[0])).isInstanceOf(ServiceException.class);
    }

    /** 字典数据绑定真实类型编号，重复值、跨类型引用及删除非空类型均须拒绝。 */
    @Test
    void bindsDictionaryAndProtectsUsedTypes() {
        SysDictType type = new SysDictType().setId("19").setDictName("颜色").setDictType("color");
        SysDictData item = new SysDictData().setId("23").setDictType("color").setDictValue("0");
        SysDictDataServiceImplFacility.bindType(item, type);
        assertThat(item.getSysDictTypeId()).isEqualTo("19");
        SysDictDataServiceImplFacility.checkUnique(item, item, false);
        assertThatThrownBy(() -> SysDictDataServiceImplFacility.checkUnique(item, item, true)).hasMessageContaining("已存在");
        assertThatThrownBy(() -> SysDictTypeServiceImplFacility.checkRemovable(List.of(type), List.of(item)))
                .hasMessageContaining("颜色");
        assertThatThrownBy(() -> SysDictDataServiceImplFacility.bindType(item.setDictType("other"), type))
                .hasMessageContaining("有效的字典类型");
    }

    /** 参数键重复或包含内置参数时拒绝提交。 */
    @Test
    void protectsBuiltInParameters() {
        SysConfig config = new SysConfig().setId("15").setConfigKey(UserConstants.INIT_PASSWORD).setConfigType(YesNo.YES.getValue());
        SysConfigServiceImplFacility.checkUnique(config, config, false);
        assertThatThrownBy(() -> SysConfigServiceImplFacility.checkUnique(config, config, true)).hasMessageContaining("键名");
        assertThatThrownBy(() -> SysConfigServiceImplFacility.checkRemovable(List.of(config))).hasMessageContaining("内置参数");
    }

    /** 普通读者只可读取生效的公告，管理者可回显关闭的记录。 */
    @Test
    void limitsClosedNoticesToEditorsAndReviewers() {
        SysNoticeServiceImpl service = new SysNoticeServiceImpl();
        SysNoticeMapper mapper = mock(SysNoticeMapper.class);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        SysNotice notice = new SysNotice().setId("8").setStatus(NoticeStatus.NORMAL.getValue());
        when(mapper.selectNoticeById("8")).thenReturn(notice);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            assertThat(service.selectNoticeById("8")).isSameAs(notice);
            notice.setStatus(NoticeStatus.CLOSED.getValue());
            assertThat(service.selectNoticeById("8")).isNull();
            security.when(() -> SecurityUtils.hasPermi(FileConstants.NOTICE_EDIT)).thenReturn(true);
            assertThat(service.selectNoticeById("8")).isSameAs(notice);
            assertThat(service.selectNoticeById("absent")).isNull();
        }
    }

    /** 写入冲突不替换图片引用，关闭或已删除的公告不产生已读记录。 */
    @Test
    void protectsNoticeFilesAndReadState() {
        SysNoticeServiceImpl notices = new SysNoticeServiceImpl();
        ISysFileReferenceService files = mock(ISysFileReferenceService.class);
        SysNoticeMapper mapper = mock(SysNoticeMapper.class);
        ReflectionTestUtils.setField(notices, "baseMapper", mapper);
        ReflectionTestUtils.setField(notices, "fileReferences", files);
        SysNotice row = new SysNotice().setId("8").setNoticeContent("正文");
        row.setVersion(3);
        when(mapper.updateById(row)).thenReturn(0, 1);
        assertThatThrownBy(() -> notices.updateNotice(row)).hasMessage(ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        verifyNoInteractions(files);
        assertThat(notices.updateNotice(row)).isOne();
        verify(files).replace(FileBusinessType.NOTICE.getValue(), "8", "正文");
        SysNoticeReadServiceImpl reads = new SysNoticeReadServiceImpl();
        SysNoticeReadMapper readMapper = mock(SysNoticeReadMapper.class);
        ReflectionTestUtils.setField(reads, "baseMapper", readMapper);
        when(readMapper.lockPublishedNotices(List.of("7", "8"))).thenReturn(List.of("7"));
        assertThatThrownBy(() -> reads.markReadBatch("2", new String[]{"8", "7", "8"})).hasMessageContaining("关闭");
        verify(readMapper).lockPublishedNotices(List.of("7", "8"));
        verifyNoMoreInteractions(readMapper);
    }
}

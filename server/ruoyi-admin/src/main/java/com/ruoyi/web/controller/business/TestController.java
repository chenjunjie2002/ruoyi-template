package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserDeleteDto;
import com.ruoyi.common.core.domain.dto.TestUserDetailDto;
import com.ruoyi.common.core.domain.dto.TestUserListDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.system.service.ISysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 演示用户
 * 仅操作当前服务实例的内存数据，与系统账号隔离。
 *
 * @author ruoyi
 */
@Tag(name = "用户信息管理")
@RestController
@RequestMapping("/test/user")
public class TestController {
    @Autowired
    private ISysUserService userService;

    /**
     * 查询演示用户列表
     * 读取本实例中保存的全部演示用户。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 未分页的演示用户列表
     */
    @Operation(summary = "获取用户列表")
    @PostMapping("/list")
    public R<List<TestUserListVo>> userList(@RequestBody TestUserListDto request) {
        return R.ok(userService.listTestUsers());
    }

    /**
     * 获取演示用户详情
     * 使用整数编号查找演示用户，记录不存在时返回业务错误。需要登录。
     *
     * @param request 演示用户编号
     * @return 演示用户资料
     */
    @Operation(summary = "获取用户详细")
    @PostMapping("/detail")
    public R<TestUserDetailVo> getUser(@Valid @RequestBody TestUserDetailDto request) {
        return R.ok(userService.getTestUser(request.getUserId()));
    }

    /**
     * 保存演示用户
     * 按传入的编号写入内存，同一编号再次提交会覆盖原记录。需要登录。
     *
     * @param testUserCreateDto 演示用户编号、用户名和手机号
     * @return 演示用户保存结果
     */
    @Operation(summary = "新增用户")
    @PostMapping("/add")
    public R<Void> save(@Valid @RequestBody TestUserCreateDto testUserCreateDto) {
        userService.saveTestUser(testUserCreateDto);
        return R.ok();
    }

    /**
     * 修改演示用户
     * 用提交的资料替换已有记录，编号必须存在。需要登录。
     *
     * @param testUserUpdateDto 演示用户编号及新的用户资料
     * @return 演示用户修改结果
     */
    @Operation(summary = "更新用户")
    @PostMapping("/edit")
    public R<Void> update(@Valid @RequestBody TestUserUpdateDto testUserUpdateDto) {
        userService.updateTestUser(testUserUpdateDto);
        return R.ok();
    }

    /**
     * 删除演示用户
     * 从当前服务实例中移除指定编号的演示记录。需要登录。
     *
     * @param request 演示用户编号
     * @return 演示用户删除结果
     */
    @Operation(summary = "删除用户信息")
    @PostMapping("/remove")
    public R<Void> delete(@Valid @RequestBody TestUserDeleteDto request) {
        userService.deleteTestUser(request.getUserId());
        return R.ok();
    }
}

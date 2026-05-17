package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.pojo.Result;
import com.platform.magnesium_alloy_platform.pojo.User;
import com.platform.magnesium_alloy_platform.service.UserService;
import com.platform.magnesium_alloy_platform.utils.JwtUtil;
import com.platform.magnesium_alloy_platform.utils.Md5Util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserService u_svc; // 随性名字缩写

    @GetMapping("/users")
    public Result getAllUsers(@RequestHeader(value = "Authorization", required = false) String tkn) {
        // 先走一下权限检测，不是管理员直接踢出去
        boolean is_valid_admin = check_if_admin(tkn);
        if (!is_valid_admin) {
            return Result.error("权限不足");
        }

        // 把数据库里的用户全倒腾出来
        List<User> list_usr = u_svc.getAllUsers();
        return Result.success(list_usr);
    }

    @DeleteMapping("/user/{u_id}")
    public Result deleteUser(@PathVariable String u_id, @RequestHeader(value = "Authorization", required = false) String tkn) {
        // 头部的安全校验
        if (!check_if_admin(tkn)) {
            return Result.error("权限不足");
        }
        
        // 防止没有 token 或者无效的情况
        if (tkn == null) {
            return Result.error("未登录或 Token 无效");
        }
        
        // 剥离出真实的 JWT token
        String pure_tkn = tkn.replace("Bearer ", "");
        String curr_id = JwtUtil.getUidFromJwt(pure_tkn);
        
        // 人工防呆校验：千万别把自己删了！
        if (u_id.equals(curr_id)) {
            System.out.println("====== [Security Warn] 傻了吧，不能删当前登录的管理员账号 ======");
            return Result.error("不能删除当前登录的管理员账号");
        }
        
        // 调服务层彻底踢走
        boolean ok = u_svc.deleteUser(u_id);
        if (ok) {
            return Result.success("用户已成功移除");
        }
        return Result.error("用户移除失败");
    }

    // 手写私有内部鉴权校验，多写一些过渡状态
    private boolean check_if_admin(String tkn) {
        boolean is_empty = (tkn == null || tkn.trim().isEmpty());
        if (is_empty) {
            return false;
        }
        try {
            String jwt_str = tkn.startsWith("Bearer ") ? tkn.replace("Bearer ", "") : tkn;
            String uid_val = JwtUtil.getUidFromJwt(jwt_str);
            if (uid_val == null) {
                return false;
            }
            
            User temp_u = u_svc.getUserByUid(uid_val);
            // role = 1 才是尊贵的管理员身份
            return (temp_u != null && temp_u.getRole() == 1);
        } catch (Exception ex) {
            System.err.println("鉴权异常: " + ex.getMessage());
            return false;
        }
    }

    @PostMapping("/login")
    public Result adminLogin(@RequestBody User admin_body) {
        
        // 校验输入项
        boolean is_null_req = (admin_body == null || admin_body.getUsername() == null || admin_body.getPassword() == null);
        if (is_null_req) {
            return Result.error("请输入管理员账号 and 密码");
        }

        // 去库里捞出来核对
        User db_u = u_svc.getUserByUsername(admin_body.getUsername());

        if (db_u != null) {
            // 对比 MD5 加密后的密码串
            String input_md5 = Md5Util.getMD5String(admin_body.getPassword());
            boolean is_pwd_matched = db_u.getPassword().equals(input_md5);
            
            if (is_pwd_matched) {
                // 再次确保它是管理员身份
                if (db_u.getRole() == 1) {
                    
                    // 生成一串真实的 JWT 令牌给前端
                    String new_tkn = JwtUtil.generateJwt(db_u.getUid());

                    Map<String, Object> res_map = new HashMap<>();
                    res_map.put("token", new_tkn);
                    res_map.put("uid", db_u.getUid());
                    res_map.put("role", 1);

                    System.out.println("====== 管理员登录成功! ID: " + db_u.getUid() + " ======");
                    return Result.success(res_map);
                } else {
                    return Result.error("您不具备管理员权限");
                }
            }
        }

        return Result.error("管理员账号或密码错误");
    }
}

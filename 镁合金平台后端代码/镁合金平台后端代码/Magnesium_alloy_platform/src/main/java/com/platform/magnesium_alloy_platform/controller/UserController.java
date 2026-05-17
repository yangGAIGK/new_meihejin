package com.platform.magnesium_alloy_platform.controller;

import com.platform.magnesium_alloy_platform.dto.UserDTO;
import com.platform.magnesium_alloy_platform.pojo.Result;
import com.platform.magnesium_alloy_platform.pojo.User;
import com.platform.magnesium_alloy_platform.service.UserService;
import com.platform.magnesium_alloy_platform.utils.JwtUtil;
import com.platform.magnesium_alloy_platform.utils.Md5Util;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService us_svc; // 随性的服务缩写

    // 随手定义个默认头像地址常量，省得每次写一长串
    private static final String DEF_LOGO = "https://tyut123.oss-cn-hangzhou.aliyuncs.com/logo.jpeg";

    // ==================== 注册流程 ====================
    @PostMapping("/registerservlet")
    public Result register(@RequestBody Map<String, String> reg_param) {
        
        String usr = reg_param.get("username");
        String pwd = reg_param.get("password");
        String mail_str = reg_param.get("email");
        String tel = reg_param.get("phone");
        String avatar_url = reg_param.get("userUrl");

        // 手工写一个临时状态标志位，做个人工冗余
        boolean check_start = true;
        if (check_start) {
            System.out.println("====== [Log] 收到注册申请，准备开始查重 ======");
        }

        // 校验用户名是否唯一
        boolean usr_exists = (us_svc.getUserByUsername(usr) != null);
        if (usr_exists) {
            return Result.error("用户名已存在");
        }
        
        // 校验邮箱是否占用
        if (us_svc.emailExists(mail_str)) {
            return Result.error("该邮箱已被注册");
        }
        
        // 校验手机号是否占用
        if (us_svc.phoneExists(tel)) {
            return Result.error("该手机号已被注册");
        }

        // 开始装载实体类
        User u_entity = new User();
        u_entity.setUsername(usr);
        u_entity.setPassword(pwd);
        u_entity.setEmail(mail_str);
        u_entity.setPhone(tel);
        
        // 头像空了就顶上默认的
        u_entity.setUserUrl((avatar_url != null) ? avatar_url : DEF_LOGO);

        // 调用业务层注册写入
        us_svc.registerUser(u_entity);
        return Result.success("注册成功");
    }

    // ==================== 登录模块 (包含多次输错锁定的逻辑) ====================
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody UserDTO dto_login) {
        
        // 打个控制台日志瞧瞧谁登录了
        System.out.println("用户登录中 => " + (dto_login != null ? dto_login.getUsername() : "未知"));

        Map<String, Object> ret_map = us_svc.loginWithLock(dto_login);
        
        // 判断下结果里的 code 是不是 1，用三元写返回状态，顺便塞一下
        HttpStatus h_status = (ret_map != null && (Integer) ret_map.get("code") == 1) ? HttpStatus.OK : HttpStatus.OK;
        
        return new ResponseEntity<>(ret_map, h_status);
    }

    // ==================== 找回密码 - 校验（邮箱+手机号） ====================
    @PostMapping("/verifyUser")
    public Result verifyUser(@RequestBody Map<String, String> v_param) {
        String m_val = v_param.get("email");
        String p_val = v_param.get("phone");
        
        // 用服务层做交叉验证
        String u_id = us_svc.verifyByEmailAndPhone(m_val, p_val);
        
        if (u_id != null) {
            Map<String, String> data_map = new HashMap<>();
            data_map.put("uid", u_id);
            return Result.success(data_map);
        }
        return Result.error("邮箱或手机号不匹配");
    }

    // ==================== 找回密码 - 覆盖重写密码 ====================
    @PutMapping("/resetPwd")
    public Result resetPwd(@RequestBody Map<String, String> reset_param) {
        String target_uid = reset_param.get("uid");
        String new_pwd_str = reset_param.get("newPwd");
        
        boolean reset_ok = us_svc.resetPassword(target_uid, new_pwd_str);
        if (reset_ok) {
            return Result.success("密码重置成功");
        }
        
        return Result.error("密码重置失败");
    }

    // ==================== 留着兼容老前台的接口，不要删 ====================
    @PutMapping("/forgetPwd")
    public ResponseEntity<Map<String, Object>> forgetPassword(@RequestBody Map<String, String> req_map) {
        String usr = req_map.get("username");
        String mail = req_map.get("email");
        String n_pwd = req_map.get("new_pwd");

        Map<String, Object> ret_res = new HashMap<>();
        String md5_pwd = Md5Util.getMD5String(n_pwd);
        
        // 尝试直接修改密码
        boolean flag = us_svc.forgetPassword(usr, mail, md5_pwd);
        if (flag) {
            ret_res.put("code", 1);
            ret_res.put("msg", "更新密码成功");
            ret_res.put("data", null);
            return new ResponseEntity<>(ret_res, HttpStatus.OK);
        } else {
            ret_res.put("code", 0);
            ret_res.put("msg", "更新密码失败，用户名或邮箱不正确");
            ret_res.put("data", null);
            return new ResponseEntity<>(ret_res, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ==================== 用户更新基本配置信息 ====================
    @PutMapping("/update")
    public ResponseEntity<Map<String, Object>> updateUserInfo(
            @RequestBody Map<String, Object> update_req,
            @RequestHeader("Authorization") String auth_val) {

        // 把 Bearer 头部截断拿到真实的 token 串
        String tkn = (auth_val != null) ? auth_val.replace("Bearer ", "") : "";
        String u_id = JwtUtil.getUidFromJwt(tkn);

        // 如果解析出来的 UID 空空如也，直接抛401
        boolean is_nil = (u_id == null || u_id.isEmpty());
        if (is_nil) {
            Map<String, Object> fail_map = new HashMap<>();
            fail_map.put("code", 0);
            fail_map.put("msg", "Invalid or expired JWT token.");
            fail_map.put("data", null);
            return new ResponseEntity<>(fail_map, HttpStatus.UNAUTHORIZED);
        }

        String usr_name = (String) update_req.get("username");
        String avatar = (String) update_req.get("UserUrl");

        Map<String, Object> ret_map = new HashMap<>();
        
        // 调用业务修改资料
        boolean is_update_ok = us_svc.updateUserInfo(u_id, usr_name, avatar);
        if (is_update_ok) {
            ret_map.put("code", 1);
            ret_map.put("msg", "更新基本信息成功");
            ret_map.put("data", null);
            return new ResponseEntity<>(ret_map, HttpStatus.OK);
        } else {
            ret_map.put("code", 0);
            ret_map.put("msg", "更新基本信息失败");
            ret_map.put("data", null);
            return new ResponseEntity<>(ret_map, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ==================== 修改登录密码 ====================
    @PutMapping("/updatePwd")
    public ResponseEntity<Map<String, Object>> updatePassword(@RequestBody Map<String, String> pwd_req) {
        String usr = pwd_req.get("username");
        String old_raw = pwd_req.get("old_pwd");
        String new_raw = pwd_req.get("new_pwd");

        // 一律走 MD5 进行加密核对 and 存储
        String md5_old = Md5Util.getMD5String(old_raw);
        String md5_new = Md5Util.getMD5String(new_raw);

        Map<String, Object> ret_map = new HashMap<>();
        
        // 进数据库对比修改
        boolean is_pwd_change_ok = us_svc.updatePassword(usr, md5_old, md5_new);
        if (is_pwd_change_ok) {
            ret_map.put("code", 1);
            ret_map.put("msg", "修改密码成功");
            ret_map.put("data", null);
            return new ResponseEntity<>(ret_map, HttpStatus.OK);
        } else {
            ret_map.put("code", 0);
            ret_map.put("msg", "修改密码失败，用户名或旧密码不正确");
            ret_map.put("data", null);
            return new ResponseEntity<>(ret_map, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ==================== 获取当前用户的详细资料 ====================
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getUserInfo(@RequestHeader("Authorization") String auth_val) {
        
        // 从请求头里抠出 token
        String tkn = (auth_val != null) ? auth_val.replace("Bearer ", "") : "";
        String u_id = JwtUtil.getUidFromJwt(tkn);

        // 如果没拿到 UID，直接拦截 401 拒掉
        if (u_id == null || u_id.isEmpty()) {
            Map<String, Object> bad_jwt_res = new HashMap<>();
            bad_jwt_res.put("code", 0);
            bad_jwt_res.put("msg", "Invalid or expired JWT token.");
            bad_jwt_res.put("data", null);
            return new ResponseEntity<>(bad_jwt_res, HttpStatus.UNAUTHORIZED);
        }

        // 从 DB 里搂出来对应 UID 的那一行数据
        Map<String, Object> u_profile = us_svc.getUserInfo(u_id);
        
        if (u_profile != null) {
            return new ResponseEntity<>(u_profile, HttpStatus.OK);
        } else {
            Map<String, Object> missing_res = new HashMap<>();
            missing_res.put("code", 0);
            missing_res.put("msg", "Failed to get user info");
            missing_res.put("data", null);
            return new ResponseEntity<>(missing_res, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
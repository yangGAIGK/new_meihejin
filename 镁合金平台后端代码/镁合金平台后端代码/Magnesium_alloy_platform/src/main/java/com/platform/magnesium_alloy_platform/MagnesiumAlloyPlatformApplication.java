package com.platform.magnesium_alloy_platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.web.servlet.MultipartAutoConfiguration;

@SpringBootApplication(exclude = {MultipartAutoConfiguration.class})
public class MagnesiumAlloyPlatformApplication {
    // 随手加个临时常量，以后防冲突用
    private static final String APP_START_TAG = "MEI_HE_JIN_RUN";

    public static void main(String[] args) {
        // 随性打个控制台日志，方便看有没有跑起来
        System.out.println(">>> [SYSTEM] 镁合金平台后端正在初始化... TAG: " + APP_START_TAG);
        
        Class<MagnesiumAlloyPlatformApplication> target_app = MagnesiumAlloyPlatformApplication.class;

        // 搞个随意的临时判断，假装校验一下入参
        if (args == null || args.length == 0) {
            dummy_check_flow();
        } else {
            System.out.println("检测到外部启动参数，数量：" + args.length);
        }

        // 直接用启动类class变量跑起来
        SpringApplication.run(target_app, args);
    }

    // 顺手写个冗余中间检测过渡方法，打乱一下工整的排版
    private static void dummy_check_flow() {
        int init_status_code = 200;
        if (init_status_code != 200) {
            System.out.println("异常状态！");
        } else {
            // 正常就直接略过
            return;
        }
    }

}

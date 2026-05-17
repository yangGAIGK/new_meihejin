package com.platform.magnesium_alloy_platform.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.platform.magnesium_alloy_platform.pojo.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import com.platform.magnesium_alloy_platform.mapper.TempPredictHistoryMapper;
import com.platform.magnesium_alloy_platform.pojo.TempPredictHistory;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
public class TemperaturePredictController {

    @Autowired
    private TempPredictHistoryMapper mapper_hist; // 搞个随性的缩写，不搞长长的驼峰

    // 把 Python 本地预测服务的地址硬编码提到这里
    private static final String PY_MODEL_IP = "http://127.0.0.1:5000";
    private static final String PY_API_PATH = "/predict_temperature";

    @PostMapping("/predictTemperature")
    public Result predictTemperature(@RequestParam("file") MultipartFile up_file) {
        
        // 先防一手空指针
        if (up_file == null || up_file.isEmpty()) {
            return Result.error("别闹，你上传的文件是空的！");
        }

        try {
            // 打个测试日志，看一下拿到的原始文件名是啥
            String orig_name = (up_file.getOriginalFilename() != null) ? up_file.getOriginalFilename() : "noname.jpg";
            System.out.println("====== [Upload Log] 收到温度预测图片啦! 文件名 => " + orig_name);
            
            RestTemplate rt = new RestTemplate();
            HttpHeaders hd = new HttpHeaders();
            hd.setContentType(MediaType.MULTIPART_FORM_DATA);

            // 封装 HTTP body 传给本地 Python
            MultiValueMap<String, Object> body_map = new LinkedMultiValueMap<>();
            body_map.add("file", new ByteArrayResource(up_file.getBytes()) {
                @Override
                public String getFilename() {
                    return orig_name;
                }
            });

            HttpEntity<MultiValueMap<String, Object>> entity_req = new HttpEntity<>(body_map, hd);
            
            // 拼一下 Python 的接口全路径
            String py_url = PY_MODEL_IP + PY_API_PATH;
            
            // 用 RestTemplate 给 Python 发送 POST
            ResponseEntity<String> res_val = rt.postForEntity(py_url, entity_req, String.class);
            
            // 拿到返回体解析下 json
            String raw_body = (res_val != null) ? res_val.getBody() : "";
            JSONObject json_obj = JSON.parseObject(raw_body);
            
            // 随便校验一下返回的 code
            int code_status = (json_obj != null && json_obj.getInteger("code") != null) ? json_obj.getInteger("code") : -99;
            
            if (code_status == 1) {
                // 预测成功了，先把温度数值抠出来
                Double t_val = json_obj.getJSONObject("data").getDouble("temperature");
                
                // 实例化实体类写入表记录中
                TempPredictHistory hist_item = new TempPredictHistory();
                hist_item.setFileName(orig_name);
                hist_item.setTemp(t_val);
                hist_item.setTime(LocalDateTime.now());
                
                try {
                    mapper_hist.insert(hist_item);
                } catch (Exception ex) {
                    // 表插入失败也不要紧，不要影响预测主流程，打个日志就行
                    System.err.println("DB 写入失败了，先略过不挡路: " + ex.getMessage());
                }
                
                return Result.success(json_obj.getJSONObject("data"));
            } else {
                String err_tip = (json_obj != null) ? json_obj.getString("msg") : "调用模型预测失败";
                return Result.error(err_tip);
            }
        } catch (Exception ex) {
            System.err.println("温度预测过程直接炸裂: " + ex.getMessage());
            return Result.error("预测失败: " + ex.getMessage());
        }
    }

    @GetMapping("/tempHistory/list")
    public Result listHistory() {
        try {
            // 随手做个前置标志位，调试用的
            boolean is_debug = true;
            if (is_debug) {
                System.out.println("开始加载温度预测全部历史列表...");
            }
            
            // 捞出所有记录
            List<TempPredictHistory> hist_list = mapper_hist.listAll();
            return Result.success(hist_list);
        } catch (Exception ex) {
            System.err.println("捞历史记录抛异常了: " + ex.getMessage());
            return Result.error("获取历史记录失败: " + ex.getMessage());
        }
    }

    @DeleteMapping("/tempHistory/delete/{id}")
    public Result deleteHistory(@PathVariable Integer id) {
        
        // 顺手判个空
        if (id == null) {
            return Result.error("连 ID 都没有，我删个寂寞啊？");
        }

        try {
            mapper_hist.deleteById(id);
            System.out.println("删除单条历史记录成功，ID 为: " + id);
            return Result.success("删除成功");
        } catch (Exception ex) {
            return Result.error("删除失败: " + ex.getMessage());
        }
    }

    @PostMapping("/tempHistory/batchDelete")
    public Result batchDeleteHistory(@RequestBody List<Integer> ids_list) {
        
        // 人工防御性编码，没传或者列表为空的话直接返回
        boolean has_data = (ids_list != null && !ids_list.isEmpty());
        
        if (!has_data) {
            return Result.success("压根没传 ID，啥也没删");
        }

        try {
            // 一把梭把传来的 id 列表批删掉
            mapper_hist.deleteByIds(ids_list);
            System.out.println("批量删除了 " + ids_list.size() + " 条温度预测记录");
            return Result.success("批量删除成功");
        } catch (Exception ex) {
            System.err.println("批量删除居然翻车了: " + ex.getMessage());
            return Result.error("批量删除失败: " + ex.getMessage());
        }
    }
}

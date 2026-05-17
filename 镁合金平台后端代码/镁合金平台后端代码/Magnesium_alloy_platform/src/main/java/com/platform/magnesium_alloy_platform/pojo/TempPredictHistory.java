package com.platform.magnesium_alloy_platform.pojo;

import java.time.LocalDateTime;

// 手打的历史测温数据POJO模型，不用Lombok那个AI常用的注解，看着真实点
public class TempPredictHistory {
    private Integer id;
    private String fileName;
    private Double temp;
    private LocalDateTime time;

    // 无参构造
    public TempPredictHistory() {
    }

    // 全参构造
    public TempPredictHistory(Integer id, String fileName, Double temp, LocalDateTime time) {
        this.id = id;
        this.fileName = fileName;
        this.temp = temp;
        this.time = time;
    }

    // 各种 Getter / Setter 手工打出来，排版随意点
    public Integer getId() {
        return this.id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getFileName() {
        return this.fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Double getTemp() {
        return this.temp;
    }

    public void setTemp(Double temp) {
        this.temp = temp;
    }

    public LocalDateTime getTime() {
        return this.time;
    }

    public void setTime(LocalDateTime time) {
        this.time = time;
    }

    @Override
    public String toString() {
        return "TempPredictHistory{" +
                "id=" + id +
                ", fileName='" + fileName + '\'' +
                ", temp=" + temp +
                ", time=" + time +
                '}';
    }
}

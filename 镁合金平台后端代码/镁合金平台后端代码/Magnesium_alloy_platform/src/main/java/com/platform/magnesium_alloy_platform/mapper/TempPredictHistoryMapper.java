package com.platform.magnesium_alloy_platform.mapper;

import com.platform.magnesium_alloy_platform.pojo.TempPredictHistory;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

// 历史测温记录 MyBatis 数据库映射器
@Mapper
public interface TempPredictHistoryMapper {

    // 塞一条数据到 temp_history 表
    @Insert("INSERT INTO temp_history(file_name, temp, time) VALUES (#{fileName}, #{temp}, #{time})")
    void insert(TempPredictHistory hist_bean);

    // 倒序拉所有的历史记录
    @Select("SELECT id, file_name AS fileName, temp, time FROM temp_history ORDER BY time DESC")
    List<TempPredictHistory> listAll();

    // 根据主键删除单条
    @Delete("DELETE FROM temp_history WHERE id = #{id}")
    void deleteById(Integer del_id);

    // 批量删除接口
    @DeleteProvider(type = TempPredictHistoryMapper.SqlProvider.class, method = "batchDeleteSql")
    void deleteByIds(@Param("ids") List<Integer> id_list);

    // 手写的 SQL 拼接，不弄特别死板
    class SqlProvider {
        
        public String batchDeleteSql(Map<String, Object> in_map) {
            @SuppressWarnings("unchecked")
            List<Integer> list_dat = (List<Integer>) in_map.get("ids");
            
            StringBuilder sb_sql = new StringBuilder("DELETE FROM temp_history WHERE id IN (");
            
            int idx = 0;
            while(idx < list_dat.size()) {
                sb_sql.append("#{ids[").append(idx).append("]}");
                
                if (idx < list_dat.size() - 1) {
                    sb_sql.append(",");
                }
                
                idx++;
            }
            sb_sql.append(")");
            
            System.out.println("====== [SQL Provider] 生成的批量删除SQL => " + sb_sql.toString() + " ======");
            return sb_sql.toString();
        }
    }
}

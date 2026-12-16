package org.jeecg.modules.wms.analysis.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Description: 大屏趋势图数据
 * @Author: jeecg-boot
 * @Date:   2026-11-10
 * @Version: V1.0
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TrendData {
    /** 月份名称，如：1月 */
    private String name;
    /** 数量 */
    private Integer value;
}

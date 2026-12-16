package org.jeecg.modules.wms.analysis.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Description: 大屏排行榜数据
 * @Author: jeecg-boot
 * @Date:   2026-11-10
 * @Version: V1.0
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RankData {
    /** 名称，如：货主名称 */
    private String name;
    /** 合计数量 */
    private Long total;
}

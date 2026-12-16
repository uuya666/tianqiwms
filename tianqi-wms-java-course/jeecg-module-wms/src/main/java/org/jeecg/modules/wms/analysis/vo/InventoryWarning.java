package org.jeecg.modules.wms.analysis.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * @Description: 大屏库存预警数据
 * @Author: jeecg-boot
 * @Date:   2026-12-14
 * @Version: V1.0
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class InventoryWarning {

    /** 库存记录id */
    private String id;

    /** 商品名称 */
    private String productName;

    /** 商品编码 */
    private String productCode;

    /** 货主名称 */
    private String ownerName;

    /** 储位编码 */
    private String locationCode;

    /** 批次号 */
    private String batchNumber;

    /** 在库数量 */
    private Integer stockQuantity;

    /** 保质期到期日 */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date expiryDate;

    /** 距离到期的天数，负数表示已过期 */
    private Integer daysToExpiry;

    /** 预警类型：EXPIRED-已过期，EXPIRING-临期 */
    private String warningType;
}

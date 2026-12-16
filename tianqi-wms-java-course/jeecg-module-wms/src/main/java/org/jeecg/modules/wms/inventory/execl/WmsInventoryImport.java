package org.jeecg.modules.wms.inventory.execl;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * @Description: 库存导入/导出模型类
 * @Author: Mr.M
 * @Date:   2025-08-05
 * @Version: V1.0
 */
@Data
@ColumnWidth(18)
public class WmsInventoryImport implements Serializable {
    private static final long serialVersionUID = 1L;

    /**仓库名称*/
    @ExcelProperty(value = "仓库名称", index = 0)
    private String warehouseName;
    /**货主编码*/
    @ExcelProperty(value = "货主编码", index = 1)
    private String ownerId;
    /**货主*/
    @ExcelProperty(value = "货主", index = 2)
    private String ownerName;
    /**商品编码*/
    @ExcelProperty(value = "商品编码", index = 3)
    private String productCode;
    /**商品名称*/
    @ExcelProperty(value = "商品名称", index = 4)
    private String productName;
    /**储位编码*/
    @ExcelProperty(value = "储位编码", index = 5)
    private String locationCode;
    /**批号*/
    @ExcelProperty(value = "批号", index = 6)
    private String batchNumber;
    /**保质期到期日*/
    @ExcelProperty(value = "保质期到期日", index = 7)
    @DateTimeFormat("yyyy-MM-dd")
    @ColumnWidth(16)
    private Date expiryDate;
    /**数量*/
    @ExcelProperty(value = "数量", index = 8)
    private Integer stockQuantity;
}

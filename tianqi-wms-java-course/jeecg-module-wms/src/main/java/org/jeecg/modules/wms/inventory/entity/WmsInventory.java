package org.jeecg.modules.wms.inventory.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.jeecg.common.aspect.annotation.Dict;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * @Description: 库存表
 * @Author: jeecg-boot
 * @Date:   2026-11-03
 * @Version: V1.0
 */
@Data
@TableName("wms_inventory")
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description="库存表")
public class WmsInventory implements Serializable {
    private static final long serialVersionUID = 1L;

	/**主键*/
	@TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
	@ExcelIgnore
    private String id;
	/**创建人*/
    @Schema(description = "创建人")
	@ExcelIgnore
    private String createBy;
	/**创建日期*/
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建日期")
	@ExcelIgnore
    private Date createTime;
	/**更新人*/
    @Schema(description = "更新人")
	@ExcelIgnore
    private String updateBy;
	/**更新日期*/
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新日期")
	@ExcelIgnore
    private Date updateTime;
	/**所属部门*/
    @Schema(description = "所属部门")
	@ExcelIgnore
    private String sysOrgCode;
	/**商品id*/
	@Excel(name = "商品id", width = 15)
    @Schema(description = "商品id")
	@ExcelIgnore
    private String productId;
	/**储位编码*/
	@Excel(name = "储位编码", width = 15)
    @Schema(description = "储位编码")
	@ExcelProperty("储位编码")
    private String locationCode;
	/**容器编码*/
	@Excel(name = "容器编码", width = 15)
    @Schema(description = "容器编码")
	@ExcelIgnore
    private String containerCode;
	/**在库数量*/
	@Excel(name = "在库数量", width = 15)
    @Schema(description = "在库数量")
	@ExcelProperty("在库数量")
    private Integer stockQuantity;
	/**分配数量*/
	@Excel(name = "分配数量", width = 15)
    @Schema(description = "分配数量")
	@ExcelProperty("分配数量")
    private Integer allocatedQuantity;
	/**可用数量*/
	@Excel(name = "可用数量", width = 15)
	@ExcelProperty("可用数量")
    @Schema(description = "可用数量")
    private Integer availableQuantity;
	/**批号 */
	@ExcelProperty("批号 ")
	@Excel(name = "批号 ", width = 15)
    @Schema(description = "批号 ")
    private String batchNumber;
	/**入库时间*/
	@Excel(name = "入库时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "入库时间")
	@ExcelProperty("入库时间")
    private Date stockInTime;
	/**保质期到期日*/
	@Excel(name = "保质期到期日", width = 15, format = "yyyy-MM-dd")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern="yyyy-MM-dd")
    @Schema(description = "保质期到期日")
	@ExcelProperty("保质期到期日")
    private Date expiryDate;
	/**货主*/
	@Excel(name = "货主编码", width = 15)
	@Dict(dicCode = "wms_cargo_owners,owner_code,id")
    @Schema(description = "货主编码")
	@ExcelProperty("货主编码")
    private String ownerId;
	/**是否可售*/
	@Excel(name = "是否可售", width = 15, dicCode = "yn")
	@Dict(dicCode = "yn")
    @Schema(description = "是否可售")
	@ExcelIgnore
    private String isSellable;
	/**仓库id*/
	@Excel(name = "仓库id", width = 15)
    @Schema(description = "仓库id")
	@ExcelIgnore
    private String warehouseId;

	// ========== 关联查询瞬态字段（非数据库字段） ==========

	/**商品名称*/
	@TableField(exist = false)
	@Schema(description = "商品名称")
	@ExcelProperty("商品")
	private String productName;

	/**商品编码*/
	@TableField(exist = false)
	@Schema(description = "商品编码")
	@ExcelProperty("商品编码")
	private String productCode;

	/**仓库名称*/
	@TableField(exist = false)
	@Schema(description = "仓库名称")
	@ExcelProperty("仓库名称")
	private String warehouseName;

	/**仓库编码（用于查询条件过滤）*/
	@TableField(exist = false)
	@Schema(description = "仓库编码")
	@ExcelIgnore
	private String warehouseCode;

	/**储区名称*/
	@TableField(exist = false)
	@Schema(description = "储区名称")
	@ExcelIgnore
	private String zoneName;

	/**货主名称*/
	@TableField(exist = false)
	@Schema(description = "货主名称")
	@ExcelProperty("货主")
	private String ownerName;

	/**储区id（用于查询条件过滤）*/
	@TableField(exist = false)
	@Schema(description = "储区id")
	@DateTimeFormat
	@ExcelIgnore
	private String zoneId;

	/**储位类型（来自储位表，前端按字典 location_type 渲染）*/
	@TableField(exist = false)
	@Schema(description = "储位类型")
	@ExcelIgnore
	private String locationType;

	/**储区类型（来自储区表，前端按字典 zone_type 渲染）*/
	@TableField(exist = false)
	@Schema(description = "储区类型")
	@ExcelIgnore
	private String zoneType;
}

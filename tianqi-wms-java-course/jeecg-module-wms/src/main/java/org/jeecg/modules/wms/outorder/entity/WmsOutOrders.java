package org.jeecg.modules.wms.outorder.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecg.common.aspect.annotation.Dict;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;

/**
 * @Description: 出库单主表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Schema(description="出库单主表")
@Data
@TableName("wms_out_orders")
public class WmsOutOrders implements Serializable {
    private static final long serialVersionUID = 1L;

	/**主键*/
	@TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
	/**创建人*/
    @Schema(description = "创建人")
    private java.lang.String createBy;
	/**创建日期*/
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建日期")
    private java.util.Date createTime;
	/**更新人*/
    @Schema(description = "更新人")
    private java.lang.String updateBy;
	/**更新日期*/
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新日期")
    private java.util.Date updateTime;
	/**所属部门*/
    @Schema(description = "所属部门")
    private java.lang.String sysOrgCode;
	/**出库单号*/
	@Excel(name = "出库单号", width = 20)
    @Schema(description = "出库单号")
    private java.lang.String orderNo;
	/**出库类型*/
	@Excel(name = "出库类型", width = 15, dicCode = "out_order_type")
    @Dict(dicCode = "out_order_type")
    @Schema(description = "出库类型")
    private java.lang.String orderType;
	/**订单来源*/
	@Excel(name = "订单来源", width = 15, dicCode = "out_order_source")
    @Dict(dicCode = "out_order_source")
    @Schema(description = "订单来源")
    private java.lang.String orderSource;
	/**来源单号*/
	@Excel(name = "来源单号", width = 15)
    @Schema(description = "来源单号")
    private java.lang.String orderSourceNo;
	/**仓库id*/
	@Excel(name = "仓库", width = 15, dictTable = "wms_warehouses", dicText = "warehouse_name", dicCode = "id")
    @Dict(dictTable = "wms_warehouses", dicText = "warehouse_name", dicCode = "id")
    @Schema(description = "仓库id")
    private java.lang.String warehouseId;
	/**货主id*/
	@Excel(name = "货主", width = 15, dictTable = "wms_cargo_owners", dicText = "owner_name", dicCode = "id")
    @Dict(dictTable = "wms_cargo_owners", dicText = "owner_name", dicCode = "id")
    @Schema(description = "货主id")
    private java.lang.String ownerId;
	/**客户id*/
	@Excel(name = "客户id", width = 15)
    @Schema(description = "客户id")
    private java.lang.String customerId;
	/**预计发货时间*/
	@Excel(name = "预计发货时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预计发货时间")
    private java.util.Date expectedShipTime;
	/**实际发货时间*/
	@Excel(name = "实际发货时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "实际发货时间")
    private java.util.Date actualShipTime;
	/**总商品数量*/
	@Excel(name = "总商品数量", width = 15)
    @Schema(description = "总商品数量")
    private java.lang.Integer totalQuantity;
	/**总sku种类数*/
	@Excel(name = "总sku种类数", width = 15)
    @Schema(description = "总sku种类数")
    private java.lang.Integer totalSku;
	/**总重量*/
	@Excel(name = "总重量", width = 15)
    @Schema(description = "总重量")
    private java.lang.Integer totalWeight;
	/**总体积*/
	@Excel(name = "总体积", width = 15)
    @Schema(description = "总体积")
    private java.lang.Integer totalVolume;
	/**承运商编码*/
	@Excel(name = "承运商编码", width = 15)
    @Schema(description = "承运商编码")
    private java.lang.String carrierCode;
	/**收货人*/
	@Excel(name = "收货人", width = 15)
    @Schema(description = "收货人")
    private java.lang.String consignee;
	/**收货时间*/
	@Excel(name = "收货时间", width = 20, format = "yyyy-MM-dd HH:mm:ss")
	@JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss")
    @Schema(description = "收货时间")
    private java.util.Date shippingTime;
	/**收货地址*/
	@Excel(name = "收货地址", width = 15)
    @Schema(description = "收货地址")
    private java.lang.String shippingAddress;
	/**联系方式*/
	@Excel(name = "联系方式", width = 15)
    @Schema(description = "联系方式")
    private java.lang.String contact;
	/**状态*/
	@Excel(name = "状态", width = 15, dicCode = "out_order_status")
    @Dict(dicCode = "out_order_status")
    @Schema(description = "状态")
    private java.lang.String status;
	/**备注*/
	@Excel(name = "备注", width = 15)
    @Schema(description = "备注")
    private java.lang.String remark;
	/**波次id*/
	@Excel(name = "波次id", width = 15)
    @Schema(description = "波次id")
    private java.lang.String waveId;
	/**是否创建运单*/
	@Excel(name = "是否创建运单", width = 15)
    @Schema(description = "是否创建运单")
    private java.lang.String createdWaybill;
	/**包裹策略*/
	@Excel(name = "包裹策略", width = 15)
    @Schema(description = "包裹策略")
    private java.lang.String shipmentStrategy;
	/**收件人省*/
	@Excel(name = "收件人省", width = 15)
    @Schema(description = "收件人省")
    private java.lang.String shippingProvince;
	/**收件人市*/
	@Excel(name = "收件人市", width = 15)
    @Schema(description = "收件人市")
    private java.lang.String shippingCity;
	/**收件人区县*/
	@Excel(name = "收件人区县", width = 15)
    @Schema(description = "收件人区县")
    private java.lang.String shippingCounty;
	/**省市区编码*/
	@Excel(name = "省市区编码", width = 15)
    @Schema(description = "省市区编码")
    private java.lang.String region;
	/**租户id*/
    @Schema(description = "租户id")
    private java.lang.Integer tenantId;

    /**仓库名称(联表查询字段,非数据库列)*/
    @TableField(exist = false)
    private java.lang.String warehouseName;
    /**货主名称(联表查询字段,非数据库列)*/
    @TableField(exist = false)
    private java.lang.String ownerName;
    /**波次号(联表查询字段,非数据库列)*/
    @TableField(exist = false)
    private java.lang.String waveNo;
    /**商品id(波次分组用,非数据库列)*/
    @TableField(exist = false)
    private java.lang.String skuId;
}

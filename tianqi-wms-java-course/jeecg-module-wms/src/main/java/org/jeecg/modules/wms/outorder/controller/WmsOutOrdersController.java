package org.jeecg.modules.wms.outorder.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrders;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersAllocation;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersAllocationService;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersItemsService;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersService;
import org.jeecg.modules.wms.outorder.vo.WmsOutOrdersPage;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * @Description: 出库单主表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Tag(name="出库单主表")
@RestController
@RequestMapping("/outorder/wmsOutOrders")
@Slf4j
public class WmsOutOrdersController {

	@Autowired
	private IWmsOutOrdersService wmsOutOrdersService;
	@Autowired
	private IWmsOutOrdersItemsService wmsOutOrdersItemsService;
	@Autowired
	private IWmsOutOrdersAllocationService wmsOutOrdersAllocationService;

	/**
	 * 分页列表查询
	 *
	 * @param wmsOutOrders
	 * @param pageNo
	 * @param pageSize
	 * @param req
	 * @return
	 */
	@Operation(summary="出库单主表-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<WmsOutOrders>> queryPageList(WmsOutOrders wmsOutOrders,
								 @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								 @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								 HttpServletRequest req) {
		IPage<WmsOutOrders> pageList = wmsOutOrdersService.queryPageList(wmsOutOrders, pageNo, pageSize);
		return Result.OK(pageList);
	}

	/**
	 * 通过主表id查询出库单明细（打印用）
	 *
	 * @param id 出库单主表id
	 * @return List<WmsOutOrdersItems>
	 */
	@Operation(summary="出库单明细-通过主表ID查询")
	@GetMapping(value = "/queryWmsOutOrdersItemsByMainId")
	public Result<List<WmsOutOrdersItems>> queryWmsOutOrdersItemsListByMainId(@RequestParam(name="id",required=true) String id) {
		List<WmsOutOrdersItems> wmsOutOrdersItemsList = wmsOutOrdersItemsService.selectByMainId(id);
		return Result.OK(wmsOutOrdersItemsList);
	}

	/**
	 * 通过主表id查询出库单分配明细
	 *
	 * @param id 出库单主表id
	 * @return List<WmsOutOrdersAllocation>
	 */
	@Operation(summary="出库单分配明细-通过主表ID查询")
	@GetMapping(value = "/queryWmsOutOrdersAllocationByMainId")
	public Result<List<WmsOutOrdersAllocation>> queryWmsOutOrdersAllocationListByMainId(@RequestParam(name="id",required=true) String id) {
		List<WmsOutOrdersAllocation> wmsOutOrdersAllocationList = wmsOutOrdersAllocationService.selectByMainId(id);
		return Result.OK(wmsOutOrdersAllocationList);
	}

	/**
	 * 通过id查询出库单主表
	 *
	 * @param id
	 * @return
	 */
	@Operation(summary="出库单主表-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<WmsOutOrders> queryById(@RequestParam(name="id",required=true) String id) {
		WmsOutOrders wmsOutOrders = wmsOutOrdersService.getById(id);
		if(wmsOutOrders==null) {
			return Result.error("未找到对应数据");
		}
		return Result.OK(wmsOutOrders);
	}

	/**
	 * 新增出库单，同时保存出库单明细
	 *
	 * @param wmsOutOrdersPage 出库单及明细
	 * @return 新增后的出库单，已包含生成的主键
	 */
	@Operation(summary = "出库单-新增")
	@PostMapping(value = "/add")
	public Result<WmsOutOrders> add(@RequestBody WmsOutOrdersPage wmsOutOrdersPage) {
		WmsOutOrders wmsOutOrders = new WmsOutOrders();
		BeanUtils.copyProperties(wmsOutOrdersPage, wmsOutOrders);
		wmsOutOrdersService.add(wmsOutOrders, wmsOutOrdersPage.getWmsOutOrdersItemsList());
		return Result.OK(wmsOutOrders);
	}

	/**
	 * 编辑出库单，明细按出库单id整体覆盖
	 *
	 * @param wmsOutOrdersPage 出库单及明细
	 * @return 操作结果
	 */
	@Operation(summary = "出库单-编辑")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
	public Result<String> edit(@RequestBody WmsOutOrdersPage wmsOutOrdersPage) {
		WmsOutOrders wmsOutOrders = new WmsOutOrders();
		BeanUtils.copyProperties(wmsOutOrdersPage, wmsOutOrders);
		wmsOutOrdersService.updateMain(wmsOutOrders, wmsOutOrdersPage.getWmsOutOrdersItemsList());
		return Result.OK("编辑成功!");
	}
	@Operation(summary = "出库单-提交审核")
	@RequestMapping(value = "/submitAudit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> submitAudit(@RequestParam(name="id",required=true) String id){
		wmsOutOrdersService.submitAudit(id);
		return Result.OK("提交审核成功!");
	}
	@Operation(summary = "出库单-审核")
	@RequestMapping(value = "/audit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> audit(@RequestBody WmsOutOrders wmsOutOrders) {
		wmsOutOrdersService.audit(wmsOutOrders.getId(), wmsOutOrders.getStatus());
		return Result.OK("审核成功!");
	}
	@Operation(summary = "出库单-通过id删除")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		wmsOutOrdersService.deleteMain(id);
		return Result.OK("删除成功!");
	}

	@Operation(summary = "出库单-分配库存")
	@RequestMapping(value = "/allocateStock", method = {RequestMethod.PUT, RequestMethod.POST})
	public Result<String> allocateStock(@RequestParam(name="ids",required=true) String ids) {

		//非空校验
		if (StringUtils.isEmpty(ids)) {
			return Result.error("请选择需要分配库存的订单");
		}
		//分配成功数量
		int allocatedCount = 0;
		//失败原因，按单据汇总后返回给前端展示
		List<String> failReasons = new ArrayList<>();
		String[] idArray = ids.split(",");
		for (String id : idArray) {
			String i = WarehouseDictEnum.OUTBOUND_FAILED.getCode();
			try {
				//分配库存
				i = wmsOutOrdersService.allocateStock(id);
			} catch (Exception e) {
				log.error("出库单{}分配库存失败", id, e);
				failReasons.add(buildAllocateFailMessage(id, e.getMessage()));
				continue;
			}
			if (i.equals(WarehouseDictEnum.OUTBOUND_ALLOCATED.getCode())) {
				//成功数量加1
				allocatedCount++;
			} else {
				//库存不足等业务失败不会抛异常，需按明细的数量缺口说明原因
				failReasons.add(buildAllocateFailMessage(id, null));
			}
		}
		//失败数量
		int failNum = idArray.length - allocatedCount;
		StringBuilder message = new StringBuilder("分配库存成功" + allocatedCount + "条,失败" + failNum + "条");
		if (!failReasons.isEmpty()) {
			message.append("。失败原因：").append(String.join("；", failReasons));
		}
		return Result.OK(message.toString());
	}

	/**
	 * 组装分配失败原因：
	 * 有异常信息时直接使用异常提示（如未指定仓库、状态不允许分配），
	 * 否则按出库单明细的数量缺口说明库存不足。
	 *
	 * @param orderId      出库单主键
	 * @param errorMessage 分配过程中抛出的异常信息，无异常时为空
	 * @return 可直接展示给用户的失败原因
	 */
	private String buildAllocateFailMessage(String orderId, String errorMessage) {
		WmsOutOrders order = wmsOutOrdersService.getById(orderId);
		String orderNo = order != null && StringUtils.isNotBlank(order.getOrderNo()) ? order.getOrderNo() : orderId;
		if (StringUtils.isNotBlank(errorMessage)) {
			return "出库单[" + orderNo + "]：" + errorMessage;
		}
		List<WmsOutOrdersItems> items = wmsOutOrdersItemsService.selectByMainId(orderId);
		if (items == null || items.isEmpty()) {
			return "出库单[" + orderNo + "]：出库单明细不存在";
		}
		List<String> shortages = new ArrayList<>();
		for (WmsOutOrdersItems item : items) {
			int expected = item.getExpectedQuantity() == null ? 0 : item.getExpectedQuantity();
			int allocated = item.getAllocatedQuantity() == null ? 0 : item.getAllocatedQuantity();
			if (allocated < expected) {
				//商品名称取不到时退化为商品id
				String product = StringUtils.isNotBlank(item.getProductName()) ? item.getProductName() : item.getSkuId();
				shortages.add(product + " 需求" + expected + "，已分配" + allocated + "，缺" + (expected - allocated));
			}
		}
		if (shortages.isEmpty()) {
			return "出库单[" + orderNo + "]：明细未全部完成分配";
		}
		return "出库单[" + orderNo + "]库存不足：" + String.join("，", shortages);
	}
}

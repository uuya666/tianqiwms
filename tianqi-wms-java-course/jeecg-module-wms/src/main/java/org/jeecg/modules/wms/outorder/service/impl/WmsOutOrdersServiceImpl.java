package org.jeecg.modules.wms.outorder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;
import org.jeecg.modules.wms.inventory.service.IWmsInventoryService;
import org.jeecg.modules.wms.inventory.service.impl.WmsInventoryTransByAllocation;
import org.jeecg.modules.wms.inventory.vo.WmsInventoryTransParam;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrders;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersAllocation;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;
import org.jeecg.modules.wms.outorder.mapper.WmsOutOrdersMapper;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersAllocationService;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersItemsService;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @Description: 出库单主表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Service
public class WmsOutOrdersServiceImpl extends ServiceImpl<WmsOutOrdersMapper, WmsOutOrders> implements IWmsOutOrdersService {

	@Autowired
	private RedisUtil redisUtil;
	@Autowired
	private IWmsOutOrdersItemsService wmsOutOrdersItemsService;
	@Autowired
	private IWmsInventoryService wmsInventoryService;
	@Autowired
	private IWmsOutOrdersAllocationService outOrdersAllocationService;
	@Autowired
	private WmsInventoryTransByAllocation wmsInventoryTransByAllocation;

	@Override
	public IPage<WmsOutOrders> queryPageList(WmsOutOrders wmsOutOrders, Integer pageNo, Integer pageSize) {
		// 分页参数兜底：前端未传或传入非法值时使用默认值，避免 PageHelper 分页异常
		int current = (pageNo == null || pageNo < 1) ? 1 : pageNo;
		int size = (pageSize == null || pageSize < 1) ? 10 : pageSize;
		// 开启分页：PageHelper 会拦截紧随其后的第一条 SQL 拼上 LIMIT
		Page<WmsOutOrders> page = PageHelper.startPage(current, size);
		List<WmsOutOrders> list = baseMapper.queryList(wmsOutOrders);

		PageDTO<WmsOutOrders> pageDTO = new PageDTO<>();
		pageDTO.setRecords(list);                 // 当前页数据
		pageDTO.setTotal(page.getTotal());        // 总记录数
		pageDTO.setPages(page.getPages());        // 总页数
		pageDTO.setCurrent(page.getPageNum());    // 当前页码
		pageDTO.setSize(page.getPageSize());      // 每页记录数
		return pageDTO;
	}

	/**
	 * 根据波次ID查询出库单
	 *
	 * @param waveId
	 * @return
	 */
	@Override
	public List<WmsOutOrders> selectByWaveId(String waveId) {
		if (StringUtils.isBlank(waveId)) {
			return Collections.emptyList();
		}
		return list(new LambdaQueryWrapper<WmsOutOrders>().eq(WmsOutOrders::getWaveId, waveId));
	}

	/**
	 * 查询未分配波次的出库单
	 *
	 * @param warehouseId
	 * @return
	 */
	@Override
	public List<WmsOutOrders> selectUnassignedOrders(String warehouseId) {
		// 已分配库存(状态 ALLOCATED) 且 尚未指派波次(wave_id 为空) 的出库单
		return list(new LambdaQueryWrapper<WmsOutOrders>()
				.eq(StringUtils.isNotBlank(warehouseId), WmsOutOrders::getWarehouseId, warehouseId)
				.eq(WmsOutOrders::getStatus, WarehouseDictEnum.OUTBOUND_ALLOCATED.getCode())
				.and(w -> w.isNull(WmsOutOrders::getWaveId).or().eq(WmsOutOrders::getWaveId, "")));
	}

	/**
	 * 批量更新波次ID和拣选策略
	 *
	 * @param orderIds
	 * @param waveId
	 * @param shipmentStrategy
	 */
	@Override
	public void batchUpdateWaveId(List<String> orderIds, String waveId, String shipmentStrategy) {
		if (orderIds == null || orderIds.isEmpty()) {
			return;
		}
		LambdaUpdateWrapper<WmsOutOrders> update = new LambdaUpdateWrapper<WmsOutOrders>()
				.in(WmsOutOrders::getId, orderIds)
				.set(WmsOutOrders::getWaveId, waveId)
				.set(WmsOutOrders::getShipmentStrategy, shipmentStrategy);
		update(null, update);
	}

	/**
	 * 批量更新出库单状态为已拣选
	 *
	 * @param orderIds
	 */
	@Override
	public void updatePickStatus(List<String> orderIds) {
		if (orderIds == null || orderIds.isEmpty()) {
			return;
		}
		LambdaUpdateWrapper<WmsOutOrders> update = new LambdaUpdateWrapper<WmsOutOrders>()
				.in(WmsOutOrders::getId, orderIds)
				.set(WmsOutOrders::getStatus, WarehouseDictEnum.OUTBOUND_PICKED.getCode());
		update(null, update);
	}

	/**
	 * 新增出库单：补全默认单号和初始状态后保存主表，再保存明细
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void add(WmsOutOrders wmsOutOrders, List<WmsOutOrdersItems> wmsOutOrdersItems) {
		if (StringUtils.isBlank(wmsOutOrders.getOrderNo())) {
			wmsOutOrders.setOrderNo(generateOrderNumber());
		}
		if (StringUtils.isBlank(wmsOutOrders.getStatus())) {
			wmsOutOrders.setStatus(WarehouseDictEnum.OUTBOUND_CREATED.getCode());
		}
		//根据明细计算总商品数量、总sku种类数，保证列表展示的汇总数据准确
		fillTotals(wmsOutOrders, wmsOutOrdersItems);
		//主键由 @TableId(IdType.ASSIGN_ID) 自动生成，保存后可直接取 wmsOutOrders.getId()
		save(wmsOutOrders);
		wmsOutOrdersItemsService.saveItemsByOrderId(wmsOutOrdersItems, wmsOutOrders.getId());
	}

	/**
	 * 编辑出库单：状态和单号以数据库为准，明细按出库单id整体覆盖
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateMain(WmsOutOrders wmsOutOrders, List<WmsOutOrdersItems> wmsOutOrdersItems) {
		//1.校验出库单，状态、单号以数据库为准，禁止通过编辑接口变更
		WmsOutOrders dbOrder = getEditableOrder(wmsOutOrders.getId());
		wmsOutOrders.setStatus(dbOrder.getStatus());
		wmsOutOrders.setOrderNo(dbOrder.getOrderNo());

		//2.明细先删后插，保证编辑后的明细与提交内容一致
		wmsOutOrdersItemsService.remove(new LambdaQueryWrapper<WmsOutOrdersItems>()
				.eq(WmsOutOrdersItems::getOrderId, wmsOutOrders.getId()));
		wmsOutOrdersItemsService.saveItemsByOrderId(wmsOutOrdersItems, wmsOutOrders.getId());

		//3.根据明细重新计算总商品数量、总sku种类数
		fillTotals(wmsOutOrders, wmsOutOrdersItems);

		//4.明细处理成功后再更新主表
		if (!updateById(wmsOutOrders)) {
			throw new JeecgBootException("更新出库单失败");
		}
	}

	/**
	 * 计算并回填出库单的汇总字段：
	 * 总商品数量 = 全部明细的预期出库数量之和；
	 * 总sku种类数 = 明细中去重后的商品（sku）数量。
	 *
	 * @param wmsOutOrders 待保存的出库单
	 * @param items        出库单明细，可为空
	 */
	private void fillTotals(WmsOutOrders wmsOutOrders, List<WmsOutOrdersItems> items) {
		if (items == null || items.isEmpty()) {
			wmsOutOrders.setTotalQuantity(0);
			wmsOutOrders.setTotalSku(0);
			return;
		}
		int totalQuantity = items.stream()
				.mapToInt(item -> item.getExpectedQuantity() == null ? 0 : item.getExpectedQuantity())
				.sum();
		int totalSku = (int) items.stream()
				.map(WmsOutOrdersItems::getSkuId)
				.filter(StringUtils::isNotBlank)
				.distinct()
				.count();
		wmsOutOrders.setTotalQuantity(totalQuantity);
		wmsOutOrders.setTotalSku(totalSku);
	}

	@Override
	public void submitAudit(String id) {
		WmsOutOrders dbOrder = getEditableOrder(id);
		dbOrder.setStatus(WarehouseDictEnum.OUTBOUND_SUBMIT_AUDIT.getCode());
		if (!updateById(dbOrder)) {
			throw new JeecgBootException("审核出库单失败");
		}

	}

	@Override
	public void audit(String id,String status) {
		WmsOutOrders dbOrder = getById(id);
		List<WmsOutOrdersItems> wmsOutOrdersItems = wmsOutOrdersItemsService.selectByMainId(id);
		if(wmsOutOrdersItems==null){
			throw new JeecgBootException("出库单明细不存在");
		}
		if(!dbOrder.getStatus().equals(WarehouseDictEnum.OUTBOUND_SUBMIT_AUDIT.getCode())){
			throw new JeecgBootException("非提交审核状态不允许审核");
		}else if(status.equals(WarehouseDictEnum.OUTBOUND_REJECTED.getCode()) || status.equals(WarehouseDictEnum.OUTBOUND_APPROVED.getCode())){
			dbOrder.setStatus(status);
			if (!updateById(dbOrder)) {
				throw new JeecgBootException("审核出库单失败");
			}
		}
	}

	@Override
	public void deleteMain(String id) {
		WmsOutOrders wmsOutOrders=getById(id);
		if (wmsOutOrders != null) {
			if (isEditable(wmsOutOrders.getStatus())) {
				removeById(id);
				wmsOutOrdersItemsService.deleteByMainId(id);
			} else {
				throw new JeecgBootException("非已创建、审核失败状态出库单不允许删除");
			}
		} else {
			throw new JeecgBootException("出库单不存在");
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String allocateStock(String id) {
		if (StringUtils.isBlank(id)) {
			throw new JeecgBootException("出库单主键不能为空");
		}
		WmsOutOrders dbOrder = getById(id);
		if (dbOrder == null) {
			throw new JeecgBootException("出库单不存在");
		}
		String status = dbOrder.getStatus();
		if(!(WarehouseDictEnum.OUTBOUND_APPROVED.getCode().equals(status))
				&& !(WarehouseDictEnum.OUTBOUND_FAILED.getCode().equals(status))){
			throw new JeecgBootException("非已审核、分配失败状态出库单不允许分配库存");
		}
		//出库单必须指定仓库，否则无法确定从哪个仓库的库存中分配
		String warehouseId = dbOrder.getWarehouseId();
		if (StringUtils.isBlank(warehouseId)) {
			throw new JeecgBootException("出库单未指定仓库，不允许分配库存");
		}
		//查询出库单明细
		List<WmsOutOrdersItems> skuItems = wmsOutOrdersItemsService.selectByMainId(id);
		if (skuItems == null || skuItems.isEmpty()) {
			throw new JeecgBootException("出库单明细不存在");
		}
		//找到未分配的出库单明细(状态为创建状态为分配失败状态)
		List<WmsOutOrdersItems> unAllocatedItems = skuItems.stream()
				.filter(item -> WarehouseDictEnum.OUTBOUND_DETAIL_CREATED.getCode().equals(item.getStatus()) || WarehouseDictEnum.OUTBOUND_DETAIL_FAILED.getCode().equals(item.getStatus()))
				.collect(Collectors.toList());
		//遍历未分配的出库单明细逐个分配库存。库存不足的明细由 allocateStockToItems 标记为分配失败，
		//不中断其它明细的分配，补货后重新分配时只会处理未分配完成的明细
		for(WmsOutOrdersItems skuItem:unAllocatedItems) {
			//查询可用库存列表
			List<WmsInventory> wmsInventories = wmsInventoryService.selectAvailableBySku(warehouseId, skuItem);
			//进行库存分配
			allocateStockToItems(skuItem, wmsInventories);
		}

		//更新出库单分配状态
		return updateAllocateStatus(id);
	}

	/**
	 * 为商品分配库存
	 * @param item 需分配的出库明细
	 * @param availableStocks 可用库存明细
	 * @return  分配状态
	 */
	@Transactional(rollbackFor = Exception.class)
	public String allocateStockToItems(WmsOutOrdersItems item, List<WmsInventory> availableStocks) {

		if (availableStocks == null) {
			availableStocks = Collections.emptyList();
		}
		//遍历可用库存
		for(WmsInventory inventory:availableStocks){
			//商品计划分配数量
			Integer expectedQuantity = item.getExpectedQuantity() == null ? 0 : item.getExpectedQuantity();
			//已分配数量
			Integer allocatedQuantity = item.getAllocatedQuantity() == null ? 0 : item.getAllocatedQuantity();
			//剩余分配数量
			Integer remainingQuantity = expectedQuantity - allocatedQuantity;
			//如果分配完成，退出循环
			if(remainingQuantity<=0){
				break;
			}
			//可用库存数量
			Integer availableQuantity = inventory.getAvailableQuantity();
			if(availableQuantity == null || availableQuantity<=0){
				continue;
			}
			//本次要分配数量
			Integer allocateQuantity = Math.min(availableQuantity, remainingQuantity);

			//向库存分配表插入记录
			WmsOutOrdersAllocation wmsOutOrdersAllocation = new WmsOutOrdersAllocation();
			wmsOutOrdersAllocation.setOrderId(item.getOrderId());
			wmsOutOrdersAllocation.setOrderItemId(item.getId());
			wmsOutOrdersAllocation.setSkuId(item.getSkuId());
			wmsOutOrdersAllocation.setLocationCode(inventory.getLocationCode());
			wmsOutOrdersAllocation.setBatchNumber(inventory.getBatchNumber());
			wmsOutOrdersAllocation.setContainerCode(inventory.getContainerCode());
			wmsOutOrdersAllocation.setAllocatedQuantity(allocateQuantity);
			wmsOutOrdersAllocation.setInventoryId(inventory.getId());
			outOrdersAllocationService.save(wmsOutOrdersAllocation);

			//锁定库存
			WmsInventoryTransParam wmsInventoryTransParam = new WmsInventoryTransParam();
			wmsInventoryTransParam.setProductId(item.getSkuId());
			wmsInventoryTransParam.setExecQuantity(allocateQuantity);
			wmsInventoryTransParam.setSourceLocationCode(inventory.getLocationCode());
			wmsInventoryTransParam.setWarehouseId(inventory.getWarehouseId());
			wmsInventoryTransParam.setBatchNumber(inventory.getBatchNumber());
			wmsInventoryTransParam.setTransactionType(WarehouseDictEnum.INVENTORY_ALLOCATION.getCode());
			wmsInventoryTransParam.setOperationTime(new Date());
			wmsInventoryTransByAllocation.transfer(wmsInventoryTransParam);

			//更新出库单明细中分配数量
			wmsOutOrdersItemsService.allocateStock(item.getId(), allocateQuantity);
			//查询最新的item
			item = wmsOutOrdersItemsService.getById(item.getId());
		}
		//更新出库单明细的状态(已分配或分配失败)
		String allocateStatus = wmsOutOrdersItemsService.updateAllocateStatus(item.getId());

		return allocateStatus;
	}

	/**
	 * 分页列表查询（联表返回仓库名称、货主名称、波次号）
	 * 与 queryPageList 共用同一套查询与分页逻辑，避免两处实现出现差异
	 *
	 * @param wmsOutOrders 查询条件
	 * @param pageNo       页码
	 * @param pageSize     每页条数
	 * @return IPage<WmsOutOrders>
	 */
	@Override
	public IPage<WmsOutOrders> queryList(WmsOutOrders wmsOutOrders, int pageNo, int pageSize) {
		return queryPageList(wmsOutOrders, pageNo, pageSize);
	}

	/**
	 * 汇总明细的分配结果刷新出库单状态：
	 * 全部明细都已分配则出库单为已分配，否则为分配失败
	 *
	 * @param orderId 出库单主键
	 * @return 刷新后的出库单状态编码
	 */
	private String updateAllocateStatus(String orderId) {
		List<WmsOutOrdersItems> items = wmsOutOrdersItemsService.selectByMainId(orderId);
		String status = WarehouseDictEnum.OUTBOUND_ALLOCATED.getCode();
		if (items == null || items.isEmpty()) {
			status = WarehouseDictEnum.OUTBOUND_FAILED.getCode();
		} else {
			for (WmsOutOrdersItems item : items) {
				if (!WarehouseDictEnum.OUTBOUND_DETAIL_ALLOCATED.getCode().equals(item.getStatus())) {
					status = WarehouseDictEnum.OUTBOUND_FAILED.getCode();
					break;
				}
			}
		}
		LambdaUpdateWrapper<WmsOutOrders> update = new LambdaUpdateWrapper<WmsOutOrders>()
				.eq(WmsOutOrders::getId, orderId)
				.set(WmsOutOrders::getStatus, status);
		update(null, update);
		return status;
	}

	/**
	 * 查询允许修改的出库单，以数据库状态为准，避免前端篡改状态绕过限制
	 *
	 * @param id 出库单主键
	 * @return 数据库中的出库单
	 */
	private WmsOutOrders getEditableOrder(String id) {
		if (StringUtils.isBlank(id)) {
			throw new JeecgBootException("出库单主键不能为空");
		}
		WmsOutOrders dbOrder = getById(id);
		if (dbOrder == null) {
			throw new JeecgBootException("出库单不存在");
		}
		if (!isEditable(dbOrder.getStatus())) {
			throw new JeecgBootException("非已创建、审核失败状态出库单不允许修改");
		}
		return dbOrder;
	}

	/**
	 * 判断出库单状态是否允许修改：已创建、审核失败
	 */
	private boolean isEditable(String status) {
		return WarehouseDictEnum.OUTBOUND_CREATED.getCode().equals(status)
				|| WarehouseDictEnum.OUTBOUND_REJECTED.getCode().equals(status);
	}

	/**
	 * 生成出库单号，规则：OUT + 8位年月日 + 4位当日自增序号
	 * 序号基于 Redis 按天自增，避免并发场景下产生重复单号
	 *
	 * @return 出库单号，示例 OUT202611060001
	 */
	private String generateOrderNumber() {
		//当前8位日期，如 20261106
		String date = DateUtils.now().substring(0, 10).replace("-", "");
		//按天隔离自增序号
		String key = "wms:out_order_number" + date;
		long sequence = redisUtil.incr(key, 1);
		if (sequence == 1) {
			//首次创建时设置过期时间，多加10秒避免跨天临界点并发导致过期
			redisUtil.expire(key, 24 * 60 * 60 + 10);
		}
		return "OUT" + date + String.format("%04d", sequence);
	}
}

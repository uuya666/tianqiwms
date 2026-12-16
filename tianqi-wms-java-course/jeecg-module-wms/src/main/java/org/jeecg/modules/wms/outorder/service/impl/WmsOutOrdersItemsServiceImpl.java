package org.jeecg.modules.wms.outorder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;
import org.jeecg.modules.wms.outorder.mapper.WmsOutOrdersItemsMapper;
import org.jeecg.modules.wms.outorder.service.IWmsOutOrdersItemsService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Description: 出库单明细
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Service
public class WmsOutOrdersItemsServiceImpl extends ServiceImpl<WmsOutOrdersItemsMapper, WmsOutOrdersItems> implements IWmsOutOrdersItemsService {

	@Override
	public List<WmsOutOrdersItems> selectByMainId(String mainId) {
		return baseMapper.selectByMainId(mainId);
	}

	@Override
	public void updatePickedQuantityAndStatus(String orderItemId, Integer pickedQuantity) {
		LambdaUpdateWrapper<WmsOutOrdersItems> update = new LambdaUpdateWrapper<WmsOutOrdersItems>()
				.eq(WmsOutOrdersItems::getId, orderItemId)
				.set(WmsOutOrdersItems::getPickedQuantity, pickedQuantity)
				.set(WmsOutOrdersItems::getStatus, WarehouseDictEnum.OUTBOUND_DETAIL_PICKED.getCode());
		update(null, update);
	}

	/**
	 * 保存出库单明细，统一设置出库单id和明细初始状态
	 * 相同商品的多行明细会先合并为一行再入库
	 */
	@Override
	public void saveItemsByOrderId(List<WmsOutOrdersItems> wmsOutOrdersItems, String orderId) {
		if (wmsOutOrdersItems == null || wmsOutOrdersItems.isEmpty()) {
			return;
		}
		//1.同一商品(相同sku、相同批次)合并为一行，数量累加
		List<WmsOutOrdersItems> mergedItems = mergeSameSku(wmsOutOrdersItems);
		for (WmsOutOrdersItems item : mergedItems) {
			//2.明细整体重建，置空主键由主键策略重新生成，避免与已删除记录主键冲突
			item.setId(null);
			item.setOrderId(orderId);
			item.setStatus(WarehouseDictEnum.OUTBOUND_DETAIL_CREATED.getCode());
		}
		saveBatch(mergedItems);
	}

	/**
	 * 合并相同商品的明细行：sku相同且批次相同视为同一商品，各数量字段累加，其余字段取首次出现的值。
	 * 使用 LinkedHashMap 保留明细在表单中的原始顺序。
	 * sku为空的明细不参与合并，避免把无效数据错误合并成一行。
	 *
	 * @param items 前端提交的明细列表
	 * @return 合并后的明细列表
	 */
	private List<WmsOutOrdersItems> mergeSameSku(List<WmsOutOrdersItems> items) {
		Map<String, WmsOutOrdersItems> mergedMap = new LinkedHashMap<>();
		List<WmsOutOrdersItems> noSkuItems = new ArrayList<>();
		for (WmsOutOrdersItems item : items) {
			if (StringUtils.isBlank(item.getSkuId())) {
				noSkuItems.add(item);
				continue;
			}
			String key = item.getSkuId() + "|" + StringUtils.defaultString(item.getBatchNumber());
			WmsOutOrdersItems exist = mergedMap.get(key);
			if (exist == null) {
				mergedMap.put(key, item);
			} else {
				exist.setExpectedQuantity(sum(exist.getExpectedQuantity(), item.getExpectedQuantity()));
				exist.setAllocatedQuantity(sum(exist.getAllocatedQuantity(), item.getAllocatedQuantity()));
				exist.setPickedQuantity(sum(exist.getPickedQuantity(), item.getPickedQuantity()));
				exist.setPackedQuantity(sum(exist.getPackedQuantity(), item.getPackedQuantity()));
			}
		}
		List<WmsOutOrdersItems> result = new ArrayList<>(mergedMap.values());
		result.addAll(noSkuItems);
		return result;
	}

	/**
	 * 数量相加，null 按 0 处理
	 */
	private Integer sum(Integer first, Integer second) {
		return (first == null ? 0 : first) + (second == null ? 0 : second);
	}

	@Override
	public void deleteByMainId(String id) {
		List<WmsOutOrdersItems> wmsOutOrdersItems = selectByMainId(id);
		if (wmsOutOrdersItems != null && !wmsOutOrdersItems.isEmpty()) {
			removeBatchByIds(wmsOutOrdersItems);
		}
	}

	/**
	 * 累加出库单明细的分配数量。
	 * 使用 SQL 自增而不是先查后改，避免同一明细多次分配时数量被覆盖；
	 * 同时用 SQL 条件保证累计分配数量不会超过预期出库数量，
	 * 防止并发分配或重复调用导致超量分配。
	 */
	@Override
	public void allocateStock(String orderItemId, Integer allocateQuantity) {
		if (StringUtils.isBlank(orderItemId) || allocateQuantity == null || allocateQuantity <= 0) {
			return;
		}
		LambdaUpdateWrapper<WmsOutOrdersItems> update = new LambdaUpdateWrapper<WmsOutOrdersItems>()
				.eq(WmsOutOrdersItems::getId, orderItemId)
				.setSql("allocated_quantity = IFNULL(allocated_quantity, 0) + {0}", allocateQuantity)
				.apply("IFNULL(allocated_quantity, 0) + {0} <= IFNULL(expected_quantity, 0)", allocateQuantity);
		if (!update(null, update)) {
			throw new JeecgBootException("分配数量超过出库单明细的出库数量");
		}
	}

	/**
	 * 已分配数量达到预期出库数量为已分配，否则为分配失败
	 */
	@Override
	public String updateAllocateStatus(String orderItemId) {
		WmsOutOrdersItems item = getById(orderItemId);
		if (item == null) {
			throw new JeecgBootException("出库单明细不存在");
		}
		int expectedQuantity = item.getExpectedQuantity() == null ? 0 : item.getExpectedQuantity();
		int allocatedQuantity = item.getAllocatedQuantity() == null ? 0 : item.getAllocatedQuantity();
		String status = allocatedQuantity >= expectedQuantity
				? WarehouseDictEnum.OUTBOUND_DETAIL_ALLOCATED.getCode()
				: WarehouseDictEnum.OUTBOUND_DETAIL_FAILED.getCode();

		LambdaUpdateWrapper<WmsOutOrdersItems> update = new LambdaUpdateWrapper<WmsOutOrdersItems>()
				.eq(WmsOutOrdersItems::getId, orderItemId)
				.set(WmsOutOrdersItems::getStatus, status);
		update(null, update);
		return status;
	}

	/**
	 * 根据出库单id批量查询出库单明细
	 *
	 * @param orderIds 出库单主表id集合
	 * @return List<WmsOutOrdersItems>
	 */
	@Override
	public List<WmsOutOrdersItems> selectByOrderIds(List<String> orderIds) {
		if (orderIds == null || orderIds.isEmpty()) {
			return new ArrayList<>();
		}
		List<String> validOrderIds = orderIds.stream()
				.filter(StringUtils::isNotBlank)
				.distinct()
				.collect(Collectors.toList());
		if (validOrderIds.isEmpty()) {
			return new ArrayList<>();
		}
		return list(new LambdaQueryWrapper<WmsOutOrdersItems>()
				.in(WmsOutOrdersItems::getOrderId, validOrderIds));
	}
}

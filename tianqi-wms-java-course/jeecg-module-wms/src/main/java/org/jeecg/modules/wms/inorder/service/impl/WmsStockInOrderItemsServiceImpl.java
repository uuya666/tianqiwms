package org.jeecg.modules.wms.inorder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.ObjectUtils;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Description: 入库单明细
 * @Author: jeecg-boot
 * @Date:   2026-10-31
 * @Version: V1.0
 */
@Service
public class WmsStockInOrderItemsServiceImpl extends ServiceImpl<WmsStockInOrderItemsMapper, WmsStockInOrderItems> implements IWmsStockInOrderItemsService {
	
	@Autowired
	private WmsStockInOrderItemsMapper wmsStockInOrderItemsMapper;

	@Autowired
	private IWmsTasksRecordsService wmsTasksRecordsService;

	@Override
	public List<WmsStockInOrderItems> selectByMainId(String mainId) {
		return wmsStockInOrderItemsMapper.selectByMainId(mainId);
	}

	/**
	 * 更新收货完成状态
	 * @param stockInOrderItemId 入库单明细id
	 */
	@Override
	public void updateReceivedStatus(String stockInOrderItemId){
		//查询入库单明细
		WmsStockInOrderItems stockInOrderItemUpdate = getById(stockInOrderItemId);

		//根据入库单明细id查询任务记录表
		LambdaQueryWrapper<WmsTasksRecords> eq = new LambdaQueryWrapper<WmsTasksRecords>().eq(WmsTasksRecords::getStockInOrderItemId, stockInOrderItemId);
		List<WmsTasksRecords> wmsTasksRecordsList = wmsTasksRecordsService.list(eq);
		//使用stream流汇总wmsTasksRecordsList中的不良品数量
		int badQuantity = wmsTasksRecordsList.stream().filter(wmsTasksRecord -> wmsTasksRecord.getInventoryAttribute().equals(WarehouseDictEnum.INVENTORY_ATTRIBUTE_DEFECTIVE.getCode())).mapToInt(WmsTasksRecords::getExecQuantity).sum();
		//良品数量
		int goodQuantity = wmsTasksRecordsList.stream().filter(wmsTasksRecord -> wmsTasksRecord.getInventoryAttribute().equals(WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode())).mapToInt(WmsTasksRecords::getExecQuantity).sum();
		if(badQuantity > 0){
			stockInOrderItemUpdate.setDefectiveQuantity(badQuantity);
		}
		if(goodQuantity > 0){
			stockInOrderItemUpdate.setReceivedQuantity(goodQuantity);
		}
		//如果良品数量加不良品数量等于入库单明细采购数量则更新入库单明细状态为已完成
		if(stockInOrderItemUpdate.getExpectedQuantity().equals(stockInOrderItemUpdate.getReceivedQuantity() + stockInOrderItemUpdate.getDefectiveQuantity())){
			stockInOrderItemUpdate.setStatus(WarehouseDictEnum.INBOUND_DETAIL_RECEIVED.getCode());
		}

		updateById(stockInOrderItemUpdate);
	}

	/**
	 * 更新上架状态：查询上架任务记录计算上架总数，更新至入库单明细，
	 * 如果上架数量等于收货数量则状态为上架完成
	 * @param stockInOrderItemId 入库单明细id
	 */
	@Override
	public void updateShelvedStatus(String stockInOrderItemId) {
		//查询入库单明细
		WmsStockInOrderItems stockInOrderItem = getById(stockInOrderItemId);

		//根据入库单明细id和任务类型(上架任务)查询任务执行记录
		LambdaQueryWrapper<WmsTasksRecords> queryWrapper = new LambdaQueryWrapper<WmsTasksRecords>()
				.eq(WmsTasksRecords::getStockInOrderItemId, stockInOrderItemId)
				.eq(WmsTasksRecords::getTaskType, WarehouseDictEnum.TASK_TYPE_PUTAWAY.getCode());
		List<WmsTasksRecords> putawayRecords = wmsTasksRecordsService.list(queryWrapper);

		//汇总上架任务记录中的执行数量，得到上架总数
		int shelvedTotal = putawayRecords.stream().mapToInt(WmsTasksRecords::getExecQuantity).sum();

		//更新入库单明细的上架数量
		stockInOrderItem.setShelvedQuantity(shelvedTotal);

		//如果上架数量等于收货数量，则状态更新为上架完成
		Integer receivedQuantity = ObjectUtils.defaultIfNull(stockInOrderItem.getReceivedQuantity(), 0);
		if (shelvedTotal == receivedQuantity) {
			stockInOrderItem.setStatus(WarehouseDictEnum.INBOUND_DETAIL_PUTAWAYED.getCode());
		}

		updateById(stockInOrderItem);
	}
}

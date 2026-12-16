package org.jeecg.modules.wms.outorder.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrders;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;

import java.util.List;

/**
 * @Description: 出库单主表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
public interface IWmsOutOrdersService extends IService<WmsOutOrders> {

	/**
	 * 分页列表查询（联表返回仓库名称、货主名称、波次号）
	 *
	 * @param wmsOutOrders 查询条件
	 * @param pageNo       页码
	 * @param pageSize     每页条数
	 * @return IPage<WmsOutOrders>
	 */
	IPage<WmsOutOrders> queryPageList(WmsOutOrders wmsOutOrders, Integer pageNo, Integer pageSize);

	/**
	 * 查询指定波次下的所有出库单
	 *
	 * @param waveId 波次id
	 * @return List<WmsOutOrders>
	 */
	List<WmsOutOrders> selectByWaveId(String waveId);

	/**
	 * 查询已分配库存且尚未创建波次的出库单
	 *
	 * @param warehouseId 仓库id
	 * @return List<WmsOutOrders>
	 */
	List<WmsOutOrders> selectUnassignedOrders(String warehouseId);

	/**
	 * 批量将出库单指派到指定波次，并设置包裹策略
	 *
	 * @param orderIds          出库单id集合
	 * @param waveId            波次id
	 * @param shipmentStrategy  包裹策略
	 */
	void batchUpdateWaveId(List<String> orderIds, String waveId, String shipmentStrategy);

	/**
	 * 批量将出库单状态更新为已拣货（分拣完成）
	 *
	 * @param orderIds 出库单id集合
	 */
	void updatePickStatus(List<String> orderIds);

	/**
	 * 新增出库单，同时保存出库单明细
	 *
	 * @param wmsOutOrders      出库单主表
	 * @param wmsOutOrdersItems 出库单明细，可为空
	 */
	void add(WmsOutOrders wmsOutOrders, List<WmsOutOrdersItems> wmsOutOrdersItems);

	/**
	 * 编辑出库单，明细按出库单id整体覆盖
	 *
	 * @param wmsOutOrders      出库单主表
	 * @param wmsOutOrdersItems 出库单明细
	 */
	void updateMain(WmsOutOrders wmsOutOrders, List<WmsOutOrdersItems> wmsOutOrdersItems);

    void submitAudit(String id);

    void audit(String id, String status);

    void deleteMain(String id);

    String allocateStock(String id);

	/**
	 * 为商品分配库存
	 * @param item 需分配的出库明细
	 * @param availableStocks 可用库存明细
	 * @return  分配状态
	 */
	public String allocateStockToItems(WmsOutOrdersItems item,
									   List<WmsInventory> availableStocks);

	/**
	 * 分页列表查询（联表返回仓库名称、货主名称、波次号）
	 *
	 * @param wmsOutOrders 查询条件
	 * @param pageNo       页码
	 * @param pageSize     每页条数
	 * @return IPage<WmsOutOrders>
	 */
	IPage<WmsOutOrders> queryList(WmsOutOrders wmsOutOrders, int pageNo, int pageSize);
}

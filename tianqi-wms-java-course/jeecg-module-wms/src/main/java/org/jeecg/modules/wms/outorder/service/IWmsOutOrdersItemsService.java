package org.jeecg.modules.wms.outorder.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;

import java.util.List;

/**
 * @Description: 出库单明细
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
public interface IWmsOutOrdersItemsService extends IService<WmsOutOrdersItems> {

	/**
	 * 通过主表id查询子表数据
	 *
	 * @param mainId 主表id
	 * @return List<WmsOutOrdersItems>
	 */
	public List<WmsOutOrdersItems> selectByMainId(String mainId);

	/**
	 * 更新出库单明细的拣货数量，并将状态置为拣货完成
	 *
	 * @param orderItemId    出库单明细id
	 * @param pickedQuantity 拣货数量
	 */
	void updatePickedQuantityAndStatus(String orderItemId, Integer pickedQuantity);

	/**
	 * 保存出库单明细，统一设置出库单id和明细初始状态
	 *
	 * @param wmsOutOrdersItems 出库单明细，可为空
	 * @param orderId           出库单主表id
	 */
	void saveItemsByOrderId(List<WmsOutOrdersItems> wmsOutOrdersItems, String orderId);

    void deleteByMainId(String id);

	/**
	 * 累加出库单明细的分配数量
	 *
	 * @param orderItemId      出库单明细id
	 * @param allocateQuantity 本次分配数量
	 */
	void allocateStock(String orderItemId, Integer allocateQuantity);

	/**
	 * 根据已分配数量刷新出库单明细状态（已分配/分配失败）
	 *
	 * @param orderItemId 出库单明细id
	 * @return 刷新后的明细状态编码
	 */
	String updateAllocateStatus(String orderItemId);

    List<WmsOutOrdersItems> selectByOrderIds(List<String> orderIds);
}

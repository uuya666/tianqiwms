package org.jeecg.modules.wms.inorder.service.impl;

import org.apache.commons.lang3.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Description: 入库单主表
 * @Author: jeecg-boot
 * @Date:   2026-10-31
 * @Version: V1.0
 */
@Service
public class WmsStockInOrdersServiceImpl extends ServiceImpl<WmsStockInOrdersMapper, WmsStockInOrders> implements IWmsStockInOrdersService {

	@Autowired
	private WmsStockInOrdersMapper wmsStockInOrdersMapper;
	@Autowired
	private WmsStockInOrderItemsMapper wmsStockInOrderItemsMapper;
	@Autowired
	private IWmsStockInOrderItemsService wmsStockInOrderItemsService;

	@Autowired
	private RedisUtil redisUtil;

	/**
	 * 添加
	 * @param wmsStockInOrders
	 * @param wmsStockInOrderItemsList
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void saveMain(WmsStockInOrders wmsStockInOrders, List<WmsStockInOrderItems> wmsStockInOrderItemsList) {
		wmsStockInOrdersMapper.insert(wmsStockInOrders);
		if(wmsStockInOrderItemsList!=null && wmsStockInOrderItemsList.size()>0) {
			for(WmsStockInOrderItems entity:wmsStockInOrderItemsList) {
				//外键设置
				entity.setOrderId(wmsStockInOrders.getId());
				wmsStockInOrderItemsMapper.insert(entity);
			}
		}
	}

	/**
	 * 修改
	 * @param wmsStockInOrders
	 * @param wmsStockInOrderItemsList
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateMain(WmsStockInOrders wmsStockInOrders,List<WmsStockInOrderItems> wmsStockInOrderItemsList) {
		//1.校验入库单，状态以数据库为准，禁止通过编辑接口变更单据状态
		WmsStockInOrders dbStockInOrders = getEditableOrder(wmsStockInOrders.getId(), "修改");
		wmsStockInOrders.setStatus(dbStockInOrders.getStatus());

		//2.校验并按商品合并入库单明细，冗余字段预计总数量取合并后明细之和
		List<WmsStockInOrderItems> mergeList = mergeItemsByProduct(wmsStockInOrders.getId(), wmsStockInOrderItemsList);
		wmsStockInOrders.setTotalExpectedQuantity(sumExpectedQuantity(mergeList));

		//3.明细先删后插
		wmsStockInOrderItemsMapper.deleteByMainId(wmsStockInOrders.getId());
		if(!wmsStockInOrderItemsService.saveBatch(mergeList)){
			throw new JeecgBootException("保存入库单明细失败");
		}

		//4.校验全部通过后才更新主表，只更新一次
		if(wmsStockInOrdersMapper.updateById(wmsStockInOrders)<=0){
			throw new JeecgBootException("更新入库单失败");
		}
	}

	/**
	 * 查询允许维护（修改/删除）的入库单，以数据库中的数据为准，避免前端篡改状态绕过限制
	 *
	 * @param id 入库单主键
	 * @param operation 操作名称，用于拼装提示信息，如“修改”、“删除”
	 * @return 数据库中的入库单
	 */
	private WmsStockInOrders getEditableOrder(String id, String operation) {
		if(StringUtils.isEmpty(id)){
			throw new JeecgBootException("入库单主键不能为空");
		}
		WmsStockInOrders dbStockInOrders = wmsStockInOrdersMapper.selectById(id);
		if(dbStockInOrders == null){
			throw new JeecgBootException("入库单不存在");
		}
		//初始状态、审核失败状态可以修改
		if(!isEditable(dbStockInOrders.getStatus())){
			throw new JeecgBootException("非初始状态、审核失败状态入库单不允许" + operation);
		}
		return dbStockInOrders;
	}

	/**
	 * 校验入库单明细并按商品分组，同一商品的多行合并为一行
	 *
	 * @param orderId 入库单主表id
	 * @param itemList 前台提交的入库单明细
	 * @return 合并后的入库单明细，状态为明细初始状态
	 */
	private List<WmsStockInOrderItems> mergeItemsByProduct(String orderId, List<WmsStockInOrderItems> itemList) {
		if(itemList == null || itemList.isEmpty()){
			throw new JeecgBootException("请选择入库单明细");
		}
		for(WmsStockInOrderItems item: itemList){
			if(StringUtils.isEmpty(item.getProductId())){
				throw new JeecgBootException("入库单明细未选择商品");
			}
		}
		//对子表数据按商品分组,使用Stream流实现
		Map<String, List<WmsStockInOrderItems>> productGroup = itemList.stream()
				.collect(Collectors.groupingBy(WmsStockInOrderItems::getProductId));
		List<WmsStockInOrderItems> mergeList = new ArrayList<>(productGroup.size());
		for(List<WmsStockInOrderItems> group: productGroup.values()){
			//以分组内第一条明细为合并结果
			WmsStockInOrderItems merge = group.get(0);
			//明细的状态为初始状态
			merge.setStatus(WarehouseDictEnum.INBOUND_DETAIL_INITIAL.getCode());
			//外键：入库单主表id
			merge.setOrderId(orderId);
			//明细已由调用方按主表id整体删除重建，置空主键后由主键策略重新生成
			merge.setId(null);
			//同一商品存在多行时累加预计入库数量
			merge.setExpectedQuantity(sumExpectedQuantity(group));
			mergeList.add(merge);
		}
		return mergeList;
	}

	/**
	 * 汇总明细的预计入库数量，只有一行时即为其自身数量
	 *
	 * @param itemList 入库单明细
	 * @return 预计入库数量合计
	 */
	private int sumExpectedQuantity(List<WmsStockInOrderItems> itemList) {
		return itemList.stream().mapToInt(item -> nullToZero(item.getExpectedQuantity())).sum();
	}

	/**
	 * 判断入库单状态是否允许修改/删除：初始状态、审核失败状态
	 *
	 * @param status 入库单状态
	 * @return true-允许
	 */
	private boolean isEditable(String status) {
		return WarehouseDictEnum.INBOUND_INITIAL.getCode().equals(status)
				|| WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(status);
	}

	/**
	 * 数量为空时按0处理，避免自动拆箱空指针
	 *
	 * @param quantity 数量
	 * @return 数量，null时返回0
	 */
	private int nullToZero(Integer quantity) {
		return quantity == null ? 0 : quantity;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delMain(String id) {
		//只有初始状态、审核失败状态的入库单才允许删除
		getEditableOrder(id, "删除");
		wmsStockInOrderItemsMapper.deleteByMainId(id);
		wmsStockInOrdersMapper.deleteById(id);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delBatchMain(Collection<? extends Serializable> idList) {
		for(Serializable id:idList) {
			//只有初始状态、审核失败状态的入库单才允许删除
			WmsStockInOrders wmsStockInOrders = wmsStockInOrdersMapper.selectById(id.toString());
			if (wmsStockInOrders == null) {
				throw new JeecgBootException("入库单不存在");
			}
			if(!isEditable(wmsStockInOrders.getStatus())){
				throw new JeecgBootException("入库单[" + wmsStockInOrders.getOrderNumber() + "]非初始状态、审核失败状态，不允许删除");
			}
			wmsStockInOrderItemsMapper.deleteByMainId(id.toString());
			wmsStockInOrdersMapper.deleteById(id);
		}
	}

	@Override
	public void add(WmsStockInOrders wmsStockInOrders) {
		//生成入库单号
		String orderNumber = generateOrderNumber();
		wmsStockInOrders.setOrderNumber(orderNumber);
		//默认状态为初始状态
		wmsStockInOrders.setStatus(WarehouseDictEnum.INBOUND_INITIAL.getCode());
		wmsStockInOrdersMapper.insert(wmsStockInOrders);
	}

	@Override
	public void submitAudit(String id) {
		//校验参数是否为空
		if (StringUtils.isEmpty( id)) {
			throw new JeecgBootException("参数为空");
		}
		WmsStockInOrders wmsStockInOrders = wmsStockInOrdersMapper.selectById(id);
		if (wmsStockInOrders == null) {
			throw new JeecgBootException("入库单不存在");
		}
		if (!isEditable(wmsStockInOrders.getStatus())) {
			throw new JeecgBootException("非初始状态、审核失败状态入库单不允许审核");
		}
		wmsStockInOrders.setStatus(WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode());
		wmsStockInOrdersMapper.updateById(wmsStockInOrders);
	}

	@Override
	public void audit(String id, String auditStatus) {
		//校验参数是否为空
		if (StringUtils.isEmpty(id) || StringUtils.isEmpty(auditStatus)) {
			throw new JeecgBootException("参数为空");
		}
		//审核结果只允许：审核通过 或 审核不通过
		if(!WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(auditStatus)
				&& !WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(auditStatus)){
			throw new JeecgBootException("非法的审核结果");
		}
		WmsStockInOrders wmsStockInOrders = wmsStockInOrdersMapper.selectById(id);
		if (wmsStockInOrders == null) {
			throw new JeecgBootException("入库单不存在");
		}
		//只有提交审核状态的入库单才允许审核
		if(!WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode().equals(wmsStockInOrders.getStatus())){
			throw new JeecgBootException("非提交审核状态入库单不允许审核");
		}
		//根据审核结果更新主表状态：通过->APPROVED，不通过->REJECTED
		wmsStockInOrders.setStatus(auditStatus);
		wmsStockInOrdersMapper.updateById(wmsStockInOrders);
	}

	private String generateOrderNumber() {
		//当前8位时间戳(年月日), DateUtils.now()结果示例2001-11-11
		String time = DateUtils.now().substring(0, 10).replace("-", "");
		//key
		String key = "wms:asn_number"+time;
		long incr = redisUtil.incr(key, 1);
		if(incr == 1){
			//设置过期时间，设置24小时+10秒的目的是避免并发产生订单号重复
			redisUtil.expire(key, 24*60*60+10);
		}
		//将incr组成4位字符串
		String incrStr = String.format("%04d", incr);
		String orderNumber = "ASN"+time+incrStr;

		return orderNumber;
	}

	/**
	 * 更新收货完成状态
	 * @param stockInOrderId 入库单id
	 */
	public String updateReceivedStatus(String stockInOrderId){
		WmsStockInOrders stockInOrdersUpdate = getById(stockInOrderId);
		if(stockInOrdersUpdate==null) {
			//异常
			throw new JeecgBootException("入库单不存在");
		}
		//当前状态只有是收货中或审核通过时方可更新收货状态
		if(!(WarehouseDictEnum.INBOUND_RECEIVING.getCode().equals(stockInOrdersUpdate.getStatus())
				|| WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(stockInOrdersUpdate.getStatus()))){
			throw new JeecgBootException("非收货中、审核通过状态入库单不允许更新收货状态");
		}
		//根据入库单id查询所有入库单明细的完成数量总和
		List<WmsStockInOrderItems> stockInOrderItems = wmsStockInOrderItemsService.selectByMainId(stockInOrderId);
		//使用stream流汇总stockInOrderItems中完成收货数量总和
		int totalCompletedQuantity = stockInOrderItems.stream().mapToInt(item -> nullToZero(item.getReceivedQuantity())).sum();
		//不良品数量
		int totalBadQuantity = stockInOrderItems.stream().mapToInt(item -> nullToZero(item.getDefectiveQuantity())).sum();
		// 如果stockInOrderItems中存在一个未收货完成则最终状态为未收货完成，否则为收货完成
		boolean b1 = stockInOrderItems.stream().anyMatch(stockInOrderItem -> !stockInOrderItem.getStatus().equals(WarehouseDictEnum.INBOUND_DETAIL_RECEIVED.getCode()));
		//新状态
		String status = b1 ? WarehouseDictEnum.INBOUND_RECEIVING.getCode() : WarehouseDictEnum.INBOUND_RECEIVED.getCode();
		//更新收货总量
		stockInOrdersUpdate.setTotalReceivedQuantity(totalCompletedQuantity);
		//更新不良品数量
		stockInOrdersUpdate.setTotalDefectiveQuantity(totalBadQuantity);
		stockInOrdersUpdate.setStatus(status);
		updateById(stockInOrdersUpdate);
		return status;
	}

}

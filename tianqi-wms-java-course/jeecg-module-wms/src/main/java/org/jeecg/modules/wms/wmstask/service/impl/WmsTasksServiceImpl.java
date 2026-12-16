package org.jeecg.modules.wms.wmstask.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.jeecg.modules.wms.inventory.service.impl.WmsInventoryTransByPutway;
import org.jeecg.modules.wms.inventory.service.impl.WmsInventoryTransServiceImpl;
import org.jeecg.modules.wms.inventory.vo.WmsInventoryTransParam;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksMapper;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Service
public class WmsTasksServiceImpl extends ServiceImpl<WmsTasksMapper, WmsTasks> implements IWmsTasksService {
    @Autowired
    private IWmsStockInOrdersService stockInOrdersService;

    @Autowired
    private IWmsStockInOrderItemsService stockInOrderItemsService;

    @Autowired
    private IWmsTasksRecordsService wmsTasksRecordsService;

    @Autowired
    private IWmsStorageLocationsService storageLocationsService;

    @Autowired
    private WmsInventoryTransServiceImpl wmsInventoryTransService;

    @Autowired
    private WmsInventoryTransByPutway wmsInventoryTransByPutway;


    @Autowired
    private RedisUtil redisUtil;


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createReceiveTask(String inOrderId, String operator) {
        //查询入库单信息
        WmsStockInOrders stockInOrders = stockInOrdersService.getById(inOrderId);
        //仓库
        String warehouseId = stockInOrders.getWarehouseId();
        //入库单状态
        String status = stockInOrders.getStatus();
        //入库单状态非审核通过时不允许创建收货任务
        if(!WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(status)){
            throw new JeecgBootException("入库单审核通过方可创建收货任务");
        }
        //校验目标仓库下是否存在启用的储位，否则收货时无法选择储位编码
        long activeLocationCount = storageLocationsService.count(new LambdaQueryWrapper<WmsStorageLocations>()
                .eq(WmsStorageLocations::getWarehouseId, warehouseId)
                .eq(WmsStorageLocations::getStatus, WarehouseDictEnum.STATUS_ACTIVE.getCode()));
        if (activeLocationCount <= 0) {
            throw new JeecgBootException("目标仓库尚未配置启用的储位，请先在储位管理中维护储位后再创建收货任务");
        }
        //根据入库单id查询入库单明细列表
        List<WmsStockInOrderItems> stockInOrderItems = stockInOrderItemsService.selectByMainId(inOrderId);

        //根据入库明细列表创建收货任务
        for (WmsStockInOrderItems stockInOrderItem : stockInOrderItems) {
            //创建收货任务
            WmsTasks wmsTasks = new WmsTasks();
            //任务类型,收货任务
            wmsTasks.setTaskType(WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode());
            //任务状态，已创建
            wmsTasks.setTaskStatus(WarehouseDictEnum.TASK_STATUS_CREATED.getCode());
            //任务创建时间
            wmsTasks.setCreateTime(new Date());
            //任务号
            wmsTasks.setTaskNumber(generateTaskCode());
            //目的仓库
            wmsTasks.setTargetWarehouseId(warehouseId);
            //入库单id
            wmsTasks.setStockInOrderId(stockInOrderItem.getOrderId());
            //入库单明细id
            wmsTasks.setStockInOrderItemId(stockInOrderItem.getId());
            //商品id
            wmsTasks.setProductId(stockInOrderItem.getProductId());
            //商品采购数量
            wmsTasks.setQuantity(stockInOrderItem.getExpectedQuantity());
            //完成数量为0
            wmsTasks.setCompletedQuantity(0);
            //执行人
            wmsTasks.setOperator(operator);
            //创建任务
            save(wmsTasks);

        }
        //更新入库单状态为收货中
        WmsStockInOrders stockInOrdersUpdate = new WmsStockInOrders();
        stockInOrdersUpdate.setId(inOrderId);//入库单id
        stockInOrdersUpdate.setStatus(WarehouseDictEnum.INBOUND_RECEIVING.getCode());//收货中
        boolean b = stockInOrdersService.updateById(stockInOrdersUpdate);
        if(!b){
            throw new JeecgBootException("创建收货任务过程中更新入库单状态失败");
        }

        //根据入库单id更新入库单明细状态为收货中
        boolean update = stockInOrderItemsService.update(null,
                new LambdaUpdateWrapper<WmsStockInOrderItems>().eq(WmsStockInOrderItems::getOrderId, inOrderId)
                        .set(WmsStockInOrderItems::getStatus, WarehouseDictEnum.INBOUND_DETAIL_RECEIVING.getCode()));
        if(!update){
            throw new JeecgBootException("创建收货任务过程中更新入库单明细状态失败");
        }

    }
    @Override
    public IPage<WmsTasks> queryPageList(WmsTasks wmsTasks, Integer pageNo, Integer pageSize) {
        // 开启分页：PageHelper 会拦截紧随其后的第一条 SQL 拼上 LIMIT
        Page<WmsTasks> page = PageHelper.startPage(pageNo, pageSize);
        List<WmsTasks> list = baseMapper.queryList(wmsTasks);

        PageDTO<WmsTasks> pageDTO = new PageDTO<>();
        pageDTO.setRecords(list);                 // 当前页数据
        pageDTO.setTotal(page.getTotal());        // 总记录数
        pageDTO.setPages(page.getPages());        // 总页数
        pageDTO.setCurrent(page.getPageNum());    // 当前页码
        pageDTO.setSize(page.getPageSize());      // 每页记录数
        return pageDTO;
    }

    /**
     * 执行收货任务
     * @param wmsTasksRecords
     */

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void receive(WmsTasksRecords wmsTasksRecords) {
        //执行收货任务 向任务表更新收货数量，如果收货完成更新状态为收货完成，记录收货记录
        WmsTasks wmsTasks = execute(wmsTasksRecords);

     //更新入库单明细中的收货数量及不良品数量，当良品数量加不良品数量等采购数量，更新状态为收货完成
        stockInOrderItemsService.updateReceivedStatus(wmsTasks.getStockInOrderItemId());
        //更新入库单状态为收货完成或收货中
        String inOrderStatus = stockInOrdersService.updateReceivedStatus(wmsTasks.getStockInOrderId());

        //如果入库单收货完成则创建上架任务,根据收货记录创建上架任务
        if (WarehouseDictEnum.INBOUND_RECEIVED.getCode().equals(inOrderStatus)) {
            createPutawayTask(wmsTasks.getStockInOrderId());
        }

        //库存属性
        String inventoryAttribute = wmsTasksRecords.getInventoryAttribute();
        //向库存表中添加库存记录
//        wmsInventoryService.createInventoryByReceive(wmsTasksRecords);
        WmsInventoryTransParam inventoryTransParam = new WmsInventoryTransParam();
        inventoryTransParam.setProductId(wmsTasksRecords.getProductId());
        inventoryTransParam.setExecQuantity(wmsTasksRecords.getExecQuantity());
        inventoryTransParam.setWarehouseId(wmsTasksRecords.getTargetWarehouseId());
        inventoryTransParam.setTargetLocationCode(wmsTasksRecords.getTargetLocationCode());
        inventoryTransParam.setBatchNumber(wmsTasksRecords.getBatchNumber());
        inventoryTransParam.setExpiryDate(wmsTasksRecords.getExpiryDate());
        inventoryTransParam.setTransactionType(WarehouseDictEnum.INVENTORY_RECEIVING.getCode());
        //保质期到期日
        inventoryTransParam.setExpiryDate(wmsTasksRecords.getExpiryDate());
        //入库时间
        inventoryTransParam.setOperationTime(wmsTasksRecords.getOperationTime());
        //库存属性为良品则可售
        if(WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode().equals(inventoryAttribute)){
            inventoryTransParam.setIsSellable("1");
        }else{
            inventoryTransParam.setIsSellable("0");
        }
        wmsInventoryTransService.transfer(inventoryTransParam);
    }

    /**
     * 执行任务
     * @param wmsTasksRecords
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    public WmsTasks execute(WmsTasksRecords wmsTasksRecords) {
        //任务id
        String taskId = wmsTasksRecords.getTaskId();
        //查询任务信息
        WmsTasks wmsTasks = getById(taskId);
        //计划数量
        Integer quantity = wmsTasks.getQuantity();
        //收货数量
        Integer execQuantity = wmsTasksRecords.getExecQuantity();

        //已完成数量
        Integer completedQuantity = ObjectUtils.defaultIfNull(wmsTasks.getCompletedQuantity(), 0);

        //如果已完成数量+执行数量大于计划数量则不能执行
        if(completedQuantity + execQuantity > quantity){
            throw new JeecgBootException("执行数量不能大于计划数量!");
        }

        /**
         * 1.在任务表增加完成收货数量
         * 2.添加任务执行记录
         * 3.更新任务状态，如果完成数量等于计划数量则任务状态更新为完成
         */

        //1.在任务表增加完成收货数量
        //sql update wms_tasks  set completed_quantity=completed_quantity+? where id=? and completed_quantity<=quantity-?
        LambdaUpdateWrapper<WmsTasks> le = new LambdaUpdateWrapper<WmsTasks>().setSql("completed_quantity=completed_quantity+" + execQuantity)
                .eq(WmsTasks::getId, wmsTasksRecords.getTaskId())
                .le(WmsTasks::getCompletedQuantity, quantity - execQuantity);
        boolean update = update(null, le);
        if(!update){
            throw new JeecgBootException("执行数量不能大于计划数量!");
        }

        //2.添加任务执行记录
        //目标仓库id
        wmsTasksRecords.setTargetWarehouseId(wmsTasks.getTargetWarehouseId());
        //波次id
        wmsTasksRecords.setWaveOrderId(wmsTasks.getWaveOrderId());
        //波次明细id
        wmsTasksRecords.setWaveSkuSummaryId(wmsTasks.getWaveSkuSummaryId());
        //入库单id
        wmsTasksRecords.setStockInOrderId(wmsTasks.getStockInOrderId());
        //入库单明细id
        wmsTasksRecords.setStockInOrderItemId(wmsTasks.getStockInOrderItemId());
        //任务id
        wmsTasksRecords.setTaskId(wmsTasks.getId());
        //商品 id
        wmsTasksRecords.setProductId(wmsTasks.getProductId());
        //任务编码
        wmsTasksRecords.setTaskNumber(wmsTasks.getTaskNumber());
        //任务类型
        wmsTasksRecords.setTaskType(wmsTasks.getTaskType());
        //执行时间
        wmsTasksRecords.setOperationTime(new Date());
        //执行人
        //获取当前用户
        LoginUser sysUser = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        String userId = sysUser.getId();
        wmsTasksRecords.setOperator(userId);
        boolean save = wmsTasksRecordsService.save(wmsTasksRecords);
        if(!save){
            throw new JeecgBootException("添加任务执行记录失败!");
        }


        //更新任务状态，如果完成数量等于计划数量则任务状态更新为完成
        wmsTasks = getById(taskId);
        //完成数量
        completedQuantity = wmsTasks.getCompletedQuantity();
        //更新任务为已完成
        if(completedQuantity==wmsTasks.getQuantity()) {
            wmsTasks.setTaskStatus(WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode());
            boolean b = updateById(wmsTasks);
            if(!b){
                throw new JeecgBootException("更新任务状态失败!");
            }
        }

        return wmsTasks;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void putaway(WmsTasksRecords wmsTasksRecords) {
        //执行上架任务，更新任务完成数量和状态
        WmsTasks wmsTasks = execute(wmsTasksRecords);

        //查询上架任务记录，计算上架总数并更新至入库单明细，如果上架数量等于收货数量则状态为上架完成
        stockInOrderItemsService.updateShelvedStatus(wmsTasks.getStockInOrderItemId());

        //库存属性
        String inventoryAttribute = wmsTasksRecords.getInventoryAttribute();
        //是否可售：良品可售，不良品不可售
        String isSellable = WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode().equals(inventoryAttribute) ? "1" : "0";

        //存储库存变更：1.原储位减库存 2.新储位加库存
        WmsInventoryTransParam putawayTransParam = new WmsInventoryTransParam();
        putawayTransParam.setProductId(wmsTasksRecords.getProductId());
        putawayTransParam.setSourceLocationCode(wmsTasksRecords.getSourceLocationCode());
        putawayTransParam.setTargetLocationCode(wmsTasksRecords.getTargetLocationCode());
        putawayTransParam.setExecQuantity(wmsTasksRecords.getExecQuantity());
        putawayTransParam.setBatchNumber(wmsTasksRecords.getBatchNumber());
        putawayTransParam.setWarehouseId(wmsTasksRecords.getTargetWarehouseId());
        putawayTransParam.setExpiryDate(wmsTasksRecords.getExpiryDate());
        putawayTransParam.setTransactionType(WarehouseDictEnum.INVENTORY_PUTAWAY.getCode());
        putawayTransParam.setOperationTime(wmsTasksRecords.getOperationTime());
        putawayTransParam.setIsSellable(isSellable);
        wmsInventoryTransByPutway.transfer(putawayTransParam);
    }

    /**
     * 根据收货记录创建上架任务
     * 入库单收货完成后，按良品收货记录逐条生成上架任务，来源储位为收货时摆放的储位
     * @param inOrderId 入库单id
     */
    private void createPutawayTask(String inOrderId) {
        //查询该入库单的收货任务执行记录(良品)
        List<WmsTasksRecords> receiveRecords = wmsTasksRecordsService.list(new LambdaQueryWrapper<WmsTasksRecords>()
                .eq(WmsTasksRecords::getStockInOrderId, inOrderId)
                .eq(WmsTasksRecords::getTaskType, WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode())
                .eq(WmsTasksRecords::getInventoryAttribute, WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode()));
        //根据收货记录创建上架任务
        for (WmsTasksRecords receiveRecord : receiveRecords) {
            WmsTasks putawayTask = new WmsTasks();
            //任务类型，上架任务
            putawayTask.setTaskType(WarehouseDictEnum.TASK_TYPE_PUTAWAY.getCode());
            //任务状态，已创建
            putawayTask.setTaskStatus(WarehouseDictEnum.TASK_STATUS_CREATED.getCode());
            //任务创建时间
            putawayTask.setCreateTime(new Date());
            //任务号
            putawayTask.setTaskNumber(generateTaskCode());
            //目的仓库
            putawayTask.setTargetWarehouseId(receiveRecord.getTargetWarehouseId());
            //入库单id
            putawayTask.setStockInOrderId(receiveRecord.getStockInOrderId());
            //入库单明细id
            putawayTask.setStockInOrderItemId(receiveRecord.getStockInOrderItemId());
            //商品id
            putawayTask.setProductId(receiveRecord.getProductId());
            //上架数量为良品收货数量
            putawayTask.setQuantity(receiveRecord.getExecQuantity());
            //完成数量为0
            putawayTask.setCompletedQuantity(0);
            //上架来源储位为收货时摆放的储位
            putawayTask.setSourceLocationCode(receiveRecord.getTargetLocationCode());
            //批次号、保质期
            putawayTask.setBatchNumber(receiveRecord.getBatchNumber());
            putawayTask.setExpiryDate(receiveRecord.getExpiryDate());
            //执行人
            putawayTask.setOperator(receiveRecord.getOperator());
            //创建上架任务
            save(putawayTask);
        }
    }

    /**
     * 生成任务编号
     * 规则: TSK+年月日+5位序号，序号使用redis自增序号实现
     */
    public String generateTaskCode() {
        //参考上边的代码实现
        String time = DateUtils.now().substring(0, 10).replace("-", "");
        String key = "tsk_number"+time;
        long incr = redisUtil.incr(key, 1);
        if(incr == 1){
            //设置过期时间，设置24小时+10秒的目的是避免并发产生订单号重复
            redisUtil.expire(key, 24*60*60+10);
        }
        //将incr组成4位字符串
        String incrStr = String.format("%05d", incr);
        String taskNumber = "TSK"+time+incrStr;

        return taskNumber;
    }
}

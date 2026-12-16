package org.jeecg.modules.wms.wmstask.service;

import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
public interface IWmsTasksService extends IService<WmsTasks> {

    void createReceiveTask(String orderId, String operator);

    /**
     * 联表分页查询任务列表（附带商品名称、货主名称、入库单号）
     */
    IPage<WmsTasks> queryPageList(WmsTasks wmsTasks, Integer pageNo, Integer pageSize);

    void receive(WmsTasksRecords wmsTasksRecords);
    /**
     * 执行任务
     */
    public WmsTasks execute(WmsTasksRecords wmsTasksRecords);

    void putaway(WmsTasksRecords wmsTasksRecords);

    String generateTaskCode();
}

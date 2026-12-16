/**
 * @author Mr.M
 * @version 1.0
 * @description 首页大屏接口实现类
 * @date 2025/8/13 19:03
 */
package org.jeecg.modules.wms.analysis.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.util.DateUtils;
import org.jeecg.modules.wms.analysis.mapper.BigscreenMapper;
import org.jeecg.modules.wms.analysis.service.BigscreenService;
import org.jeecg.modules.wms.analysis.vo.InventoryWarning;
import org.jeecg.modules.wms.analysis.vo.RankData;
import org.jeecg.modules.wms.analysis.vo.TodoTask;
import org.jeecg.modules.wms.analysis.vo.TrendData;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Mr.M
 * @version 1.0
 * @description 首页大屏接口实现类
 * @date 2025/8/13 19:03
 */

@Service
@Slf4j
public class BigscreenServiceImpl implements BigscreenService {

    /** 排行榜展示前5名 */
    private static final int RANK_LIMIT = 5;

    /** 库存预警展示条数 */
    private static final int WARNING_LIMIT = 20;

    /** 临期预警天数：距离到期不足该天数的库存视为临期 */
    private static final int WARNING_DAYS = 30;

    /** 预警类型：已过期 */
    private static final String WARNING_TYPE_EXPIRED = "EXPIRED";

    /** 预警类型：临期 */
    private static final String WARNING_TYPE_EXPIRING = "EXPIRING";

    @Autowired
    private BigscreenMapper bigscreenMapper;

    @Override
    @Cacheable(value = "sys:cache:bigscreen:todotasklist", key = "#warehouseId == null ? 'ALL' : #warehouseId", cacheManager = "cacheManager30Minutes")
    public List<TodoTask> findTodoTaskList(String warehouseId) {
        //所有待收货任务数量
        int totalReceivingTaskCount = 0;
        //所以待上架任务数量
        int totalPutawayTaskCount = 0;
        //所有待拣货任务数量
        int totalPickingTaskCount = 0;

        //已完成收货任务数量
        int completedReceivingTaskCount = 0;
        //已完成上架任务数量
        int completedPutawayTaskCount = 0;
        //已完成拣货任务数量
        int completedPickingTaskCount = 0;

        //当前时间(年-月-日)
        String date = DateUtils.formatDate(new Date(), "yyyy-MM-dd");
        WmsTasks wmsTasks = new WmsTasks();
        //wmsTasks.setCreateTimeString( date);
        //仓库id
        wmsTasks.setTargetWarehouseId(warehouseId);
        List<WmsTasks> allTodoTaskList = bigscreenMapper.countTaskList(wmsTasks);
        for (WmsTasks task : allTodoTaskList) {
            switch (task.getTaskType()) {
                case "RECEIVING_TASK":
                    totalReceivingTaskCount = task.getTaskCount();
                    break;
                case "PUTAWAY_TASK":
                    totalPutawayTaskCount = task.getTaskCount();
                    break;
                case "PICKING_TASK":
                    totalPickingTaskCount = task.getTaskCount();
                    break;
                default:
                    break;
            }
        }


        wmsTasks.setTaskStatus(WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode());
        //统计已完成的任务
        List<WmsTasks> completedTodoTaskList = bigscreenMapper.countTaskList(wmsTasks);
        for (WmsTasks task : completedTodoTaskList) {
            switch (task.getTaskType()) {
                case "RECEIVING_TASK":
                    completedReceivingTaskCount = task.getTaskCount();
                    break;
                case "PUTAWAY_TASK":
                    completedPutawayTaskCount = task.getTaskCount();
                    break;
                case "PICKING_TASK":
                    completedPickingTaskCount = task.getTaskCount();
                    break;
                default:
                    break;
            }
        }


        //待收货任务数量
        int todoReceivingTaskCount = totalReceivingTaskCount - completedReceivingTaskCount;
        //待上架任务数量
        int todoPutawayTaskCount = totalPutawayTaskCount - completedPutawayTaskCount;
        //待拣货任务数量
        int todoPickingTaskCount = totalPickingTaskCount - completedPickingTaskCount;

        //待发数量：统计已创建、已打包的包裹数
        int todoShipmentCount = bigscreenMapper.countShipmentByStatus(warehouseId,
                Arrays.asList(WarehouseDictEnum.PACKAGE_STATUS_CREATED.getCode(),
                        WarehouseDictEnum.PACKAGE_STATUS_PACKED.getCode()));
        //已发数量：统计已发货的包裹数
        int shippedShipmentCount = bigscreenMapper.countShipmentByStatus(warehouseId,
                Collections.singletonList(WarehouseDictEnum.PACKAGE_STATUS_SHIPPED.getCode()));

        /**
         * 参考下边的静态数据构建List<TodoTask>
         *     new TodoTask("待收货任务","visit-count|svg",10,5,"当天"),
         *                new TodoTask("待上架任务","total-sales|svg",10,5,"当天"),
         *                new TodoTask("待审核任务","download-count|svg",10,5,"当天")
         */

        List<TodoTask> todoTaskList = new ArrayList<>();
        todoTaskList.add(new TodoTask("待收货任务", "visit-count|svg", todoReceivingTaskCount, completedReceivingTaskCount, "当天"));
        todoTaskList.add(new TodoTask("待上架任务", "total-sales|svg", todoPutawayTaskCount, completedPutawayTaskCount, "当天"));
        todoTaskList.add(new TodoTask("待拣货任务", "download-count|svg", todoPickingTaskCount, completedPickingTaskCount, "当天"));
        todoTaskList.add(new TodoTask("待发货数", "transaction|svg", todoShipmentCount, shippedShipmentCount, "当天"));

        return todoTaskList;
    }

    @Override
    @Cacheable(value = "sys:cache:bigscreen:inordertrend", key = "#warehouseId == null ? 'ALL' : #warehouseId", cacheManager = "cacheManager30Minutes")
    public List<TrendData> findInOrderTrend(String warehouseId) {
        //当前年份
        int year = LocalDate.now().getYear();
        List<TrendData> dbDataList = bigscreenMapper.countInOrderByMonth(warehouseId, year);
        return fillMonthlyData(dbDataList);
    }

    @Override
    @Cacheable(value = "sys:cache:bigscreen:outordertrend", key = "#warehouseId == null ? 'ALL' : #warehouseId", cacheManager = "cacheManager30Minutes")
    public List<TrendData> findOutOrderTrend(String warehouseId) {
        //当前年份
        int year = LocalDate.now().getYear();
        List<TrendData> dbDataList = bigscreenMapper.countOutOrderByMonth(warehouseId, year);
        return fillMonthlyData(dbDataList);
    }

    @Override
    @Cacheable(value = "sys:cache:bigscreen:owneroutrank", key = "#warehouseId == null ? 'ALL' : #warehouseId", cacheManager = "cacheManager30Minutes")
    public List<RankData> findOwnerOutRank(String warehouseId) {
        return bigscreenMapper.selectOwnerOutRank(warehouseId, RANK_LIMIT);
    }

    @Override
    @Cacheable(value = "sys:cache:bigscreen:inventorywarning", key = "#warehouseId == null ? 'ALL' : #warehouseId", cacheManager = "cacheManager30Minutes")
    public List<InventoryWarning> findInventoryWarning(String warehouseId) {
        List<InventoryWarning> warningList = bigscreenMapper.selectInventoryWarning(warehouseId, WARNING_DAYS, WARNING_LIMIT);
        if (warningList == null) {
            return Collections.emptyList();
        }
        // 根据剩余天数标记预警类型：负数表示已过期
        for (InventoryWarning warning : warningList) {
            Integer daysToExpiry = warning.getDaysToExpiry();
            boolean expired = daysToExpiry != null && daysToExpiry < 0;
            warning.setWarningType(expired ? WARNING_TYPE_EXPIRED : WARNING_TYPE_EXPIRING);
        }
        return warningList;
    }

    /**
     * 将数据库中按月分组统计的数据补全为1-12月，没有统计到数量的月份补0
     *
     * @param dbDataList 数据库中按月统计的结果
     * @return 1-12月完整的趋势数据
     */
    private List<TrendData> fillMonthlyData(List<TrendData> dbDataList) {
        Map<String, Integer> monthCountMap = new HashMap<>();
        if (dbDataList != null) {
            for (TrendData trendData : dbDataList) {
                monthCountMap.put(trendData.getName(), trendData.getValue());
            }
        }
        List<TrendData> result = new ArrayList<>(12);
        for (int month = 1; month <= 12; month++) {
            String monthName = month + "月";
            result.add(new TrendData(monthName, monthCountMap.getOrDefault(monthName, 0)));
        }
        return result;
    }

}

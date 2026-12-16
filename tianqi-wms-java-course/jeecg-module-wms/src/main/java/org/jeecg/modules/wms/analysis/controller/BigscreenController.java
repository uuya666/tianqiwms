package org.jeecg.modules.wms.analysis.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.wms.analysis.service.BigscreenService;
import org.jeecg.modules.wms.analysis.vo.InventoryWarning;
import org.jeecg.modules.wms.analysis.vo.RankData;
import org.jeecg.modules.wms.analysis.vo.TodoTask;
import org.jeecg.modules.wms.analysis.vo.TrendData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
* @Description: 首页大屏接口
* @Author: jeecg-boot
* @Date:   2025-04-23
* @Version: V1.0
*/
@Tag(name="首页大屏接口")
@RestController
@RequestMapping("/bigscreen")
@Slf4j
public class BigscreenController {
    @Autowired
    private BigscreenService bigscreenService;

    @Operation(summary = "待办任务列表")
    @GetMapping(value = "/todo-tasks")
    public Result<List<TodoTask>> todoTaskList(HttpServletRequest request) {
        //当前仓库 id
        String warehouseId = request.getHeader("X-Warehouse-Id");
        //制造一组数据存入List<TodoTask>
//       List<TodoTask> todoTaskList = Arrays.asList(
//               new TodoTask("待收货任务","visit-count|svg",10,5,"当天"),
//               new TodoTask("待上架任务","total-sales|svg",10,5,"当天"),
//               new TodoTask("待审核任务","download-count|svg",10,5,"当天")
//       );
        List<TodoTask> todoTaskList = bigscreenService.findTodoTaskList(warehouseId);

        return Result.OK(todoTaskList);
    }

    @Operation(summary = "入库趋势")
    @GetMapping(value = "/in-order-trend")
    public Result<List<TrendData>> inOrderTrend(HttpServletRequest request) {
        //当前仓库 id
        String warehouseId = request.getHeader("X-Warehouse-Id");
        return Result.OK(bigscreenService.findInOrderTrend(warehouseId));
    }

    @Operation(summary = "出库趋势")
    @GetMapping(value = "/out-order-trend")
    public Result<List<TrendData>> outOrderTrend(HttpServletRequest request) {
        //当前仓库 id
        String warehouseId = request.getHeader("X-Warehouse-Id");
        return Result.OK(bigscreenService.findOutOrderTrend(warehouseId));
    }

    @Operation(summary = "货主出库排行")
    @GetMapping(value = "/owner-out-rank")
    public Result<List<RankData>> ownerOutRank(HttpServletRequest request) {
        //当前仓库 id
        String warehouseId = request.getHeader("X-Warehouse-Id");
        return Result.OK(bigscreenService.findOwnerOutRank(warehouseId));
    }

    @Operation(summary = "库存预警列表")
    @GetMapping(value = "/inventory-warnings")
    public Result<List<InventoryWarning>> inventoryWarnings(HttpServletRequest request) {
        //当前仓库 id
        String warehouseId = request.getHeader("X-Warehouse-Id");
        return Result.OK(bigscreenService.findInventoryWarning(warehouseId));
    }

}

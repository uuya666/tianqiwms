package org.jeecg.modules.wms.analysis.service.impl;

import org.jeecg.modules.wms.analysis.mapper.BigscreenMapper;
import org.jeecg.modules.wms.analysis.vo.InventoryWarning;
import org.jeecg.modules.wms.analysis.vo.RankData;
import org.jeecg.modules.wms.analysis.vo.TodoTask;
import org.jeecg.modules.wms.analysis.vo.TrendData;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 首页大屏统计单元测试。
 * 覆盖：待办任务（含待发货数）、入库/出库趋势补零、货主出库排行榜。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BigscreenServiceImplTest {

    private static final String WAREHOUSE_ID = "1910288755375820801";

    @Mock
    private BigscreenMapper bigscreenMapper;

    @InjectMocks
    private BigscreenServiceImpl bigscreenService;

    @Test
    @DisplayName("待办任务：在原有三个任务后追加待发货数")
    void findTodoTaskList_shouldAppendShipmentCard() {
        // 全部任务：待收货12、待上架9、待拣货7
        List<WmsTasks> allTasks = new ArrayList<>();
        allTasks.add(buildTask("RECEIVING_TASK", 12));
        allTasks.add(buildTask("PUTAWAY_TASK", 9));
        allTasks.add(buildTask("PICKING_TASK", 7));
        // 已完成任务：收货4、上架3、拣货2
        List<WmsTasks> completedTasks = new ArrayList<>();
        completedTasks.add(buildTask("RECEIVING_TASK", 4));
        completedTasks.add(buildTask("PUTAWAY_TASK", 3));
        completedTasks.add(buildTask("PICKING_TASK", 2));

        when(bigscreenMapper.countTaskList(any())).thenReturn(allTasks, completedTasks);
        // 待发（CREATED+PACKED）73个，已发（SHIPPED）38个
        when(bigscreenMapper.countShipmentByStatus(anyString(), anyList())).thenReturn(73, 38);

        List<TodoTask> result = bigscreenService.findTodoTaskList(WAREHOUSE_ID);

        assertNotNull(result);
        assertEquals(4, result.size());

        assertEquals("待收货任务", result.get(0).getTitle());
        assertEquals(8, result.get(0).getValue());
        assertEquals(4, result.get(0).getTotal());

        assertEquals("待上架任务", result.get(1).getTitle());
        assertEquals(6, result.get(1).getValue());
        assertEquals(3, result.get(1).getTotal());

        assertEquals("待拣货任务", result.get(2).getTitle());
        assertEquals(5, result.get(2).getValue());
        assertEquals(2, result.get(2).getTotal());

        assertEquals("待发货数", result.get(3).getTitle());
        assertEquals(73, result.get(3).getValue());
        assertEquals(38, result.get(3).getTotal());
        assertEquals("transaction|svg", result.get(3).getIcon());
    }

    @Test
    @DisplayName("入库趋势：数据库缺失的月份补0，返回1-12月")
    void findInOrderTrend_shouldFillMissingMonthsWithZero() {
        int year = LocalDate.now().getYear();
        // 数据库只统计到1月3单、11月2单
        when(bigscreenMapper.countInOrderByMonth(WAREHOUSE_ID, year))
                .thenReturn(Arrays.asList(new TrendData("1月", 3), new TrendData("11月", 2)));

        List<TrendData> result = bigscreenService.findInOrderTrend(WAREHOUSE_ID);

        assertEquals(12, result.size());
        for (int i = 0; i < 12; i++) {
            assertEquals((i + 1) + "月", result.get(i).getName());
        }
        assertEquals(3, result.get(0).getValue());
        assertEquals(0, result.get(2).getValue());
        assertEquals(2, result.get(10).getValue());
    }

    @Test
    @DisplayName("出库趋势：数据库无数据时12个月全部为0")
    void findOutOrderTrend_shouldReturnAllZeroWhenNoData() {
        int year = LocalDate.now().getYear();
        when(bigscreenMapper.countOutOrderByMonth(WAREHOUSE_ID, year)).thenReturn(new ArrayList<>());

        List<TrendData> result = bigscreenService.findOutOrderTrend(WAREHOUSE_ID);

        assertEquals(12, result.size());
        result.forEach(item -> assertEquals(0, item.getValue()));
    }

    @Test
    @DisplayName("货主出库排行：按打包总数量查询前5名")
    void findOwnerOutRank_shouldQueryTopFive() {
        List<RankData> expected = Arrays.asList(
                new RankData("货主A", 370L),
                new RankData("货主B", 366L));
        when(bigscreenMapper.selectOwnerOutRank(WAREHOUSE_ID, 5)).thenReturn(expected);

        List<RankData> result = bigscreenService.findOwnerOutRank(WAREHOUSE_ID);

        assertEquals(expected, result);
        verify(bigscreenMapper).selectOwnerOutRank(WAREHOUSE_ID, 5);
    }

    @Test
    @DisplayName("库存预警：按剩余天数标记已过期与临期")
    void findInventoryWarning_shouldMarkWarningType() {
        InventoryWarning expired = buildWarning("已过期商品", -5);
        InventoryWarning expiring = buildWarning("临期商品", 10);
        when(bigscreenMapper.selectInventoryWarning(eq(WAREHOUSE_ID), anyInt(), anyInt()))
                .thenReturn(Arrays.asList(expired, expiring));

        List<InventoryWarning> result = bigscreenService.findInventoryWarning(WAREHOUSE_ID);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("EXPIRED", result.get(0).getWarningType());
        assertEquals("EXPIRING", result.get(1).getWarningType());
    }

    @Test
    @DisplayName("库存预警：当天到期视为临期，不算已过期")
    void findInventoryWarning_shouldTreatZeroDayAsExpiring() {
        when(bigscreenMapper.selectInventoryWarning(eq(WAREHOUSE_ID), anyInt(), anyInt()))
                .thenReturn(Collections.singletonList(buildWarning("今日到期商品", 0)));

        List<InventoryWarning> result = bigscreenService.findInventoryWarning(WAREHOUSE_ID);

        assertEquals("EXPIRING", result.get(0).getWarningType());
    }

    @Test
    @DisplayName("库存预警：无数据时返回空集合")
    void findInventoryWarning_shouldReturnEmptyWhenNoData() {
        when(bigscreenMapper.selectInventoryWarning(eq(WAREHOUSE_ID), anyInt(), anyInt()))
                .thenReturn(null);

        List<InventoryWarning> result = bigscreenService.findInventoryWarning(WAREHOUSE_ID);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    private InventoryWarning buildWarning(String productName, int daysToExpiry) {
        InventoryWarning warning = new InventoryWarning();
        warning.setProductName(productName);
        warning.setDaysToExpiry(daysToExpiry);
        return warning;
    }

    private WmsTasks buildTask(String taskType, int count) {
        WmsTasks task = new WmsTasks();
        task.setTaskType(taskType);
        task.setTaskCount(count);
        return task;
    }
}


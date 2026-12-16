package org.jeecg.modules.wms.analysis;

import org.jeecg.JeecgSystemApplication;
import org.jeecg.modules.wms.analysis.service.BigscreenService;
import org.jeecg.modules.wms.analysis.vo.RankData;
import org.jeecg.modules.wms.analysis.vo.TodoTask;
import org.jeecg.modules.wms.analysis.vo.TrendData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 首页大屏统计集成测试（连接本地 MySQL/Redis，验证 MyBatis SQL 与缓存）。
 * 依赖课程提供的初始化数据，仓库id取自 wms_warehouses 初始化数据。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, classes = JeecgSystemApplication.class)
class BigscreenServiceIntegrationTest {

    /** 课程初始化数据中的“中原01号仓库” */
    private static final String WAREHOUSE_ID = "1910288755375820801";

    @Autowired
    private BigscreenService bigscreenService;

    @Test
    @DisplayName("待办任务：返回3个任务卡片和待发货数卡片")
    void findTodoTaskList() {
        List<TodoTask> todoTaskList = bigscreenService.findTodoTaskList(WAREHOUSE_ID);

        assertNotNull(todoTaskList);
        assertEquals(4, todoTaskList.size());
        assertEquals("待收货任务", todoTaskList.get(0).getTitle());
        assertEquals("待上架任务", todoTaskList.get(1).getTitle());
        assertEquals("待拣货任务", todoTaskList.get(2).getTitle());
        assertEquals("待发货数", todoTaskList.get(3).getTitle());
        assertNotNull(todoTaskList.get(3).getValue());
        assertNotNull(todoTaskList.get(3).getTotal());
        assertTrue(todoTaskList.get(3).getValue() >= 0);
        assertTrue(todoTaskList.get(3).getTotal() >= 0);
    }

    @Test
    @DisplayName("入库趋势：返回1-12月完整数据")
    void findInOrderTrend() {
        List<TrendData> trendDataList = bigscreenService.findInOrderTrend(WAREHOUSE_ID);

        assertNotNull(trendDataList);
        assertEquals(12, trendDataList.size());
        for (int i = 0; i < 12; i++) {
            assertEquals((i + 1) + "月", trendDataList.get(i).getName());
            assertNotNull(trendDataList.get(i).getValue());
            assertTrue(trendDataList.get(i).getValue() >= 0);
        }
    }

    @Test
    @DisplayName("出库趋势：返回1-12月完整数据")
    void findOutOrderTrend() {
        List<TrendData> trendDataList = bigscreenService.findOutOrderTrend(WAREHOUSE_ID);

        assertNotNull(trendDataList);
        assertEquals(12, trendDataList.size());
        for (int i = 0; i < 12; i++) {
            assertEquals((i + 1) + "月", trendDataList.get(i).getName());
            assertNotNull(trendDataList.get(i).getValue());
            assertTrue(trendDataList.get(i).getValue() >= 0);
        }
    }

    @Test
    @DisplayName("货主出库排行：最多返回5条并按打包数量倒序")
    void findOwnerOutRank() {
        List<RankData> rankDataList = bigscreenService.findOwnerOutRank(WAREHOUSE_ID);

        assertNotNull(rankDataList);
        assertTrue(rankDataList.size() <= 5);
        for (RankData rankData : rankDataList) {
            assertNotNull(rankData.getName());
            assertNotNull(rankData.getTotal());
        }
        for (int i = 1; i < rankDataList.size(); i++) {
            assertTrue(rankDataList.get(i - 1).getTotal() >= rankDataList.get(i).getTotal());
        }
    }
}

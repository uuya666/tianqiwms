package org.jeecg.modules.wms.analysis.service;

import org.jeecg.modules.wms.analysis.vo.InventoryWarning;
import org.jeecg.modules.wms.analysis.vo.RankData;
import org.jeecg.modules.wms.analysis.vo.TodoTask;
import org.jeecg.modules.wms.analysis.vo.TrendData;

import java.util.List;

/**
 * @author Mr.M
 * @version 1.0
 * @description 首页大屏接口
 * @date 2025/8/13 19:02
 */

public interface BigscreenService {

    /**
     * 查询待办任务
     */
    List<TodoTask> findTodoTaskList(String warehouseId);

    /**
     * 查询入库趋势（当前仓库当年每个月的入库单数量）
     */
    List<TrendData> findInOrderTrend(String warehouseId);

    /**
     * 查询出库趋势（当前仓库当年每个月的出库单数量）
     */
    List<TrendData> findOutOrderTrend(String warehouseId);

    /**
     * 查询货主出库排行榜（前5名）
     */
    List<RankData> findOwnerOutRank(String warehouseId);

    /**
     * 查询库存预警（已过期 + 临期）
     *
     * @param warehouseId 仓库id
     * @return 库存预警列表，按到期日升序
     */
    List<InventoryWarning> findInventoryWarning(String warehouseId);

}

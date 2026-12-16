package org.jeecg.modules.wms.analysis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.analysis.vo.InventoryWarning;
import org.jeecg.modules.wms.analysis.vo.RankData;
import org.jeecg.modules.wms.analysis.vo.TrendData;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;

import java.util.List;

/**
 * @Description: 大屏mapper
 * @Author: jeecg-boot
 * @Date:   2025-04-16
 * @Version: V1.0
 */
@Mapper
public interface BigscreenMapper extends BaseMapper<WmsTasks> {

    /**
     * 统计任务
     */
    List<WmsTasks> countTaskList(WmsTasks wmsTasks);

    /**
     * 统计指定仓库下指定状态的包裹数量
     *
     * @param warehouseId 仓库id
     * @param statusList  包裹状态集合
     * @return 包裹数量
     */
    int countShipmentByStatus(@Param("warehouseId") String warehouseId,
                              @Param("statusList") List<String> statusList);

    /**
     * 按月份统计入库单数量
     *
     * @param warehouseId 仓库id
     * @param year        年份
     * @return 月份及数量
     */
    List<TrendData> countInOrderByMonth(@Param("warehouseId") String warehouseId,
                                        @Param("year") Integer year);

    /**
     * 按月份统计出库单数量
     *
     * @param warehouseId 仓库id
     * @param year        年份
     * @return 月份及数量
     */
    List<TrendData> countOutOrderByMonth(@Param("warehouseId") String warehouseId,
                                         @Param("year") Integer year);

    /**
     * 统计货主出库排行榜（按打包总数量倒序）
     *
     * @param warehouseId 仓库id
     * @param limit       排行数量
     * @return 货主名称及打包总数量
     */
    List<RankData> selectOwnerOutRank(@Param("warehouseId") String warehouseId,
                                      @Param("limit") Integer limit);

    /**
     * 查询库存预警（已过期 + 临期），按到期日升序
     *
     * @param warehouseId 仓库id
     * @param warningDays 临期预警天数，负数表示已过期
     * @param limit       返回条数
     * @return 库存预警列表
     */
    List<InventoryWarning> selectInventoryWarning(@Param("warehouseId") String warehouseId,
                                                 @Param("warningDays") Integer warningDays,
                                                 @Param("limit") Integer limit);

}

package org.jeecg.modules.wms.wmstask.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;

import java.util.List;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Mapper
public interface WmsTasksMapper extends BaseMapper<WmsTasks> {

	/**
	 * 联表查询任务列表（附带商品名称、货主名称、入库单号）
	 *
	 * @param wmsTasks 查询条件
	 * @return List<WmsTasks>
	 */
	List<WmsTasks> queryList(WmsTasks wmsTasks);
}

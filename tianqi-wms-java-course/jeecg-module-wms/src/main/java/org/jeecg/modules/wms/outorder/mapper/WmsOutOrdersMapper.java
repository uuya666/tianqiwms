package org.jeecg.modules.wms.outorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrders;

import java.util.List;

/**
 * @Description: 出库单主表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Mapper
public interface WmsOutOrdersMapper extends BaseMapper<WmsOutOrders> {

	/**
	 * 联表查询出库单列表（附带仓库名称、货主名称、波次号）
	 *
	 * @param wmsOutOrders 查询条件
	 * @return List<WmsOutOrders>
	 */
	public List<WmsOutOrders> queryList(WmsOutOrders wmsOutOrders);
}

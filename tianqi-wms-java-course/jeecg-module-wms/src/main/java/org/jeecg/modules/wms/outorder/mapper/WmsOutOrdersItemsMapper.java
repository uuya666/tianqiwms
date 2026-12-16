package org.jeecg.modules.wms.outorder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;

import java.util.List;

/**
 * @Description: 出库单明细
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Mapper
public interface WmsOutOrdersItemsMapper extends BaseMapper<WmsOutOrdersItems> {

	/**
	 * 通过主表id查询子表数据
	 *
	 * @param mainId 主表id
	 * @return List<WmsOutOrdersItems>
	 */
	public List<WmsOutOrdersItems> selectByMainId(@Param("mainId") String mainId);
}

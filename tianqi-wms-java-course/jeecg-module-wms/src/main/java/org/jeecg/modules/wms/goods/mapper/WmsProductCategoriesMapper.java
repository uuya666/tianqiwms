package org.jeecg.modules.wms.goods.mapper;

import org.jeecg.modules.wms.goods.entity.WmsProductCategories;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.common.system.vo.SelectTreeModel;

import java.util.List;
import java.util.Map;

/**
 * @Description: 商品类别
 * @Author: jeecg-boot
 * @Date:   2026-10-31
 * @Version: V1.0
 */
public interface WmsProductCategoriesMapper extends BaseMapper<WmsProductCategories> {

	/**
	 * 编辑节点状态（维护 has_child 字段）
	 * @param id 节点ID
	 * @param status 1-有子节点 0-无子节点
	 */
	void updateTreeNodeStatus(@Param("id") String id,@Param("status") String status);

	/**
	 * 【vue3专用】根据父级ID查询树节点数据
	 *
	 * @param pid 父级ID
	 * @param query 附加查询条件
	 * @return 树节点集合
	 */
	List<SelectTreeModel> queryListByPid(@Param("pid") String pid, @Param("query") Map<String, String> query);

}

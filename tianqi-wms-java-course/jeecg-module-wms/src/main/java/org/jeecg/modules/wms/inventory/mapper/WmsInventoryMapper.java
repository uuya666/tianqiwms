package org.jeecg.modules.wms.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;

import java.util.List;

/**
 * @Description: 库存表
 * @Author: jeecg-boot
 * @Date:   2026-11-03
 * @Version: V1.0
 */
@Mapper
public interface WmsInventoryMapper extends BaseMapper<WmsInventory> {

    List<WmsInventory> queryList(WmsInventory wmsInventory);
}

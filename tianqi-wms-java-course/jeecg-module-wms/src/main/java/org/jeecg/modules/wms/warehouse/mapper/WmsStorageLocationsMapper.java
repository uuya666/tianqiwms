package org.jeecg.modules.wms.warehouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;

import java.util.List;

/**
 * @Description: 储位表
 * @Author: jeecg-boot
 * @Date:   2026-10-29
 * @Version: V1.0
 */
public interface WmsStorageLocationsMapper extends BaseMapper<WmsStorageLocations> {
    /**
     * 按条件查询储位列表(联表查询仓库名称、库区名称)
     */
    public List<WmsStorageLocations> queryList(WmsStorageLocations wmsStorageLocations);
}

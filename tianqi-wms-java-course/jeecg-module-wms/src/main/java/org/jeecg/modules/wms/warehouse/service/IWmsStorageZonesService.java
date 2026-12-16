package org.jeecg.modules.wms.warehouse.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageZones;

/**
 * @Description: 储区表
 * @Author: jeecg-boot
 * @Date:   2026-10-29
 * @Version: V1.0
 */
public interface IWmsStorageZonesService extends IService<WmsStorageZones> {
    /**
     * 分页查询库区信息
     */
    public IPage<WmsStorageZones> queryList(WmsStorageZones wmsStorageZones, Integer pageNo, Integer pageSize);
}

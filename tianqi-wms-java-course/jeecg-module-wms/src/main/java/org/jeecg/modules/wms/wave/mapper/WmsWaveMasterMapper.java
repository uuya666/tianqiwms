package org.jeecg.modules.wms.wave.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.jeecg.modules.wms.wave.entity.WmsWaveMaster;

import java.util.List;

/**
 * @Description: 波次主表
 * @Author: jeecg-boot
 * @Date:   2025-06-03
 * @Version: V1.0
 */
@Mapper
public interface WmsWaveMasterMapper extends BaseMapper<WmsWaveMaster> {
    /**
     * 查询列表
     */
    List<WmsWaveMaster> queryList(WmsWaveMaster wmsWaveMaster);
}

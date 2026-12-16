package org.jeecg.modules.wms.warehouse.service.impl;

import com.alibaba.druid.util.StringUtils;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.mapper.WmsStorageLocationsMapper;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Description: 储位表
 * @Author: jeecg-boot
 * @Date:   2026-10-29
 * @Version: V1.0
 */
@Service
public class WmsStorageLocationsServiceImpl extends ServiceImpl<WmsStorageLocationsMapper, WmsStorageLocations> implements IWmsStorageLocationsService {

    @Override
    public IPage<WmsStorageLocations> queryPageList(WmsStorageLocations wmsStorageLocations, Integer pageNo, Integer pageSize) {
        // 开启分页：PageHelper 会拦截紧随其后的第一条 SQL 拼上 LIMIT
        Page<WmsStorageLocations> page = PageHelper.startPage(pageNo, pageSize);
        List<WmsStorageLocations> list = baseMapper.queryList(wmsStorageLocations);

        PageDTO<WmsStorageLocations> pageDTO = new PageDTO<>();
        pageDTO.setRecords(list);                              // 当前页数据
        pageDTO.setTotal(page.getTotal());                      // 总记录数
        pageDTO.setPages(page.getPages());                      // 总页数
        pageDTO.setCurrent(page.getPageNum());                  // 当前页码
        pageDTO.setSize(page.getPageSize());                    // 每页记录数
        return pageDTO;
    }

    /**
     * 新增储位
     * @param wmsStorageLocations
     */
    @Override
    public void add(WmsStorageLocations wmsStorageLocations) {
        //未指定状态时默认初始状态为“创建”（前端未传时），避免状态为空导致后续无法启用
        if (StringUtils.isEmpty(wmsStorageLocations.getStatus())) {
            wmsStorageLocations.setStatus(WarehouseDictEnum.STATUS_CREATED.getCode());
        }
        save(wmsStorageLocations);
    }

    /**
     * 启用储位
     * @param id
     */
    @Override
    public void enable(String id) {
        //校验参数是否为空
        if (StringUtils.isEmpty( id)) {
            throw new JeecgBootException("参数为空");
        }
        //校验储位是否存在
        WmsStorageLocations wmsStorageLocations = getById(id);
        if (wmsStorageLocations == null) {
            throw new JeecgBootException("储位不存在");
        }
        //储位状态为“创建”或禁用时方可启用
        if (!WarehouseDictEnum.STATUS_CREATED.getCode().equals(wmsStorageLocations.getStatus()) && !WarehouseDictEnum.STATUS_INACTIVE.getCode().equals(wmsStorageLocations.getStatus())) {
            throw new JeecgBootException("储位状态为“创建”或禁用时方可启用");
        }
        wmsStorageLocations.setStatus(WarehouseDictEnum.STATUS_ACTIVE.getCode());
        updateById(wmsStorageLocations);
    }

    @Override
    public void disable(String id) {
        //校验参数是否为空
        if (StringUtils.isEmpty( id)) {
            throw new JeecgBootException("参数为空");
        }
        //校验储位是否存在
        WmsStorageLocations wmsStorageLocations = getById(id);
        if (wmsStorageLocations == null) {
            throw new JeecgBootException("储位不存在");
        }
        //储位状态为“启用”时方可禁用
        if (!WarehouseDictEnum.STATUS_ACTIVE.getCode().equals(wmsStorageLocations.getStatus())) {
            throw new JeecgBootException("储位状态为“启用”时方可禁用");
        }
        wmsStorageLocations.setStatus(WarehouseDictEnum.STATUS_INACTIVE.getCode());
        updateById(wmsStorageLocations);
    }

}

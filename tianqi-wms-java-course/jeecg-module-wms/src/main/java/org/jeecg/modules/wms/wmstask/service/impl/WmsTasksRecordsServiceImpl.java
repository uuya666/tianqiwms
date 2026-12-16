package org.jeecg.modules.wms.wmstask.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksRecordsMapper;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Description: 任务执行记录表
 * @Author: jeecg-boot
 * @Date:   2026-11-01
 * @Version: V1.0
 */
@Service
public class WmsTasksRecordsServiceImpl extends ServiceImpl<WmsTasksRecordsMapper, WmsTasksRecords> implements IWmsTasksRecordsService {

    @Override
    public IPage<WmsTasksRecords> queryPageList(WmsTasksRecords wmsTasksRecords, Integer pageNo, Integer pageSize) {
        // 开启分页：PageHelper 会拦截紧随其后的第一条 SQL 拼上 LIMIT
        Page<WmsTasksRecords> page = PageHelper.startPage(pageNo, pageSize);
        List<WmsTasksRecords> list = baseMapper.queryList(wmsTasksRecords);

        PageDTO<WmsTasksRecords> pageDTO = new PageDTO<>();
        pageDTO.setRecords(list);                 // 当前页数据
        pageDTO.setTotal(page.getTotal());        // 总记录数
        pageDTO.setPages(page.getPages());        // 总页数
        pageDTO.setCurrent(page.getPageNum());    // 当前页码
        pageDTO.setSize(page.getPageSize());      // 每页记录数
        return pageDTO;
    }
}

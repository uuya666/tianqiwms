package org.jeecg.modules.wms.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.jeecg.modules.wms.goods.service.IWmsProductsService;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;
import org.jeecg.modules.wms.inventory.execl.WmsInventoryImport;
import org.jeecg.modules.wms.inventory.mapper.WmsInventoryMapper;
import org.jeecg.modules.wms.inventory.service.IWmsInventoryService;
import org.jeecg.modules.wms.outorder.entity.WmsOutOrdersItems;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;
import org.jeecg.modules.wms.warehouse.service.IWmsWarehousesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * @Description: 库存表
 * @Author: jeecg-boot
 * @Date:   2026-11-03
 * @Version: V1.0
 */

@Service
public class WmsInventoryServiceImpl extends ServiceImpl<WmsInventoryMapper, WmsInventory> implements IWmsInventoryService {

    @Autowired
    private WmsInventoryMapper wmsInventoryMapper;
    @Autowired
    private IWmsWarehousesService wmsWarehousesService;
    @Autowired
    private IWmsCargoOwnersService wmsCargoOwnersService;
    @Autowired
    private IWmsProductsService wmsProductsService;
    @Autowired
    private IWmsStorageLocationsService wmsStorageLocationsService;
    @Override
    public WmsInventory getInventoryByUniqueKey(String productId, String locationCode, String batchNumber) {
        WmsInventory wmsInventorySource = getOne(new LambdaQueryWrapper<WmsInventory>()
                .eq(WmsInventory::getProductId, productId)
                .eq(WmsInventory::getLocationCode, locationCode)
                .eq(StringUtils.isNotEmpty(batchNumber),WmsInventory::getBatchNumber, batchNumber)
                .eq(StringUtils.isEmpty(batchNumber),WmsInventory::getBatchNumber, ""));
        return wmsInventorySource;
    }

    @Override
    public IPage<WmsInventory> queryPageList(WmsInventory wmsInventory, Integer pageNo, Integer pageSize) {
        Page<WmsInventory> page= PageHelper.startPage(pageNo, pageSize);
        List<WmsInventory> list = baseMapper.queryList(wmsInventory);

        PageDTO<WmsInventory> pageDTO = new PageDTO<>();
        pageDTO.setRecords(list);                              // 当前页数据
        pageDTO.setTotal(page.getTotal());                      // 总记录数
        pageDTO.setPages(page.getPages());                      // 总页数
        pageDTO.setCurrent(page.getPageNum());                  // 当前页码
        pageDTO.setSize(page.getPageSize());                    // 每页记录数
        return pageDTO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importInventory(List<WmsInventoryImport> wmsInventoryImportList) {
        int rowNum = 0;
        for (WmsInventoryImport importData : wmsInventoryImportList) {
            rowNum++;
            try {
                importOneInventory(importData);
            } catch (RuntimeException e) {
                throw new RuntimeException("第" + rowNum + "行数据导入失败：" + e.getMessage(), e);
            }
        }
    }

    @Override
    public List<WmsInventory> selectAvailableBySku(String warehouseId, WmsOutOrdersItems skuItem) {
        /**
         *"SELECT * FROM wms_inventory " +
         *             "WHERE is_sellable = '1' and product_id = #{skuId} " +
         *             "AND available_quantity > 0 " +
         *             "AND batch_number = #{batchNo} " +
         *             "AND warehouse_id = #{warehouseId} " +
         *             "ORDER BY expiry_date ASC, stock_in_time ASC")
         */
        //使用MybatisPlus的查询条件
        LambdaQueryWrapper<WmsInventory> queryWrapper = new LambdaQueryWrapper<>();
        //可售库存
        queryWrapper.eq(WmsInventory::getIsSellable, "1");
        queryWrapper.eq(WmsInventory::getProductId, skuItem.getSkuId());
        //如果有批次号是针对某批次的商品进行出库
        queryWrapper.eq(StringUtils.isNotEmpty( skuItem.getBatchNumber()),WmsInventory::getBatchNumber, skuItem.getBatchNumber());
        queryWrapper.gt(WmsInventory::getAvailableQuantity, 0);
        //仓库id
        queryWrapper.eq(WmsInventory::getWarehouseId, warehouseId);
        //保质期到期日升序，入库时间升序
        queryWrapper.orderByAsc(WmsInventory::getExpiryDate).orderByAsc(WmsInventory::getStockInTime);
        return baseMapper.selectList(queryWrapper);
    }

    /**
     * 导入单条库存数据：校验必填字段、解析编码为id、按唯一键新增或累加库存
     */
    private void importOneInventory(WmsInventoryImport importData) {
        // 必填字段：仓库名称、货主编码、货主、商品编码、商品名称、储位编码、数量
        String warehouseName = trimName(importData.getWarehouseName());
        String ownerCode = trimName(importData.getOwnerId());
        String ownerName = trimName(importData.getOwnerName());
        String productCode = trimName(importData.getProductCode());
        String productName = trimName(importData.getProductName());
        String locationCode = trimName(importData.getLocationCode());
        Integer stockQuantity = importData.getStockQuantity();

        if (StringUtils.isEmpty(warehouseName)) {
            throw new RuntimeException("仓库名称不能为空");
        }
        if (StringUtils.isEmpty(ownerCode)) {
            throw new RuntimeException("货主编码不能为空");
        }
        if (StringUtils.isEmpty(ownerName)) {
            throw new RuntimeException("货主不能为空");
        }
        if (StringUtils.isEmpty(productCode)) {
            throw new RuntimeException("商品编码不能为空");
        }
        if (StringUtils.isEmpty(productName)) {
            throw new RuntimeException("商品名称不能为空");
        }
        if (StringUtils.isEmpty(locationCode)) {
            throw new RuntimeException("储位编码不能为空");
        }
        if (stockQuantity == null) {
            throw new RuntimeException("数量不能为空");
        }
        if (stockQuantity < 0) {
            throw new RuntimeException("数量不能小于0");
        }

        // 根据仓库名称查询仓库
        WmsWarehouses warehouse = wmsWarehousesService.getOne(new LambdaQueryWrapper<WmsWarehouses>()
                .eq(WmsWarehouses::getWarehouseName, warehouseName));
        if (warehouse == null) {
            throw new RuntimeException("仓库【" + warehouseName + "】不存在，请先在仓库管理中维护该仓库");
        }

        // 根据货主编码查询货主
        WmsCargoOwners cargoOwner = wmsCargoOwnersService.getOne(new LambdaQueryWrapper<WmsCargoOwners>()
                .eq(WmsCargoOwners::getOwnerCode, ownerCode));
        if (cargoOwner == null) {
            throw new RuntimeException("货主编码【" + ownerCode + "】不存在，请先在货主管理中维护该货主");
        }

        // 根据货主+商品编码查询商品
        WmsProducts product = wmsProductsService.getOne(new LambdaQueryWrapper<WmsProducts>()
                .eq(WmsProducts::getOwnerId, cargoOwner.getId())
                .eq(WmsProducts::getProductCode, productCode));
        if (product == null) {
            throw new RuntimeException("商品编码【" + productCode + "】在货主【" + ownerName + "】下不存在，请先在商品管理中维护该商品");
        }

        // 根据储位编码查询储位
        WmsStorageLocations location = wmsStorageLocationsService.getOne(new LambdaQueryWrapper<WmsStorageLocations>()
                .eq(WmsStorageLocations::getLocationCode, locationCode));
        if (location == null) {
            throw new RuntimeException("储位编码【" + locationCode + "】不存在，请先在储位管理中维护该储位");
        }

        // 批号为空时统一存为空串，与唯一键查询逻辑保持一致
        String batchNumber = trimName(importData.getBatchNumber());
        if (batchNumber == null) {
            batchNumber = "";
        }

        // 按唯一键（商品id+储位编码+批号）新增或累加库存
        WmsInventory inventoryDb = getInventoryByUniqueKey(product.getId(), locationCode, batchNumber);
        if (inventoryDb == null) {
            WmsInventory inventory = new WmsInventory();
            inventory.setProductId(product.getId());
            inventory.setOwnerId(cargoOwner.getId());
            inventory.setWarehouseId(warehouse.getId());
            inventory.setLocationCode(locationCode);
            inventory.setBatchNumber(batchNumber);
            inventory.setExpiryDate(importData.getExpiryDate());
            inventory.setStockQuantity(stockQuantity);
            inventory.setAllocatedQuantity(0);
            inventory.setAvailableQuantity(stockQuantity);
            inventory.setIsSellable("1");
            inventory.setStockInTime(new Date());
            save(inventory);
        } else {
            inventoryDb.setStockQuantity(inventoryDb.getStockQuantity() + stockQuantity);
            inventoryDb.setAvailableQuantity(inventoryDb.getAvailableQuantity() + stockQuantity);
            if (importData.getExpiryDate() != null) {
                inventoryDb.setExpiryDate(importData.getExpiryDate());
            }
            updateById(inventoryDb);
        }
    }

    /**
     * 名称去首尾空格，避免Excel中多余空格导致匹配不到
     */
    private String trimName(String name) {
        return name == null ? null : name.trim();
    }
}
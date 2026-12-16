package org.jeecg.modules.wms.inventory.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.jeecg.modules.wms.goods.service.IWmsProductsService;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;
import org.jeecg.modules.wms.inventory.execl.WmsInventoryImport;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;
import org.jeecg.modules.wms.warehouse.service.IWmsWarehousesService;

import java.util.Collections;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 库存 Excel 导入核心逻辑单元测试。
 * 校验需求：必填字段校验、编码/名称解析为ID、按唯一键新增或累加库存、错误行号提示。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WmsInventoryServiceImplTest {

    @Mock
    private IWmsWarehousesService wmsWarehousesService;
    @Mock
    private IWmsCargoOwnersService wmsCargoOwnersService;
    @Mock
    private IWmsProductsService wmsProductsService;
    @Mock
    private IWmsStorageLocationsService wmsStorageLocationsService;

    @Spy
    @InjectMocks
    private WmsInventoryServiceImpl service;

    @BeforeEach
    void stubLookups() {
        // 仓库/货主/商品/储位 均能查到
        WmsWarehouses warehouse = new WmsWarehouses();
        warehouse.setId("WH001");
        when(wmsWarehousesService.getOne(any())).thenReturn(warehouse);

        WmsCargoOwners owner = new WmsCargoOwners();
        owner.setId("OWNER001");
        when(wmsCargoOwnersService.getOne(any())).thenReturn(owner);

        WmsProducts product = new WmsProducts();
        product.setId("PROD001");
        when(wmsProductsService.getOne(any())).thenReturn(product);

        WmsStorageLocations location = new WmsStorageLocations();
        location.setLocationCode("A01-01-01");
        when(wmsStorageLocationsService.getOne(any())).thenReturn(location);
    }

    private WmsInventoryImport validRow() {
        WmsInventoryImport row = new WmsInventoryImport();
        row.setWarehouseName("新城一号仓");
        row.setOwnerId("C00001");      // 货主编码
        row.setOwnerName("货主A");      // 货主
        row.setProductCode("SKU10001");
        row.setProductName("可乐330ml");
        row.setLocationCode("A01-01-01");
        row.setBatchNumber("B20260101");
        row.setExpiryDate(new Date());
        row.setStockQuantity(100);
        return row;
    }

    @Test
    @DisplayName("全新库存：解析ID后新增，可用=数量,分配=0,可售")
    void insertNewInventory() {
        doReturn(null).when(service).getInventoryByUniqueKey(anyString(), anyString(), anyString());
        doReturn(true).when(service).save(any(WmsInventory.class));

        service.importInventory(Collections.singletonList(validRow()));

        ArgumentCaptor<WmsInventory> captor = ArgumentCaptor.forClass(WmsInventory.class);
        verify(service).save(captor.capture());
        WmsInventory saved = captor.getValue();
        assertEquals("PROD001", saved.getProductId());
        assertEquals("OWNER001", saved.getOwnerId());
        assertEquals("WH001", saved.getWarehouseId());
        assertEquals("A01-01-01", saved.getLocationCode());
        assertEquals("B20260101", saved.getBatchNumber());
        assertEquals(100, saved.getStockQuantity());
        assertEquals(100, saved.getAvailableQuantity());
        assertEquals(0, saved.getAllocatedQuantity());
        assertEquals("1", saved.getIsSellable());
        assertNotNull(saved.getStockInTime());
        verify(service, never()).updateById(any());
    }

    @Test
    @DisplayName("已存在库存：按唯一键累加在库与可用数量")
    void accumulateExistingInventory() {
        WmsInventory existing = new WmsInventory();
        existing.setId("INV001");
        existing.setStockQuantity(50);
        existing.setAvailableQuantity(30);
        existing.setAllocatedQuantity(20);
        doReturn(existing).when(service).getInventoryByUniqueKey(anyString(), anyString(), anyString());
        doReturn(true).when(service).updateById(any(WmsInventory.class));

        service.importInventory(Collections.singletonList(validRow()));

        ArgumentCaptor<WmsInventory> captor = ArgumentCaptor.forClass(WmsInventory.class);
        verify(service).updateById(captor.capture());
        verify(service, never()).save(any());
        WmsInventory updated = captor.getValue();
        assertEquals(150, updated.getStockQuantity());   // 50 + 100
        assertEquals(130, updated.getAvailableQuantity()); // 30 + 100
        assertEquals(20, updated.getAllocatedQuantity());  // 不变
    }

    @Test
    @DisplayName("批号为空：按空串参与唯一键查询")
    void emptyBatchNumberUsesEmptyString() {
        WmsInventoryImport row = validRow();
        row.setBatchNumber(null);
        doReturn(null).when(service).getInventoryByUniqueKey(anyString(), anyString(), anyString());
        doReturn(true).when(service).save(any(WmsInventory.class));

        service.importInventory(Collections.singletonList(row));

        ArgumentCaptor<String> batchCap = ArgumentCaptor.forClass(String.class);
        verify(service).getInventoryByUniqueKey(eq("PROD001"), eq("A01-01-01"), batchCap.capture());
        assertEquals("", batchCap.getValue());
    }

    @Test
    @DisplayName("必填缺失：报错信息带行号与字段名")
    void missingRequiredFieldThrowsWithRowNumber() {
        WmsInventoryImport row = validRow();
        row.setWarehouseName("  "); // 空白视为空
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.importInventory(Collections.singletonList(row)));
        assertTrue(ex.getMessage().contains("第1行数据导入失败"));
        assertTrue(ex.getMessage().contains("仓库名称不能为空"));
    }

    @Test
    @DisplayName("数量为负：拒绝导入")
    void negativeQuantityRejected() {
        WmsInventoryImport row = validRow();
        row.setStockQuantity(-5);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.importInventory(Collections.singletonList(row)));
        assertTrue(ex.getMessage().contains("数量不能小于0"));
    }

    @Test
    @DisplayName("仓库不存在：明确提示")
    void warehouseNotFound() {
        when(wmsWarehousesService.getOne(any(Wrapper.class))).thenReturn(null);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.importInventory(Collections.singletonList(validRow())));
        assertTrue(ex.getMessage().contains("仓库【新城一号仓】不存在"));
    }

    @Test
    @DisplayName("商品在该货主下不存在：明确提示")
    void productNotFound() {
        when(wmsProductsService.getOne(any(Wrapper.class))).thenReturn(null);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.importInventory(Collections.singletonList(validRow())));
        assertTrue(ex.getMessage().contains("商品编码【SKU10001】在货主【货主A】下不存在"));
    }

    @Test
    @DisplayName("储位不存在：明确提示")
    void locationNotFound() {
        when(wmsStorageLocationsService.getOne(any(Wrapper.class))).thenReturn(null);
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.importInventory(Collections.singletonList(validRow())));
        assertTrue(ex.getMessage().contains("储位编码【A01-01-01】不存在"));
    }
}

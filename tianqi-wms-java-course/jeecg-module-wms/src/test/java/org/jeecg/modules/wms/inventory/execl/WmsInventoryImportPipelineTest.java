package org.jeecg.modules.wms.inventory.execl;

import com.alibaba.excel.EasyExcel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.jeecg.modules.wms.inventory.service.IWmsInventoryService;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 端到端解析链路测试：生成一个符合需求模板表头的真实 .xlsx，
 * 走与控制器完全相同的 EasyExcel.read(file, WmsInventoryImport.class, listener) 链路，
 * 验证真实文件的列顺序/表头、日期(yyyy-MM-dd)、数量(Integer)能被正确解析，
 * 并由 WmsInventoryImportListener 批量交给 IWmsInventoryService.importInventory(List)。
 */
class WmsInventoryImportPipelineTest {

    @Test
    @DisplayName("真实Excel按需求模板表头解析并批量回调service")
    void readRealExcelThroughListener() throws Exception {
        // 1. 需求规定的导入表头（顺序必须与列一致）
        List<List<String>> head = new ArrayList<>();
        for (String h : Arrays.asList(
                "仓库名称", "货主编码", "货主", "商品编码", "商品名称",
                "储位编码", "批号", "保质期到期日", "数量")) {
            head.add(new ArrayList<>(Arrays.asList(h)));
        }

        // 2. 两行样例数据（第二行批号为空、保质期到期日为空，覆盖可选字段）
        List<List<Object>> data = new ArrayList<>();
        data.add(new ArrayList<>(Arrays.asList(
                "新城一号仓", "C00001", "货主A", "SKU10001", "可乐330ml",
                "A01-01-01", "B20260101", "2026-12-31", 100)));
        data.add(new ArrayList<>(Arrays.asList(
                "新城二号仓", "C00002", "货主B", "SKU20002", "薯片100g",
                "B02-03-04", "", "", 50)));

        File file = File.createTempFile("wms_inventory_import_e2e", ".xlsx");
        file.deleteOnExit();
        EasyExcel.write(file).head(head).sheet("库存表").doWrite(data);

        // 3. 用 mock service 捕获 listener 传入的数据，复现控制器 importExcel 的调用方式
        IWmsInventoryService service = mock(IWmsInventoryService.class);
        WmsInventoryImportListener listener = new WmsInventoryImportListener(service);
        EasyExcel.read(file.getAbsolutePath(), WmsInventoryImport.class, listener).sheet().doRead();

        // 4. 校验：listener 在解析结束后调用了一次 importInventory，且携带全部两行
        ArgumentCaptor<List<WmsInventoryImport>> captor = ArgumentCaptor.forClass(List.class);
        verify(service, times(1)).importInventory(captor.capture());
        List<WmsInventoryImport> rows = captor.getValue();
        assertEquals(2, rows.size());

        // 5. 第一行：全字段解析正确
        WmsInventoryImport r1 = rows.get(0);
        assertEquals("新城一号仓", r1.getWarehouseName());
        assertEquals("C00001", r1.getOwnerId());        // 货主编码
        assertEquals("货主A", r1.getOwnerName());        // 货主
        assertEquals("SKU10001", r1.getProductCode());
        assertEquals("可乐330ml", r1.getProductName());
        assertEquals("A01-01-01", r1.getLocationCode());
        assertEquals("B20260101", r1.getBatchNumber());
        assertEquals(100, r1.getStockQuantity());
        assertNotNull(r1.getExpiryDate());
        assertEquals("2026-12-31", new SimpleDateFormat("yyyy-MM-dd").format(r1.getExpiryDate()));

        // 6. 第二行：可选字段为空不影响解析
        WmsInventoryImport r2 = rows.get(1);
        assertEquals("新城二号仓", r2.getWarehouseName());
        assertEquals("C00002", r2.getOwnerId());
        assertEquals("B02-03-04", r2.getLocationCode());
        assertEquals(50, r2.getStockQuantity());
    }
}

package org.jeecg.modules.wms.inventory.execl;

import com.alibaba.excel.EasyExcel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证库存导入/导出模型的 Excel 列契约：
 * 列顺序与表头需与需求一致——仓库名称、货主编码、货主、商品编码、商品名称、储位编码、批号、保质期到期日、数量；
 * 并确认写入后能被 EasyExcel 按列位置正确读回（含日期与数量类型转换）。
 */
class WmsInventoryImportExcelTest {

    @Test
    @DisplayName("Excel 表头列与需求顺序一致")
    void headersMatchRequirement() {
        String[] expected = {"仓库名称", "货主编码", "货主", "商品编码", "商品名称", "储位编码", "批号", "保质期到期日", "数量"};
        java.lang.reflect.Field[] fields = WmsInventoryImport.class.getDeclaredFields();
        List<String> actual = new ArrayList<>();
        for (java.lang.reflect.Field f : fields) {
            com.alibaba.excel.annotation.ExcelProperty ep = f.getAnnotation(com.alibaba.excel.annotation.ExcelProperty.class);
            if (ep != null && ep.value().length > 0) {
                actual.add(ep.value()[0]);
            }
        }
        assertArrayEquals(expected, actual.toArray(new String[0]));
    }

    @Test
    @DisplayName("写入后按列位置读回，字段与类型正确")
    void roundTripParse() throws Exception {
        File tmp = File.createTempFile("wms_inventory_import", ".xlsx");
        tmp.deleteOnExit();

        WmsInventoryImport row = new WmsInventoryImport();
        row.setWarehouseName("新城一号仓");
        row.setOwnerId("C00001");
        row.setOwnerName("货主A");
        row.setProductCode("SKU10001");
        row.setProductName("可乐330ml");
        row.setLocationCode("A01-01-01");
        row.setBatchNumber("B20260101");
        Date expiry = new SimpleDateFormat("yyyy-MM-dd").parse("2026-12-31");
        row.setExpiryDate(expiry);
        row.setStockQuantity(100);

        EasyExcel.write(tmp, WmsInventoryImport.class).sheet("库存表").doWrite(Collections.singletonList(row));

        List<WmsInventoryImport> read = EasyExcel.read(tmp).head(WmsInventoryImport.class).sheet().doReadSync();
        assertEquals(1, read.size());
        WmsInventoryImport back = read.get(0);
        assertEquals("新城一号仓", back.getWarehouseName());
        assertEquals("C00001", back.getOwnerId());
        assertEquals("货主A", back.getOwnerName());
        assertEquals("SKU10001", back.getProductCode());
        assertEquals("可乐330ml", back.getProductName());
        assertEquals("A01-01-01", back.getLocationCode());
        assertEquals("B20260101", back.getBatchNumber());
        assertEquals(100, back.getStockQuantity());
        assertEquals("2026-12-31", new SimpleDateFormat("yyyy-MM-dd").format(back.getExpiryDate()));
    }
}

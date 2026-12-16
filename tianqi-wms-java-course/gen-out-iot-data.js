// 生成出库单/明细/分配、运单/明细、IoT 系列假数据
const fs = require('fs');
const pad = (n, w = 3) => String(n).padStart(w, '0');
const ID = (prefix, n) => `${prefix}${'0'.repeat(16)}${pad(n)}`;
const WH = n => ID('WH', n);
const OW = n => ID('OW', n);
const PD = n => ID('PD', n);
const ZN = n => ID('ZN', n);
const LOC = n => `TEST-LOC-${pad(n)}`;
const BATCH = n => `BATCH-${pad(n)}`;
const OUT = n => `OUT${pad(n)}0000000000000000`;
const OI = n => `OI${pad(n)}0000000000000000`;
const OA = n => `OA${pad(n)}0000000000000000`;
const SH = n => `SH${pad(n)}0000000000000000`;
const SD = n => `SD${pad(n)}0000000000000000`;
const IV = n => `IV${pad(n)}0000000000000000`;
const CR = n => ID('CR', n);
const PM = n => ID('PM', n);

const N = 20;
let sql = `-- ============================================================
-- 天启WMS 出库/运单/IoT 演示数据（明显的测试数据风格，严格关联）
-- 生成时间: 2026-12-14
-- ============================================================
SET FOREIGN_KEY_CHECKS = 0;
`;

// ---- 出库单 20 条 ----
const outStatuses = ['CREATED', 'ALLOCATED', 'PICKING', 'PICKED', 'PACKED', 'SHIPPED', 'ALLOCATED_FAILED'];
const outTypes = ['NORMAL', 'URGENT', 'RETURN'];
const outSources = ['OMS', 'TMS', 'WMS'];
let rows = [];
for (let i = 1; i <= N; i++) {
  const st = outStatuses[(i - 1) % outStatuses.length];
  const tp = outTypes[(i - 1) % outTypes.length];
  const src = outSources[(i - 1) % outSources.length];
  const qty = 30 + i * 10;
  const day = pad(1 + (i % 20), 2);
  const actual = (st === 'SHIPPED') ? `'2026-12-${day} 16:00:00'` : 'NULL';
  const createdWaybill = (st === 'PACKED' || st === 'SHIPPED') ? '1' : '0';
  rows.push(`('${OUT(i)}','admin',NOW(),'admin',NOW(),'A01','TEST-OUT-${pad(i)}','${tp}','${src}','SRC-OUT-${pad(i)}','${WH(i)}','${OW(i)}','CUST-${pad(i)}','2026-12-${day} 14:00:00',${actual},${qty},2,${qty * 2},${(qty * 0.05).toFixed(2)},'TEST-CAR-${pad(i)}','测试收货人${pad(i)}','2026-12-${day} 15:00:00','测试收货地址${pad(i)}号','测试联系人${pad(i)}','${st}','测试出库备注${pad(i)}','${`WV${pad(i)}0000000000000000`}','${createdWaybill}','NORMAL','测试省${pad(i)}','测试市${pad(i)}','测试区${pad(i)}','测试区域${pad(i)}',0)`);
}
sql += `\nINSERT INTO wms_out_orders
(id, create_by, create_time, update_by, update_time, sys_org_code, order_no, order_type, order_source, order_source_no, warehouse_id, owner_id, customer_id, expected_ship_time, actual_ship_time, total_quantity, total_sku, total_weight, total_volume, carrier_code, consignee, shipping_time, shipping_address, contact, status, remark, wave_id, created_waybill, shipment_strategy, shipping_province, shipping_city, shipping_county, region, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 出库单明细 20 条 ----
const itemStatuses = ['CREATED', 'ALLOCATED', 'PICKED', 'PACKED', 'SHIPPED'];
rows = [];
for (let i = 1; i <= N; i++) {
  const st = itemStatuses[(i - 1) % itemStatuses.length];
  const qty = 30 + i * 10;
  const alloc = st === 'CREATED' ? 0 : qty;
  const picked = (st === 'PICKED' || st === 'PACKED' || st === 'SHIPPED') ? qty : 0;
  const packed = (st === 'PACKED' || st === 'SHIPPED') ? qty : 0;
  rows.push(`('${OI(i)}','admin',NOW(),'admin',NOW(),'A01','${OUT(i)}','${PD(i)}',${qty},${alloc},${picked},${packed},'${BATCH(i)}',DATE_ADD(CURDATE(), INTERVAL ${60 + i * 5} DAY),'${st}',0)`);
}
sql += `\nINSERT INTO wms_out_orders_items
(id, create_by, create_time, update_by, update_time, sys_org_code, order_id, sku_id, expected_quantity, allocated_quantity, picked_quantity, packed_quantity, batch_number, expiry_date, status, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 出库分配 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  const qty = 30 + i * 10;
  rows.push(`('${OA(i)}','admin',NOW(),'admin',NOW(),'A01','${OUT(i)}','${OI(i)}','${PD(i)}','${LOC(i)}','${BATCH(i)}','BOX-${pad(i)}',${qty},${i % 2 === 0 ? qty : 0},'${IV(i)}','${i % 2 === 0 ? 'PICKED' : 'ALLOCATED'}',0)`);
}
sql += `\nINSERT INTO wms_out_orders_allocation
(id, create_by, create_time, update_by, update_time, sys_org_code, order_id, order_item_id, sku_id, location_code, batch_number, container_code, allocated_quantity, picked_quantity, inventory_id, status, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 运单 20 条 ----
const shipStatuses = ['CREATED', 'PACKED', 'SHIPPED', 'DELIVERED', 'CANCELED'];
const shipTypes = ['EXPRESS', 'LTL', 'FTL'];
rows = [];
for (let i = 1; i <= N; i++) {
  const st = shipStatuses[(i - 1) % shipStatuses.length];
  const tp = shipTypes[(i - 1) % shipTypes.length];
  const day = pad(1 + (i % 20), 2);
  const depart = (st === 'SHIPPED' || st === 'DELIVERED') ? `'2026-12-${day} 16:30:00'` : 'NULL';
  const arrive = st === 'DELIVERED' ? `'2026-12-${day} 20:00:00'` : 'NULL';
  rows.push(`('${SH(i)}','admin',NOW(),'admin',NOW(),'A01','TEST-SHIP-${pad(i)}','${OUT(i)}','${`WV${pad(i)}0000000000000000`}','${tp}','${CR(i)}','TRACK-${pad(i)}','${PM(i)}',${(50 + i).toFixed(1)},'KG',60,40,40,'CM',0.096,'CBM',2,'测试发货地址${pad(i)}号','测试收货地址${pad(i)}号','测试联系人${pad(i)}','2026-12-${day} 21:00:00',${depart},${arrive},'${st}','测试打包员${pad(i)}','测试发货员${pad(i)}',NULL,0)`);
}
sql += `\nINSERT INTO wms_shipment
(id, create_by, create_time, update_by, update_time, sys_org_code, shipment_no, order_id, wave_id, shipment_type, carrier_id, tracking_no, packaging_id, total_weight, weight_unit, size_length, size_width, size_height, size_unit, total_volume, volume_unit, package_count, from_address, to_address, contact, estimated_arrival, actual_departure, actual_arrival, status, packer_id, shipper_id, waybill_pdf, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 运单明细 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  rows.push(`('${SD(i)}','admin',NOW(),'admin',NOW(),'A01','${SH(i)}','${OUT(i)}','${OI(i)}','${PD(i)}',${30 + i * 10},0)`);
}
sql += `\nINSERT INTO wms_shipment_detail
(id, create_by, create_time, update_by, update_time, sys_org_code, shipment_id, order_id, order_item_id, sku_id, quantity, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ============== IoT ==============
// ---- IoT 产品 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  rows.push(`('${ID('IP', i)}','测试物联网产品${pad(i)}','TEST-IOT-P${pad(i)}',NOW(),'admin',NOW(),'测试物联网产品描述${pad(i)}','password','direct','ethernet',NULL,'A01',0)`);
}
sql += `\nINSERT INTO wms_iot_product
(id, product_name, product_code, create_time, create_by, update_time, product_desc, auth_type, node_type, network_mode, image_url, sys_org_code, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- IoT 物模型 20 条 ----
const modelTypes = ['temperature', 'humidity', 'light', 'smoke', 'door'];
const units = ['℃', '%RH', 'lux', 'ppm', 'state'];
rows = [];
for (let i = 1; i <= N; i++) {
  const t = modelTypes[(i - 1) % modelTypes.length];
  const u = units[(i - 1) % units.length];
  rows.push(`('${ID('IM', i)}','测试物模型${pad(i)}','TEST-MODEL-${pad(i)}','${t}','TEST-IOT-P${pad(i)}','read',0,NULL,'测试物模型描述${pad(i)}','admin',NOW(),NOW(),'${u}','A01',0)`);
}
sql += `\nINSERT INTO wms_iot_product_model
(id, model_name, code, type, product_code, command, need_extra_arg, arg_type, model_desc, create_by, create_time, update_time, unit, sys_org_code, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- IoT 设备 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  const status = i % 3 === 0 ? 0 : 1;
  rows.push(`('${ID('ID', i)}','测试设备${pad(i)}','TEST-DEV-${pad(i)}','TEST-IOT-P${pad(i)}','1','测试设备备注${pad(i)}','admin',NOW(),'admin',NOW(),'测试物联网产品${pad(i)}',${status},'TEST-WH-${pad(i)}','测试仓库${pad(i)}','192.168.1.${100 + i}','A01',0)`);
}
sql += `\nINSERT INTO wms_iot_device
(id, device_name, device_code, product_code, is_enable, remark, create_by, create_time, update_by, update_time, product_name, device_status, warehouse_code, warehouse_name, ip_addr, sys_org_code, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- IoT 监控配置 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  const u = units[(i - 1) % units.length];
  rows.push(`('${ID('MC', i)}','admin',NOW(),'admin',NOW(),'A01','TEST-IOT-P${pad(i)}','测试物联网产品${pad(i)}','TEST-DEV-${pad(i)}','测试设备${pad(i)}','TEST-MODEL-${pad(i)}','测试物模型${pad(i)}','${u}',0)`);
}
sql += `\nINSERT INTO wms_iot_monitor_config
(id, create_by, create_time, update_by, update_time, sys_org_code, product_code, product_name, device_code, device_name, model_code, model_name, unit, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- IoT 告警规则 20 条 ----
const levels = ['INFO', 'WARN', 'ERROR', 'CRITICAL'];
rows = [];
for (let i = 1; i <= N; i++) {
  const lv = levels[(i - 1) % levels.length];
  const th = (20 + i * 2).toFixed(1);
  rows.push(`('${ID('AR', i)}','admin',NOW(),'admin',NOW(),'A01','测试告警规则${pad(i)}','TEST-IOT-P${pad(i)}','测试物联网产品${pad(i)}','TEST-DEV-${pad(i)}','测试设备${pad(i)}','TEST-MODEL-${pad(i)}','测试物模型${pad(i)}','${lv}','>=',${th},'60','300','1','测试通知方式${pad(i)}',0,'测试仓库${pad(i)}')`);
}
sql += `\nINSERT INTO wms_iot_alert_rule
(id, create_by, create_time, update_by, update_time, sys_org_code, alert_name, product_code, product_name, device_code, device_name, model_code, model_name, alert_level, operator, threshold, cycle, ignore_duration, is_enable, notify_type, tenant_id, warehouse_name)
VALUES\n${rows.join(',\n')};\n`;

// ---- IoT 告警日志 20 条 ----
const procStatuses = ['PENDING', 'PROCESSING', 'PROCESSED'];
rows = [];
for (let i = 1; i <= N; i++) {
  const lv = levels[(i - 1) % levels.length];
  const ps = procStatuses[(i - 1) % procStatuses.length];
  const day = pad(1 + (i % 20), 2);
  const ptime = ps === 'PROCESSED' ? `'2026-12-${day} 12:00:00'` : 'NULL';
  const plan = ps === 'PENDING' ? 'NULL' : `'测试处理方案${pad(i)}'`;
  rows.push(`('${ID('AL', i)}','admin',NOW(),'admin',NOW(),'A01','${ID('AR', i)}','测试告警规则${pad(i)}','测试告警规则信息${pad(i)}','${lv}','TEST-DEV-${pad(i)}','测试设备${pad(i)}',${(25 + i * 2).toFixed(1)},'${ps}',${ptime},${plan},'2026-12-${day} 11:00:00','测试通知信息${pad(i)}','测试告警备注${pad(i)}','测试物联网产品${pad(i)}','测试仓库${pad(i)}','TEST-MODEL-${pad(i)}','TEST-IOT-P${pad(i)}',0)`);
}
sql += `\nINSERT INTO wms_iot_alert_log
(id, create_by, create_time, update_by, update_time, sys_org_code, rule_id, rule_name, rule_info, alert_level, device_code, device_name, alert_data, process_status, process_time, process_plan, alert_time, notify_info, remark, product_name, warehouse_name, model_code, product_code, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

sql += `\nSET FOREIGN_KEY_CHECKS = 1;\n`;

fs.writeFileSync('db/demo-data-03-out-iot.sql', sql);
console.log('已生成 db/demo-data-03-out-iot.sql');

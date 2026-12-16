// 生成业务单据假数据 SQL（入库单/明细、库存、流水、波次、任务、缺货）
const fs = require('fs');
const pad = (n, w = 3) => String(n).padStart(w, '0');
// ID 统一 21 位：2位前缀 + 16个0 + 3位序号，与基础表 SQL 完全一致
const ID = (prefix, n) => `${prefix}${'0'.repeat(16)}${pad(n)}`;
const WH = n => ID('WH', n);
const OW = n => ID('OW', n);
const PD = n => ID('PD', n);
const ZN = n => ID('ZN', n);
const LC = n => ID('LC', n);
const LOC = n => `TEST-LOC-${pad(n)}`;
const BATCH = n => `BATCH-${pad(n)}`;

const N = 20;
let sql = `-- ============================================================
-- 天启WMS 业务单据演示数据（明显的测试数据风格，严格关联）
-- 生成时间: 2026-12-14
-- ============================================================
SET FOREIGN_KEY_CHECKS = 0;
`;

// ---- 入库单 20 条 ----
const inStatuses = ['INITIAL', 'APPROVED', 'RECEIVING', 'RECEIVED', 'PUTAWAYING', 'PUTAWAYED', 'REJECTED'];
const inTypes = ['PURCHASE_IN', 'FBA_RETURN_IN', 'OTHER_IN'];
let rows = [];
for (let i = 1; i <= N; i++) {
  const st = inStatuses[(i - 1) % inStatuses.length];
  const tp = inTypes[(i - 1) % inTypes.length];
  const wh = WH(i);
  const ow = OW(i);
  const exp = 100 + i * 10;
  const recv = st === 'INITIAL' || st === 'APPROVED' ? 0 : exp;
  const shelved = (st === 'PUTAWAYED') ? exp : (st === 'PUTAWAYING' ? Math.floor(exp / 2) : 0);
  const defective = st === 'REJECTED' ? exp : 0;
  const day = pad(1 + (i % 20), 2);
  rows.push(`('IN${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','TEST-IN-${pad(i)}','${tp}','SRC-${pad(i)}','${ow}','2026-12-${day} 09:00:00','${st}','测试入库备注${pad(i)}',${exp},${recv},${shelved},${defective},'${wh}',0)`);
}
sql += `\nINSERT INTO wms_stock_in_orders
(id, create_by, create_time, update_by, update_time, sys_org_code, order_number, order_type, source_number, owner_id, expected_arrival_time, status, remarks, total_expected_quantity, total_received_quantity, total_shelved_quantity, total_defective_quantity, warehouse_id, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 入库单明细 20 条 ----
const itemStatuses = ['INITIAL', 'RECEIVING', 'RECEIVED', 'PUTAWAYED'];
rows = [];
for (let i = 1; i <= N; i++) {
  const st = itemStatuses[(i - 1) % itemStatuses.length];
  const exp = 100 + i * 10;
  const recv = st === 'INITIAL' ? 0 : exp;
  const shelved = st === 'PUTAWAYED' ? exp : 0;
  rows.push(`('II${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','IN${pad(i)}0000000000000000','${PD(i)}',${exp},${recv},${shelved},0,'测试明细备注${pad(i)}','${st}',0)`);
}
sql += `\nINSERT INTO wms_stock_in_order_items
(id, create_by, create_time, update_by, update_time, sys_org_code, order_id, product_id, expected_quantity, received_quantity, shelved_quantity, defective_quantity, remarks, status, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 库存 20 条（关联真实商品/储位/货主/仓库） ----
// expiry_date 覆盖已过期/临期/正常三种，供库存预警接口使用
rows = [];
for (let i = 1; i <= N; i++) {
  const stock = 50 + i * 20;
  const alloc = i % 3 === 0 ? 10 : 0;
  const avail = stock - alloc;
  let expiry;
  if (i <= 5) expiry = `DATE_SUB(CURDATE(), INTERVAL ${10 * i} DAY)`;        // 已过期
  else if (i <= 10) expiry = `DATE_ADD(CURDATE(), INTERVAL ${3 * (i - 5)} DAY)`; // 临期 0-30天
  else expiry = `DATE_ADD(CURDATE(), INTERVAL ${60 + i * 5} DAY)`;           // 正常
  rows.push(`('IV${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','${PD(i)}','${LOC(i)}','BOX-${pad(i)}',${stock},${alloc},${avail},'${BATCH(i)}',NOW(),${expiry},'${OW(i)}','1','${WH(i)}',0)`);
}
sql += `\nINSERT INTO wms_inventory
(id, create_by, create_time, update_by, update_time, sys_org_code, product_id, location_code, container_code, stock_quantity, allocated_quantity, available_quantity, batch_number, stock_in_time, expiry_date, owner_id, is_sellable, warehouse_id, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 库存流水 20 条 ----
const transTypes = ['RECEIVING', 'PUTAWAY', 'PICKING', 'OUTBOUND'];
rows = [];
for (let i = 1; i <= N; i++) {
  const tp = transTypes[(i - 1) % transTypes.length];
  const qty = 20 + i * 5;
  const ref = tp === 'RECEIVING' || tp === 'PUTAWAY' ? `TEST-IN-${pad(i)}` : `TEST-OUT-${pad(i)}`;
  rows.push(`('IT${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','${PD(i)}','${LOC(i)}','BOX-${pad(i)}',${qty},'${tp}','${ref}','测试流水备注${pad(i)}',NOW(),'${BATCH(i)}',0)`);
}
sql += `\nINSERT INTO wms_inventory_trans
(id, create_by, create_time, update_by, update_time, sys_org_code, product_id, location_code, container_code, change_quantity, transaction_type, reference_number, remarks, transaction_time, batch_number, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 波次策略 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  const enabled = i <= 16 ? '1' : '0';
  rows.push(`('WS${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','测试波次策略${pad(i)}','TEST-STRAT-${pad(i)}',${i},1,50,1,20,10,500,'${i % 2 === 0 ? '1' : '0'}','${i % 3 === 0 ? '1' : '0'}','${i % 4 === 0 ? '1' : '0'}','TEST-ZONE-${pad(i)}','测试库区${pad(i)}',3,1,10,'${enabled}','测试策略备注${pad(i)}',0)`);
}
sql += `\nINSERT INTO wms_wave_strategy
(id, create_by, create_time, update_by, update_time, sys_org_code, strategy_name, strategy_code, priority, min_order_count, max_order_count, min_sku_items, max_sku_items, min_sku_quantity, max_sku_quantity, is_auto_execute, group_by_owner, group_by_carrier, storage_area_code, storage_area_name, max_storage_areas, min_sku_per_order, max_sku_per_order, is_enabled, remark, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 波次主表 20 条 ----
const waveStatuses = ['CREATED', 'PICKING', 'PICKED', 'PACKED', 'SHIPPED'];
rows = [];
for (let i = 1; i <= N; i++) {
  const st = waveStatuses[(i - 1) % waveStatuses.length];
  const picked = (st === 'PICKED' || st === 'PACKED' || st === 'SHIPPED') ? 100 : (st === 'PICKING' ? 40 : 0);
  rows.push(`('WV${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','TEST-WAVE-${pad(i)}','${WH(i)}','${ZN(i)}','WS${pad(i)}0000000000000000',5,2,'${st}','测试波次备注${pad(i)}',2,${picked},${picked},5,0)`);
}
sql += `\nINSERT INTO wms_wave_master
(id, create_by, create_time, update_by, update_time, sys_org_code, wave_no, warehouse_id, zone_id, wave_rule_id, total_orders, total_items, status, remark, total_skus, picked_quantity, sorting_quantity, sorting_order_quantity, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 波次SKU汇总 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  const st = (i % 2 === 0) ? 'PICKED' : 'PICKING';
  const alloc = 50 + i * 5;
  const picked = st === 'PICKED' ? alloc : Math.floor(alloc / 2);
  rows.push(`('WK${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','WV${pad(i)}0000000000000000','${PD(i)}','${OW(i)}','69000000000${pad(i)}','${LOC(i)}','${BATCH(i)}','BOX-${pad(i)}',${alloc},${picked},'${st}',0)`);
}
sql += `\nINSERT INTO wms_wave_sku_summary
(id, create_by, create_time, update_by, update_time, sys_org_code, wave_id, sku_id, owner_id, product_barcode, location_code, batch_number, container_code, allocated_quantity, picked_quantity, status, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 任务 20 条 ----
const taskTypes = ['RECEIVING_TASK', 'PUTAWAY_TASK', 'PICKING_TASK', 'PACKING_TASK'];
const taskStatuses = ['CREATED', 'ASSIGNED', 'EXECUTING', 'COMPLETED', 'CANCELED'];
rows = [];
for (let i = 1; i <= N; i++) {
  const tt = taskTypes[(i - 1) % taskTypes.length];
  const ts = taskStatuses[(i - 1) % taskStatuses.length];
  const qty = 50 + i * 5;
  const done = ts === 'COMPLETED' ? qty : (ts === 'EXECUTING' ? Math.floor(qty / 2) : 0);
  const isIn = (tt === 'RECEIVING_TASK' || tt === 'PUTAWAY_TASK');
  const srcLoc = isIn ? LOC(i) : LOC(i);
  const tgtLoc = isIn ? LOC(((i % N) + 1)) : LOC(i);
  const opTime = (ts === 'CREATED') ? 'NULL' : `'2026-12-${pad(1 + (i % 20), 2)} 10:00:00'`;
  const compTime = ts === 'COMPLETED' ? `'2026-12-${pad(1 + (i % 20), 2)} 11:30:00'` : 'NULL';
  rows.push(`('TK${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','TEST-TASK-${pad(i)}','${tt}','${ts}','${PD(i)}',${qty},${done},'${srcLoc}','${tgtLoc}','BOX-${pad(i)}','BOX-${pad(((i % N) + 1))}','测试操作员${pad(i)}',${opTime},${compTime},${isIn ? `'IN${pad(i)}0000000000000000'` : 'NULL'},${isIn ? `'II${pad(i)}0000000000000000'` : 'NULL'},${isIn ? 'NULL' : `'WV${pad(i)}0000000000000000'`},'${BATCH(i)}',${isIn ? `DATE_ADD(CURDATE(), INTERVAL ${60 + i * 5} DAY)` : 'NULL'},${isIn ? 'NULL' : `'OUT${pad(i)}0000000000000000'`},${isIn ? 'NULL' : `'WK${pad(i)}0000000000000000'`},'${WH(i)}','${WH(i)}',0)`);
}
sql += `\nINSERT INTO wms_tasks
(id, create_by, create_time, update_by, update_time, sys_org_code, task_number, task_type, task_status, product_id, quantity, completed_quantity, source_location_code, target_location_code, source_container_code, target_container_code, operator, operation_time, completed_at, stock_in_order_id, stock_in_order_item_id, wave_order_id, batch_number, expiry_date, out_order_id, wave_sku_summary_id, target_warehouse_id, source_warehouse_id, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 任务记录 20 条 ----
rows = [];
for (let i = 1; i <= N; i++) {
  const tt = taskTypes[(i - 1) % taskTypes.length];
  const isIn = (tt === 'RECEIVING_TASK' || tt === 'PUTAWAY_TASK');
  const qty = 20 + i * 3;
  rows.push(`('TR${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','TEST-TASK-${pad(i)}','${tt}','${PD(i)}',${qty},'${LOC(i)}','${LOC(((i % N) + 1))}','BOX-${pad(i)}','BOX-${pad(((i % N) + 1))}','测试操作员${pad(i)}','2026-12-${pad(1 + (i % 20), 2)} 10:30:00',${isIn ? `'IN${pad(i)}0000000000000000'` : 'NULL'},${isIn ? `'II${pad(i)}0000000000000000'` : 'NULL'},${isIn ? 'NULL' : `'WV${pad(i)}0000000000000000'`},'SELLABLE','TK${pad(i)}0000000000000000','${BATCH(i)}',${isIn ? `DATE_ADD(CURDATE(), INTERVAL ${60 + i * 5} DAY)` : 'NULL'},${isIn ? 'NULL' : `'OUT${pad(i)}0000000000000000'`},${isIn ? 'NULL' : `'WK${pad(i)}0000000000000000'`},'${WH(i)}','${WH(i)}',0)`);
}
sql += `\nINSERT INTO wms_tasks_records
(id, create_by, create_time, update_by, update_time, sys_org_code, task_number, task_type, product_id, exec_quantity, source_location_code, target_location_code, source_container_code, target_container_code, operator, operation_time, stock_in_order_id, stock_in_order_item_id, wave_order_id, inventory_attribute, task_id, batch_number, expiry_date, out_order_id, wave_sku_summary_id, target_warehouse_id, source_warehouse_id, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

// ---- 缺货登记 20 条 ----
const processMethods = ['REPLENISH', 'CANCEL', 'TRANSFER', 'WAIT'];
const shortageStatuses = ['PENDING', 'PROCESSING', 'PROCESSED'];
rows = [];
for (let i = 1; i <= N; i++) {
  const st = shortageStatuses[(i - 1) % shortageStatuses.length];
  const pm = processMethods[(i - 1) % processMethods.length];
  const ptime = st === 'PROCESSED' ? `'2026-12-${pad(1 + (i % 20), 2)} 15:00:00'` : 'NULL';
  const proc = st === 'PENDING' ? 'NULL' : `'测试处理人${pad(i)}'`;
  const remark = st === 'PENDING' ? 'NULL' : `'测试处理备注${pad(i)}'`;
  rows.push(`('SR${pad(i)}0000000000000000','admin',NOW(),'admin',NOW(),'A01','WV${pad(i)}0000000000000000','WK${pad(i)}0000000000000000','TK${pad(i)}0000000000000000','${PD(i)}','${LOC(i)}','${BATCH(i)}',${5 + i},'${st}','${pm}',${proc},${ptime},${remark},0)`);
}
sql += `\nINSERT INTO wms_shortage_registration
(id, create_by, create_time, update_by, update_time, sys_org_code, wave_id, wave_sku_summary_id, task_id, product_id, source_location_code, batch_number, shortage_quantity, status, process_method, processor, process_time, process_remark, tenant_id)
VALUES\n${rows.join(',\n')};\n`;

sql += `\nSET FOREIGN_KEY_CHECKS = 1;\n`;

fs.writeFileSync('db/demo-data-02-biz.sql', sql);
console.log('已生成 db/demo-data-02-biz.sql');

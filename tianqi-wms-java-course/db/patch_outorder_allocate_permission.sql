-- ============================================================
-- 出库单-分配库存 按钮权限补丁
--
-- 背景：WmsOutOrdersController#allocateStock 已增加后端权限校验
--       @RequiresPermissions("outorder:wms_out_orders:allocateStock")
--       数据库中必须存在该权限记录并授权给对应角色，否则接口返回“没有权限”。
--
-- 本环境（tianqiwms）已于 2026-11-07 执行过本脚本。
-- 脚本使用 WHERE NOT EXISTS 保证可重复执行，不会产生重复数据。
-- 执行后请清除 Shiro 授权缓存（或重启服务/等待缓存过期）：
--   redis-cli DEL "shiro:cache:org.jeecg.config.shiro.ShiroRealm.authorizationCache:<用户id>"
-- ============================================================

-- 1. 新增“分配库存”按钮权限（父节点：出库单菜单 2025051909138320260）
INSERT INTO `sys_permission`
(`id`, `parent_id`, `name`, `url`, `component`, `is_route`, `component_name`, `redirect`, `menu_type`, `perms`, `perms_type`, `sort_no`, `always_show`, `icon`, `is_leaf`, `keep_alive`, `hidden`, `hide_tab`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`, `rule_flag`, `status`, `internal_or_external`)
SELECT '2026110700000000001', '2025051909138320260', '分配库存', NULL, NULL, 0, NULL, NULL, 2, 'outorder:wms_out_orders:allocateStock', '1', NULL, 0, NULL, 1, 0, 0, 0, NULL, 'admin', NOW(), NULL, NULL, 0, 0, '1', 0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_permission` WHERE `perms` = 'outorder:wms_out_orders:allocateStock' AND `del_flag` = 0
);

-- 2. 授权给管理员角色（role_code = admin）
INSERT INTO `sys_role_permission`
(`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT '2026110700000000002', 'f6817f48af4fb3af11b9e8bf182f618b', '2026110700000000001', NULL, NOW(), '127.0.0.1'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` WHERE `role_id` = 'f6817f48af4fb3af11b9e8bf182f618b' AND `permission_id` = '2026110700000000001'
);

-- 3. 授权给“传智仓库管理员”角色
INSERT INTO `sys_role_permission`
(`id`, `role_id`, `permission_id`, `data_rule_ids`, `operate_date`, `operate_ip`)
SELECT '2026110700000000003', '1957732155648421890', '2026110700000000001', NULL, NOW(), '127.0.0.1'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM `sys_role_permission` WHERE `role_id` = '1957732155648421890' AND `permission_id` = '2026110700000000001'
);

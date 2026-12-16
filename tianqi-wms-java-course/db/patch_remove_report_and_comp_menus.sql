-- Remove the "统计报表" (/report) and "组件&功能" (/comp) menu trees and their relations.
-- Safe to run more than once; only rows under the two root menu ids are removed.
SET NAMES utf8mb4;

START TRANSACTION;

DROP TEMPORARY TABLE IF EXISTS tmp_remove_permission;
CREATE TEMPORARY TABLE tmp_remove_permission (
  id varchar(32) NOT NULL PRIMARY KEY
);

INSERT INTO tmp_remove_permission (id)
WITH RECURSIVE permission_tree AS (
  SELECT id
  FROM sys_permission
  WHERE id IN ('1447763172274495489', '1438108196993622018')
  UNION ALL
  SELECT p.id
  FROM sys_permission p
  INNER JOIN permission_tree t ON p.parent_id = t.id
)
SELECT DISTINCT id FROM permission_tree;

DELETE rp
FROM sys_role_permission rp
INNER JOIN tmp_remove_permission t ON rp.permission_id = t.id;

DELETE dp
FROM sys_depart_permission dp
INNER JOIN tmp_remove_permission t ON dp.permission_id = t.id;

DELETE drp
FROM sys_depart_role_permission drp
INNER JOIN tmp_remove_permission t ON drp.permission_id = t.id;

DELETE rule_row
FROM sys_permission_data_rule rule_row
INNER JOIN tmp_remove_permission t ON rule_row.permission_id = t.id;

DELETE tp
FROM sys_tenant_pack_perms tp
INNER JOIN tmp_remove_permission t ON tp.permission_id = t.id;

DELETE p
FROM sys_permission p
INNER JOIN tmp_remove_permission t ON p.id = t.id;

DROP TEMPORARY TABLE tmp_remove_permission;
COMMIT;
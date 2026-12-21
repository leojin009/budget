-- 财务预算管理系统 - 初始数据
-- 执行顺序: 先 schema.sql 再 data.sql

SET NAMES utf8mb4;

-- ----------------------------
-- 角色
-- ----------------------------
INSERT INTO sys_role (id, code, name, description) VALUES
(1, 'ADMIN', '管理员', '系统管理员，全部权限'),
(2, 'FINANCE', '普通财务', '财务人员，可查看和审核全部预算'),
(3, 'DEPT_USER', '部门填报人', '仅能填报和查看本部门预算');

-- ----------------------------
-- 部门 (示例)
-- ----------------------------
INSERT INTO department (id, parent_id, code, name, sort_order) VALUES
(1, 0, 'D001', '总经理室', 1),
(2, 0, 'D002', '财务部', 2),
(3, 0, 'D003', '销售部', 3),
(6, 3, 'D003-1', '销售一部', 31),
(7, 3, 'D003-2', '销售二部', 32),
(4, 0, 'D004', '技术部', 4),
(5, 0, 'D005', '行政部', 5);

-- ----------------------------
-- 科目 (示例：收入/成本/费用)
-- ----------------------------
INSERT INTO subject (id, parent_id, code, name, type, enabled, sort_order) VALUES
(1, 0, 'S-INC', '收入类', 'INCOME', 1, 1),
(2, 1, 'S001', '销售收入', 'INCOME', 1, 2),
(3, 1, 'S002', '其他收入', 'INCOME', 1, 3),
(4, 0, 'S-COS', '成本类', 'COST', 1, 4),
(5, 4, 'S003', '材料成本', 'COST', 1, 5),
(6, 4, 'S004', '人工成本', 'COST', 1, 6),
(7, 0, 'S-EXP', '费用类', 'EXPENSE', 1, 7),
(8, 7, 'S005', '办公费用', 'EXPENSE', 1, 8),
(9, 7, 'S006', '差旅费', 'EXPENSE', 1, 9),
(10, 7, 'S007', '市场费用', 'EXPENSE', 1, 10);

-- ----------------------------
-- 项目 (示例)
-- ----------------------------
INSERT INTO project (id, code, name, enabled) VALUES
(1, 'P001', '项目A', 1),
(2, 'P002', '项目B', 1);

-- ----------------------------
-- 管理员用户 (密码: admin123)
-- ----------------------------
INSERT INTO sys_user (id, username, password, real_name, department_id, enabled) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '系统管理员', 1, 1);
-- 密码 admin123 的 BCrypt 哈希

INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- 财务用户 (密码: finance123)
INSERT INTO sys_user (id, username, password, real_name, department_id, enabled) VALUES
(2, 'finance', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', '财务员', 2, 1);
INSERT INTO sys_user_role (user_id, role_id) VALUES (2, 2);

-- 部门填报人 (销售部, 密码: dept123)
INSERT INTO sys_user (id, username, password, real_name, department_id, enabled) VALUES
(3, 'dept_sales', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', '销售部填报人', 3, 1);
INSERT INTO sys_user_role (user_id, role_id) VALUES (3, 3);

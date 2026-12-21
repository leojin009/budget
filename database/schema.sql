-- 财务预算管理系统 - 数据库表结构 (MySQL 8)
-- 执行前请先创建数据库: CREATE DATABASE budget_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; USE budget_system;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 角色表
-- ----------------------------
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  code        VARCHAR(50)  NOT NULL COMMENT '角色编码 ADMIN/FINANCE/DEPT_USER',
  name        VARCHAR(100) NOT NULL COMMENT '角色名称',
  description VARCHAR(255) DEFAULT NULL,
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- ----------------------------
-- 用户表
-- ----------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  username     VARCHAR(64)  NOT NULL COMMENT '登录名',
  password     VARCHAR(255) NOT NULL COMMENT '密码(BCrypt)',
  real_name    VARCHAR(100) DEFAULT NULL COMMENT '真实姓名',
  department_id BIGINT      DEFAULT NULL COMMENT '所属部门ID，部门填报人仅能看本部门',
  enabled      TINYINT(1)   DEFAULT 1 COMMENT '1启用 0禁用',
  created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT(1)   DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_department (department_id),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ----------------------------
-- 用户角色关联表
-- ----------------------------
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
  id      BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联';

-- ----------------------------
-- 部门表
-- ----------------------------
DROP TABLE IF EXISTS department;
CREATE TABLE department (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  parent_id   BIGINT       DEFAULT 0 COMMENT '父部门ID，0为顶级',
  code        VARCHAR(50)  NOT NULL COMMENT '部门编码',
  name        VARCHAR(100) NOT NULL COMMENT '部门名称',
  sort_order  INT          DEFAULT 0,
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT(1)   DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code),
  KEY idx_parent (parent_id),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='部门表';

-- ----------------------------
-- 科目表 (收入/成本/费用)
-- ----------------------------
DROP TABLE IF EXISTS subject;
CREATE TABLE subject (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  parent_id   BIGINT       DEFAULT 0 COMMENT '父科目ID，0为顶级',
  code        VARCHAR(50)  NOT NULL COMMENT '科目编码',
  name        VARCHAR(100) NOT NULL COMMENT '科目名称',
  type        VARCHAR(20)  NOT NULL COMMENT 'INCOME/COST/EXPENSE',
  enabled     TINYINT(1)   DEFAULT 1,
  sort_order  INT          DEFAULT 0,
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT(1)   DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code),
  KEY idx_parent (parent_id),
  KEY idx_type (type),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='科目表';

-- ----------------------------
-- 项目表
-- ----------------------------
DROP TABLE IF EXISTS project;
CREATE TABLE project (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  code        VARCHAR(50)  NOT NULL COMMENT '项目编码',
  name        VARCHAR(200) NOT NULL COMMENT '项目名称',
  enabled     TINYINT(1)   DEFAULT 1,
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT(1)   DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目表';

-- ----------------------------
-- 预算计划表 (年度/月度、部门、科目、项目、类型、金额)
-- ----------------------------
DROP TABLE IF EXISTS budget_plan;
CREATE TABLE budget_plan (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  budget_year   INT           NOT NULL COMMENT '预算年度',
  budget_month  INT           DEFAULT NULL COMMENT '月度预算时填写1-12，年度预算可为NULL表示全年',
  department_id BIGINT        NOT NULL,
  subject_id    BIGINT        NOT NULL,
  project_id    BIGINT        DEFAULT NULL COMMENT '可选',
  budget_type   VARCHAR(20)   NOT NULL COMMENT 'INCOME/COST/EXPENSE',
  amount        DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '预算金额',
  remark        VARCHAR(500)  DEFAULT NULL,
  created_by    BIGINT        DEFAULT NULL,
  created_at    DATETIME      DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT(1)    DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_year_month (budget_year, budget_month),
  KEY idx_department (department_id),
  KEY idx_subject (subject_id),
  KEY idx_project (project_id),
  KEY idx_type (budget_type),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预算计划表';

-- ----------------------------
-- 预算执行表 (实际发生)
-- ----------------------------
DROP TABLE IF EXISTS budget_execution;
CREATE TABLE budget_execution (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  exec_year     INT           NOT NULL,
  exec_month    INT           NOT NULL COMMENT '1-12',
  department_id BIGINT        NOT NULL,
  subject_id    BIGINT        NOT NULL,
  project_id    BIGINT        DEFAULT NULL,
  actual_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '实际发生金额',
  remark        VARCHAR(500)  DEFAULT NULL,
  created_by    BIGINT        DEFAULT NULL,
  created_at    DATETIME      DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT(1)    DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_year_month (exec_year, exec_month),
  KEY idx_department (department_id),
  KEY idx_subject (subject_id),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预算执行表';

SET FOREIGN_KEY_CHECKS = 1;

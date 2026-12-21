# 财务预算管理系统

企业级财务预算管理 Web 系统，支持预算编制、执行录入、报表分析、可视化大屏及 Excel/PDF 导出。

## 技术栈

- **前端**: Vue 3 + Vite + TypeScript + Element Plus + ECharts + Pinia + Vue Router
- **后端**: Java 17 + Spring Boot 3.x + Spring Security + JWT + MyBatis-Plus
- **数据库**: MySQL 8

## 目录结构

```
budget/
├── frontend/     # Vue 3 前端
├── backend/      # Spring Boot 后端
├── database/     # 数据库脚本
│   ├── schema.sql
│   └── data.sql
└── README.md
```

## 快速开始

### 1. 数据库

创建数据库并执行脚本（顺序不可颠倒）：

```sql
CREATE DATABASE budget_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE budget_system;
-- 执行 database/schema.sql
-- 执行 database/data.sql
```

### 2. 后端

修改 `backend/src/main/resources/application.yml` 中的数据库连接（如需要）：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/budget_system?...
    username: root
    password: root
```

启动后端：

```bash
cd backend
mvn spring-boot:run
```

后端服务地址: http://localhost:8080  
接口文档 (Swagger): http://localhost:8080/api/swagger-ui.html

### 3. 前端

```bash
cd frontend
npm install
npm run dev
```

前端开发地址: http://localhost:5173  
前端通过 Vite 代理将 `/api` 转发到后端，无需单独配置 CORS。

### 4. 默认账号

| 用户名   | 密码      | 角色说明   |
|----------|-----------|------------|
| admin    | admin123  | 管理员     |
| finance  | finance123| 普通财务   |
| dept_sales | dept123 | 部门填报人（销售部） |

首次启动时，后端会自动将 `admin` 的密码重置为 `admin123`，确保可登录。

## 功能说明

- **登录与权限**: JWT 登录，角色：管理员 / 普通财务 / 部门填报人（仅本部门数据）
- **基础数据**: 部门、科目（收入/成本/费用）、项目 CRUD
- **预算编制**: 年度/月度预算，按部门、科目、类型填报
- **预算执行**: 录入实际发生金额，系统自动计算执行率、差异额、差异率
- **报表分析**: 预算汇总表、预算 vs 实际对比表、部门执行排行、费用结构分析
- **可视化大屏**: 预算总览、执行率趋势图、费用占比饼图、各部门执行柱状图
- **导出**: 报表支持导出 Excel；预算 vs 实际支持导出 PDF

## 接口文档

启动后端后访问: http://localhost:8080/api/swagger-ui.html

## 生产部署

- **后端**: `cd backend && mvn package`，运行 `java -jar target/budget-system-1.0.0.jar`
- **前端**: `cd frontend && npm run build`，将 `dist` 部署到 Nginx 等静态服务器，并配置 `/api` 反向代理到后端服务


## 联系

- **邮箱**: jinlb@qq.com
- **微信**: leojin009
- **打赏**: 如果这个项目对你有帮助，欢迎请作者喝杯咖啡 ☕

  ![打赏码](docs/reward-qr.jpg)

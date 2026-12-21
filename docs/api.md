# 财务预算管理系统 API 说明

基础路径: `/api`（如 http://localhost:8080/api）

统一响应格式: `{ "code": 200, "message": "success", "data": ... }`  
列表分页: `data` 为 `{ "total": number, "list": [] }`

请求头: 除登录外需携带 `Authorization: Bearer <token>`

## 认证

- `POST /auth/login`  Body: `{ "username", "password" }`  → 返回 `{ token, userInfo }`
- `GET /auth/me`  → 返回当前用户信息

## 基础数据

- `GET /departments`  分页参数: pageNum, pageSize, code, name
- `GET /departments/list`  全部部门（含 `parentId`，0 为顶级；树形由前端拼装）
- `GET /departments/:id`  `POST /departments`  `PUT /departments/:id`  `DELETE /departments/:id`

- `GET /subjects`  分页 + code, name, type (INCOME/COST/EXPENSE)
- `GET /subjects/list`  `GET /subjects/list-by-type?type=`（科目含 `parentId`，0 为顶级；树形由前端拼装）
- `GET/POST/PUT/DELETE /subjects/:id`

- `GET /projects`  分页 + code, name
- `GET /projects/list`  `GET/POST/PUT/DELETE /projects/:id`

## 预算与执行

- `GET /budget-plans`  分页 + year, month, departmentId, subjectId, budgetType  
  **departmentId / subjectId**：传某一节点时，查询其**自身及全部下级**部门/科目范围内的数据（与数据权限叠加取交集）。
- `GET/POST/PUT/DELETE /budget-plans/:id`

- `GET /budget-executions`  分页 + year, month, departmentId, subjectId（同上，子树范围）
- `GET/POST/PUT/DELETE /budget-executions/:id`

## 报表

- `GET /reports/budget-summary`  params: year, month, departmentId, subjectId, budgetType
- `GET /reports/budget-vs-actual`  params: year, month, departmentId, subjectId
- `GET /reports/department-rank`  params: year, month, departmentId
- `GET /reports/expense-structure`  params: year, month, departmentId, subjectId

## 大屏

- `GET /dashboard/overview?year=`
- `GET /dashboard/trend?year=`
- `GET /dashboard/department-rank`  params: year, month, departmentId
- `GET /dashboard/expense-structure`  params: year, month, departmentId, subjectId

## 导出（GET，同报表参数，返回文件流）

- `GET /export/budget-summary`  Excel
- `GET /export/budget-vs-actual`  Excel
- `GET /export/budget-vs-actual/pdf`  PDF
- `GET /export/department-rank`  Excel
- `GET /export/expense-structure`  Excel

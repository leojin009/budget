import request from '@/utils/request'
import { downloadImportTemplate } from '@/api/exportApi'
import type { PageResult } from '@/api/department'

export interface ImportResult {
  success: number
  fail: number
  errors: string[]
}

export interface BudgetPlan {
  id?: number
  budgetYear: number
  budgetMonth?: number
  departmentId: number
  subjectId: number
  projectId?: number
  budgetType: string
  amount: number
  remark?: string
  departmentName?: string
  subjectName?: string
  projectName?: string
}

export function getBudgetPlanPage(params: {
  pageNum: number
  pageSize: number
  year?: number
  month?: number
  departmentId?: number
  subjectId?: number
  budgetType?: string
}) {
  return request.get<PageResult<BudgetPlan>>('/budget-plans', { params })
}

export function getBudgetPlanById(id: number) {
  return request.get<BudgetPlan>(`/budget-plans/${id}`)
}

export function createBudgetPlan(data: BudgetPlan) {
  return request.post('/budget-plans', data)
}

export function updateBudgetPlan(id: number, data: BudgetPlan) {
  return request.put(`/budget-plans/${id}`, data)
}

export function deleteBudgetPlan(id: number) {
  return request.delete(`/budget-plans/${id}`)
}

export function downloadBudgetPlanImportTemplate() {
  return downloadImportTemplate('/budget-plans/import/template', '预算编制导入模板.xlsx')
}

export function importBudgetPlans(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  return request.post<ImportResult>('/budget-plans/import', fd)
}

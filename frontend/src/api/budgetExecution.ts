import request from '@/utils/request'
import { downloadImportTemplate } from '@/api/exportApi'
import type { PageResult } from '@/api/department'
import type { ImportResult } from '@/api/budgetPlan'

export interface BudgetExecution {
  id?: number
  execYear: number
  execMonth: number
  departmentId: number
  subjectId: number
  projectId?: number
  actualAmount: number
  remark?: string
  departmentName?: string
  subjectName?: string
  projectName?: string
}

export function getBudgetExecutionPage(params: {
  pageNum: number
  pageSize: number
  year?: number
  month?: number
  departmentId?: number
  subjectId?: number
}) {
  return request.get<PageResult<BudgetExecution>>('/budget-executions', { params })
}

export function getBudgetExecutionById(id: number) {
  return request.get<BudgetExecution>(`/budget-executions/${id}`)
}

export function createBudgetExecution(data: BudgetExecution) {
  return request.post('/budget-executions', data)
}

export function updateBudgetExecution(id: number, data: BudgetExecution) {
  return request.put(`/budget-executions/${id}`, data)
}

export function deleteBudgetExecution(id: number) {
  return request.delete(`/budget-executions/${id}`)
}

export function downloadBudgetExecutionImportTemplate() {
  return downloadImportTemplate('/budget-executions/import/template', '预算执行导入模板.xlsx')
}

export function importBudgetExecutions(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  return request.post<ImportResult>('/budget-executions/import', fd)
}

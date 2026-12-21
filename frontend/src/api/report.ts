import request from '@/utils/request'

export interface BudgetSummaryVO {
  nodeType?: string
  name?: string
  nodeId?: string
  departmentId?: number
  departmentName?: string
  subjectId?: number
  subjectName?: string
  totalAmount: number
  children?: BudgetSummaryVO[]
}

export interface BudgetVsActualVO {
  nodeType?: string
  name?: string
  nodeId?: string
  departmentId?: number
  departmentName?: string
  subjectId?: number
  subjectName?: string
  budgetAmount: number
  actualAmount: number
  executionRate: number
  varianceAmount: number
  varianceRate: number
  children?: BudgetVsActualVO[]
}

export interface DepartmentRankVO {
  departmentId: number
  departmentName: string
  totalBudget: number
  totalActual: number
  executionRate: number
  rank?: number | null
  children?: DepartmentRankVO[]
}

export interface ExpenseStructureVO {
  subjectId: number
  subjectName: string
  type: string
  amount: number
  percentage: number
  children?: ExpenseStructureVO[]
}

export type ReportCommonParams = {
  year?: number
  month?: number
  departmentId?: number
  subjectId?: number
}

export function getBudgetSummary(params?: ReportCommonParams & { budgetType?: string }) {
  return request.get<BudgetSummaryVO[]>('/reports/budget-summary', { params })
}

export function getBudgetVsActual(params?: ReportCommonParams) {
  return request.get<BudgetVsActualVO[]>('/reports/budget-vs-actual', { params })
}

export function getDepartmentRank(params?: ReportCommonParams) {
  return request.get<DepartmentRankVO[]>('/reports/department-rank', { params })
}

export function getExpenseStructure(params?: ReportCommonParams) {
  return request.get<ExpenseStructureVO[]>('/reports/expense-structure', { params })
}

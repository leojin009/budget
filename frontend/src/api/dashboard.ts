import request from '@/utils/request'
import type { DepartmentRankVO, ExpenseStructureVO } from '@/api/report'

export interface DashboardOverviewVO {
  totalBudget: number
  totalActual: number
  executionRate: number
}

export interface DashboardTrendVO {
  year: number
  month: number
  executionRate: number
}

export function getDashboardOverview(year: number) {
  return request.get<DashboardOverviewVO>('/dashboard/overview', { params: { year } })
}

export function getDashboardTrend(year: number) {
  return request.get<DashboardTrendVO[]>('/dashboard/trend', { params: { year } })
}

export function getDashboardDepartmentRank(params?: {
  year?: number
  month?: number
  departmentId?: number
  subjectId?: number
}) {
  return request.get<DepartmentRankVO[]>('/dashboard/department-rank', { params })
}

export function getDashboardExpenseStructure(params?: {
  year?: number
  month?: number
  departmentId?: number
  subjectId?: number
}) {
  return request.get<ExpenseStructureVO[]>('/dashboard/expense-structure', { params })
}

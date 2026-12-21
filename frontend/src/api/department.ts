import request from '@/utils/request'

export interface Department {
  id?: number
  parentId?: number
  code: string
  name: string
  sortOrder?: number
}

export interface PageResult<T> {
  total: number
  list: T[]
}

export function getDepartmentPage(params: { pageNum: number; pageSize: number; code?: string; name?: string }) {
  return request.get<PageResult<Department>>('/departments', { params })
}

export function getDepartmentList() {
  return request.get<Department[]>('/departments/list')
}

export function getDepartmentById(id: number) {
  return request.get<Department>(`/departments/${id}`)
}

export function createDepartment(data: Department) {
  return request.post('/departments', data)
}

export function updateDepartment(id: number, data: Department) {
  return request.put(`/departments/${id}`, data)
}

export function deleteDepartment(id: number) {
  return request.delete(`/departments/${id}`)
}

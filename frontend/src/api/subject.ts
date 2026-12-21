import request from '@/utils/request'
import type { PageResult } from '@/api/department'

export interface Subject {
  id?: number
  parentId?: number
  code: string
  name: string
  type: string
  enabled?: number
  sortOrder?: number
}

export function getSubjectPage(params: { pageNum: number; pageSize: number; code?: string; name?: string; type?: string }) {
  return request.get<PageResult<Subject>>('/subjects', { params })
}

export function getSubjectList() {
  return request.get<Subject[]>('/subjects/list')
}

export function getSubjectListByType(type: string) {
  return request.get<Subject[]>('/subjects/list-by-type', { params: { type } })
}

export function getSubjectById(id: number) {
  return request.get<Subject>(`/subjects/${id}`)
}

export function createSubject(data: Subject) {
  return request.post('/subjects', data)
}

export function updateSubject(id: number, data: Subject) {
  return request.put(`/subjects/${id}`, data)
}

export function deleteSubject(id: number) {
  return request.delete(`/subjects/${id}`)
}

import request from '@/utils/request'
import type { PageResult } from '@/api/department'

export interface Project {
  id?: number
  code: string
  name: string
  enabled?: number
}

export function getProjectPage(params: { pageNum: number; pageSize: number; code?: string; name?: string }) {
  return request.get<PageResult<Project>>('/projects', { params })
}

export function getProjectList() {
  return request.get<Project[]>('/projects/list')
}

export function getProjectById(id: number) {
  return request.get<Project>(`/projects/${id}`)
}

export function createProject(data: Project) {
  return request.post('/projects', data)
}

export function updateProject(id: number, data: Project) {
  return request.put(`/projects/${id}`, data)
}

export function deleteProject(id: number) {
  return request.delete(`/projects/${id}`)
}

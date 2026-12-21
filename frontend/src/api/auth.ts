import request from '@/utils/request'

export interface LoginReq {
  username: string
  password: string
}

export interface UserInfo {
  id: number
  username: string
  realName: string
  departmentId: number | null
  departmentName: string | null
  roles: string[]
}

export interface LoginRes {
  token: string
  userInfo: UserInfo
}

export function login(data: LoginReq) {
  return request.post<LoginRes>('/auth/login', data)
}

export function getMe() {
  return request.get<UserInfo>('/auth/me')
}

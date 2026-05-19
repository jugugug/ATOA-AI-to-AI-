import { post } from '@/utils/http'
import type { User } from '@/types'

export interface LoginParams {
  username: string
  password: string
}

export interface RegisterParams {
  username: string
  password: string
  email: string
  phone: string
  role: 'SEEKER' | 'RECRUITER'
}

export interface AuthData {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export function login(params: LoginParams) {
  return post<AuthData>('/auth/login', params)
}

export function register(params: RegisterParams) {
  return post<AuthData>('/auth/register', params)
}

export function refreshToken(refreshTokenValue: string) {
  return post<AuthData>('/auth/refresh', { refreshToken: refreshTokenValue })
}

import { get, post } from './http'

export interface UserView {
  id: number
  username: string
  email: string
  role: 'CUSTOMER' | 'ADMIN'
}

export function login(username: string, password: string) {
  return post<UserView>('/auth/login', { username, password })
}

export function register(username: string, email: string, password: string) {
  return post<UserView>('/auth/register', { username, email, password })
}

export function logout() {
  return post<void>('/auth/logout')
}

export function fetchMe() {
  return get<UserView>('/auth/me')
}

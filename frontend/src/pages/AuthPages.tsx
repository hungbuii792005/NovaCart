import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { getApiError } from '../api/client'
import { useAuth } from '../auth/AuthContext'

function Form({ register }: { register?: boolean }) {
  const { login, register: signUp } = useAuth(); const navigate = useNavigate()
  const [email, setEmail] = useState(''); const [password, setPassword] = useState(''); const [displayName, setName] = useState(''); const [error, setError] = useState(''); const [busy, setBusy] = useState(false)
  const submit = async (event: FormEvent) => { event.preventDefault(); setError(''); setBusy(true); try { if (register) await signUp(email, password, displayName); else await login(email, password); navigate('/') } catch (error) { setError(getApiError(error, 'Thông tin không hợp lệ.')) } finally { setBusy(false) } }
  return <div className="mx-auto max-w-md rounded-2xl bg-white p-8 shadow"><h1 className="mb-6 text-2xl font-black">{register ? 'Tạo tài khoản' : 'Đăng nhập'}</h1><form onSubmit={submit} className="space-y-4">{register && <input required minLength={2} placeholder="Tên hiển thị" value={displayName} onChange={e => setName(e.target.value)} className="w-full rounded-lg border p-3" />}<input required type="email" placeholder="Email" value={email} onChange={e => setEmail(e.target.value)} className="w-full rounded-lg border p-3" /><input required minLength={8} type="password" placeholder="Mật khẩu (tối thiểu 8 ký tự)" value={password} onChange={e => setPassword(e.target.value)} className="w-full rounded-lg border p-3" />{error && <p role="alert" className="rounded bg-red-50 p-3 text-sm text-red-700">{error}</p>}<button disabled={busy} className="w-full rounded-lg bg-indigo-600 p-3 font-bold text-white disabled:opacity-50">{busy ? 'Đang xử lý…' : register ? 'Đăng ký' : 'Đăng nhập'}</button></form><p className="mt-5 text-sm text-slate-500">{register ? 'Đã có tài khoản? ' : 'Chưa có tài khoản? '}<Link className="text-indigo-700" to={register ? '/login' : '/register'}>{register ? 'Đăng nhập' : 'Đăng ký'}</Link></p></div>
}

export const LoginPage = () => <Form />
export const RegisterPage = () => <Form register />
export function ProfilePage() { const { user } = useAuth(); return <div className="rounded-2xl bg-white p-8 shadow"><h1 className="text-2xl font-black">Tài khoản</h1><p className="mt-4">Tên: {user?.displayName}</p><p>Email: {user?.email}</p><p>Vai trò: {user?.roles?.join(', ')}</p></div> }

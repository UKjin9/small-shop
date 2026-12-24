import { useEffect, useState } from 'react'

export async function api(path, method = 'GET', data) {
  const headers = { 'X-Requested-With': 'small-shop' }
  if (data) headers['Content-Type'] = 'application/json'
  let response
  try {
    response = await fetch('/api' + path, {
      method, headers, body: JSON.stringify(data),
    })
  } catch {
    throw new Error('서버에 연결할 수 없습니다. 연결 상태를 확인해 주세요.')
  }
  if (response.status === 401 && path !== '/login') {
    window.location.replace('/login?expired=1')
  }
  if (response.status === 403) {
    // 다른 탭에서 다른 유형의 회원으로 로그인한 경우
    window.location.replace('/')
  }
  const text = await response.text()
  const result = text && response.headers.get('content-type')?.includes('application/json')
    ? JSON.parse(text) : null
  if (!response.ok) throw new Error(result?.message || '서버에서 요청을 처리하지 못했습니다.')
  return result
}

// 화면 전환이나 새 요청 뒤에 도착한 이전 응답은 버린다.
export function useData(path) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  function reload() {
    // 변경이 끝난 뒤에는 새 재고와 합계가 오기 전에 이전 값으로 주문하지 않는다.
    setData(null)
    setRevision(n => n + 1)
  }

  useEffect(() => {
    let active = true
    setError('')
    api(path).then(result => {
      if (active) setData(result)
    }).catch(err => {
      if (active) setError(err.message)
    })
    return () => { active = false }
  }, [path, revision])
  return { data, error, reload }
}

export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function run(action) {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      await action()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }
  return { busy, error, run }
}

export const won = value => value.toLocaleString('ko-KR') + '원'

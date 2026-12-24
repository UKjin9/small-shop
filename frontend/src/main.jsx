import { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Link, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { api, useAction } from './api'
import Auth from './Auth'
import { Products, Detail, ProductForm, Sales } from './Products'
import Cart from './Cart'
import './style.css'

function App() {
  const [user, setUser] = useState(undefined)
  const [failed, setFailed] = useState(false)
  const logout = useAction()
  const { pathname } = useLocation()

  useEffect(() => {
    api('/session').then(setUser).catch(() => setFailed(true))
    // 뒤로가기로 로그아웃 전 화면을 복원한 경우 세션을 다시 확인한다.
    function restore(event) {
      if (event.persisted) window.location.reload()
    }
    window.addEventListener('pageshow', restore)
    return () => window.removeEventListener('pageshow', restore)
  }, [])

  useEffect(() => { window.scrollTo(0, 0) }, [pathname])

  if (failed) return <main className="empty">
    <p role="alert">상점에 연결하지 못했습니다. 서버 상태를 확인해 주세요.</p>
    <button onClick={() => window.location.reload()}>다시 시도</button>
  </main>
  if (user === undefined) return <main role="status">상점을 열고 있습니다.</main>
  if (!user) return <Routes>
    <Route path="/login" element={<Auth key="login" onLogin={setUser} />} />
    <Route path="/signup" element={<Auth key="signup" signup />} />
    <Route path="*" element={<Navigate to="/login" replace />} />
  </Routes>

  const seller = user.role === 'SELLER'
  const home = seller ? '/seller' : '/products'
  return <>
    <header><div className="bar">
      <Link to={home} className="brand"><img src="/shop.svg" alt="" />작은상점</Link>
      <nav>
        <span>{user.loginId} 님</span>
        <Link to={seller ? '/seller/products/new' : '/cart'}>{seller ? '상품 등록' : '장바구니'}</Link>
        <button className="plain" disabled={logout.busy} onClick={() => logout.run(async () => {
          await api('/logout', 'POST')
          setUser(null)
        })}>로그아웃</button>
      </nav>
    </div></header>
    <main>
      {logout.error && <p role="alert">{logout.error}</p>}
      {seller && <Sales />}
      <Routes>
        <Route path={home} element={<Products seller={seller} />} />
        {seller ? <Route path="/seller/products/new" element={<ProductForm />} /> : <>
          <Route path="/products/:id" element={<Detail key={pathname} />} />
          <Route path="/cart" element={<Cart />} />
        </>}
        <Route path="*" element={<Navigate to={home} replace />} />
      </Routes>
    </main>
  </>
}

createRoot(document.getElementById('root')).render(<BrowserRouter><App /></BrowserRouter>)

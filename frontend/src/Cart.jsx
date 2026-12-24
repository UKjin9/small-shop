import { useState } from 'react'
import { Link } from 'react-router-dom'
import { api, useAction, useData, won } from './api'
import LoadError from './LoadError'

export default function Cart() {
  const { data: cart, error, reload } = useData('/cart')
  const { busy, error: problem, run } = useAction()
  const [drafts, setDrafts] = useState({})
  const [message, setMessage] = useState('')
  const unsaved = cart?.items.some(item =>
    drafts[item.cartId] !== undefined && Number(drafts[item.cartId]) !== item.quantity)
  const unavailable = cart?.items.some(item => item.quantity > item.stock)

  function change(path, method, data) {
    setMessage('')
    run(async () => {
      const result = await api(path, method, data)
      if (result?.orderId) setMessage('구매가 완료되었습니다. 주문번호 ' + result.orderId)
      else setMessage(method === 'DELETE' ? '상품을 삭제했습니다.' : '수량을 변경했습니다.')
      reload()
    })
  }

  return <div className="detail">
    <Link to="/products">전체 상품</Link>
    <div className="heading">
      <h1>장바구니</h1>
      <button className="plain" disabled={busy} onClick={() => { setDrafts({}); reload() }}>새로고침</button>
    </div>
    {!problem && message && <p role="status">{message}</p>}
    {problem && <p role="alert">{problem}</p>}
    {error && <LoadError message={error} retry={reload} />}
    {!cart && !error && <p role="status">장바구니를 불러오고 있습니다.</p>}
    {cart?.items.length === 0 && <div className="empty">장바구니가 비어 있습니다.</div>}
    {cart?.items.map(item => {
      const path = '/cart/items/' + item.cartId
      const value = drafts[item.cartId] ?? item.quantity
      return <article key={item.cartId}>
        <h2><Link to={'/products/' + item.productId}>{item.productName}</Link></h2>
        <p>개당 {won(item.price)} · 재고 {item.stock}개</p>
        <form className="actions" onSubmit={event => {
          event.preventDefault()
          change(path + '/quantity', 'PUT', { quantity: Number(value) })
        }}>
          <label>수량 <input type="number" min="1" max={item.stock} value={value} required
            disabled={busy || !item.stock} onChange={event =>
              setDrafts({ ...drafts, [item.cartId]: event.target.value })} /></label>
          <button disabled={busy || !item.stock}>수량 변경</button>
          <button className="plain remove" type="button" disabled={busy}
            onClick={() => change(path, 'DELETE')}>삭제</button>
          <strong>{won(item.price * item.quantity)}</strong>
        </form>
      </article>
    })}
    {cart?.items.length > 0 && <div className="total">
      {unavailable && <p role="alert">재고가 부족한 상품의 수량을 변경하거나 삭제해 주세요.</p>}
      {unsaved && <p>수량 변경을 눌러 저장하면 합계에 반영됩니다.</p>}
      <h2>합계 {won(cart.total)}</h2>
      <button disabled={busy || unsaved || unavailable || !!error}
        onClick={() => change('/orders/cart', 'POST')}>장바구니 전체 구매</button>
    </div>}
  </div>
}

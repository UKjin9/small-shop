import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, useAction, useData, won } from './api'
import LoadError from './LoadError'

export function Products({ seller }) {
  const { data: items, error, reload } = useData(seller ? '/seller/products' : '/products')
  return <>
    <div className="heading">
      <h1>{seller ? '내 상품' : '전체 상품'}</h1>
      <button className="plain" onClick={reload}>새로고침</button>
    </div>
    {error && <LoadError message={error} retry={reload} />}
    {!items && !error && <p role="status">상품을 불러오고 있습니다.</p>}
    {items?.length === 0 && <div className="empty">
      <img src="/shop.svg" width="64" alt="" />
      <p>아직 등록된 상품이 없습니다.</p>
      {seller && <Link className="button" to="/seller/products/new">첫 상품 등록</Link>}
    </div>}
    <div className="products">
      {items?.map((item, index) => <article key={item.productId ?? index}>
        <h2>{item.productName}</h2>
        {seller && <p className="description">{item.description}</p>}
        <div className="price"><strong>{won(item.price)}</strong>
          <span>{item.stock ? '재고 ' + item.stock + '개' : '품절'}</span>
        </div>
        {!seller && <Link aria-label={item.productName + ' 상세 보기'} to={'/products/' + item.productId}>상세 보기</Link>}
      </article>)}
    </div>
  </>
}

export function Detail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { data: product, error, reload } = useData('/products/' + id)
  const action = useAction()
  const [receipt, setReceipt] = useState(null)

  function submit(event) {
    event.preventDefault()
    const direct = event.nativeEvent.submitter?.value === 'buy'
    const quantity = Number(event.currentTarget.elements.quantity.value)
    const body = { productId: Number(id), quantity }
    setReceipt(null)
    action.run(async () => {
      if (direct) {
        const result = await api('/orders/direct', 'POST', body)
        setReceipt(result.orderId)
        reload()
      } else {
        await api('/cart/items', 'POST', body)
        navigate('/cart')
      }
    })
  }

  return <div className="detail">
    <Link to="/products">전체 상품</Link>
    {receipt && <p role="status">구매가 완료되었습니다. 주문번호 {receipt}</p>}
    {error && <LoadError message={error} retry={reload} />}
    {!error && !product && <p role="status">상품을 불러오고 있습니다.</p>}
    {product && <article>
      <h1>{product.productName}</h1>
      <div className="price"><strong>{won(product.price)}</strong>
        <span>{product.stock ? '재고 ' + product.stock + '개' : '품절'}</span>
      </div>
      {product.stock > 0 && <form className="actions" onSubmit={submit}>
        <label>수량 <input type="number" name="quantity" min="1" max={product.stock} defaultValue="1" required /></label>
        <button className="secondary" disabled={action.busy} value="cart">장바구니에 담기</button>
        <button disabled={action.busy} value="buy">바로 구매</button>
      </form>}
      {action.error && <p role="alert">{action.error} <button className="plain" onClick={reload}>새로고침</button></p>}
      <h2>상품 설명</h2>
      <p className="description">{product.description || '등록된 설명이 없습니다.'}</p>
    </article>}
  </div>
}

export function ProductForm() {
  const navigate = useNavigate()
  const { busy, error, run } = useAction()

  function submit(event) {
    event.preventDefault()
    const data = Object.fromEntries(new FormData(event.currentTarget))
    data.price = Number(data.price)
    data.stock = Number(data.stock)
    run(async () => {
      await api('/seller/products', 'POST', data)
      navigate('/seller', { replace: true })
    })
  }

  return <div className="panel new-product">
    <h1>상품 등록</h1>
    <form className="fields" onSubmit={submit}>
      <label>상품명<input name="productName" maxLength="100" required /></label>
      <label>상품 설명 (선택)<textarea name="description" rows="4" /></label>
      <label>가격 (원)<input type="number" name="price" min="1" max="2147483647" required /></label>
      <label>재고 (개)<input type="number" name="stock" min="0" max="2147483647" required /></label>
      {error && <p role="alert">{error}</p>}
      <button disabled={busy}>등록하기</button>
    </form>
    <Link to="/seller">내 상품으로 돌아가기</Link>
  </div>
}

export function Sales() {
  const [sales, setSales] = useState([])
  const [status, setStatus] = useState('알림을 확인하고 있습니다.')
  const [toast, setToast] = useState('')

  useEffect(() => {
    let active = true
    let previous
    let timer
    let hide
    async function refresh() {
      try {
        const rows = await api('/seller/notifications')
        if (!active) return
        if (previous) {
          const fresh = rows.filter(row => !previous.has(row.id))
          if (fresh.length) {
            setToast(fresh.map(row => row.message).join(' '))
            clearTimeout(hide)
            hide = setTimeout(() => setToast(''), 6000)
          }
        }
        previous = new Set(rows.map(row => row.id))
        setSales(rows)
        setStatus(rows.length ? '' : '아직 판매 내역이 없습니다.')
      } catch {
        if (active) setStatus('알림을 다시 불러오는 중입니다.')
      }
      if (active) timer = setTimeout(refresh, 5000)
    }
    refresh()
    return () => {
      active = false
      clearTimeout(timer)
      clearTimeout(hide)
    }
  }, [])

  return <>
    <details className="sales" open>
      <summary>최근 판매 알림</summary>
      {status && <div>{status}</div>}
      {sales.map(row => <div key={row.id}>{row.time} · {row.message}</div>)}
    </details>
    {toast && <div className="toast" role="status">{toast}</div>}
  </>
}

import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { api, useAction } from './api'

export default function Auth({ signup = false, onLogin }) {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const { busy, error, run } = useAction()
  const title = signup ? '회원가입' : '로그인'

  function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    const values = Object.fromEntries(new FormData(form))
    run(async () => {
      if (signup) {
        await api('/signup', 'POST', values)
        navigate('/login?joined=1', { replace: true })
      } else {
        const user = await api('/login', 'POST', values)
        onLogin(user)
        navigate('/', { replace: true })
      }
    })
  }

  return <main className="auth">
    <div className="welcome">
      <div className="brand"><img src="/shop.svg" alt="" />작은상점</div>
      <img className="store" src="/store.svg" alt="" />
    </div>
    <div className="panel">
      <h1>{title}</h1>
      {!error && params.has('joined') && <p role="status">가입이 완료되었습니다. 로그인해 주세요.</p>}
      {!error && params.has('expired') && <p role="alert">세션이 만료되었습니다. 다시 로그인해 주세요.</p>}
      <form className="fields" onSubmit={submit}>
        {signup && <div className="roles" role="group" aria-label="회원 유형">
          <label><input type="radio" name="role" value="BUYER" defaultChecked />구매자</label>
          <label><input type="radio" name="role" value="SELLER" />판매자</label>
        </div>}
        <label>아이디<input name="loginId" autoComplete="username" maxLength="50" required /></label>
        <label>비밀번호<input type="password" name="password" autoComplete={signup ? 'new-password' : 'current-password'} required /></label>
        {signup && <>
          <label>이름<input name="name" autoComplete="name" maxLength="50" required /></label>
          <label>이메일<input type="email" name="email" autoComplete="email" maxLength="100" required /></label>
        </>}
        {error && <p role="alert">{error}</p>}
        <button disabled={busy}>{busy ? '처리 중…' : title}</button>
      </form>
      <Link to={signup ? '/login' : '/signup'}>{signup ? '로그인으로 돌아가기' : '회원가입'}</Link>
    </div>
  </main>
}

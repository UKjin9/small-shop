export default function LoadError({ message, retry }) {
  return <div role="alert">{message} <button className="plain" onClick={retry}>다시 시도</button></div>
}

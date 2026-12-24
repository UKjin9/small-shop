# 수량 하나만 고치는데 왜 PUT을 썼을까?

변경하는 필드가 하나라는 사실만으로 HTTP 메서드가 정해지지는 않는다. 주소가 가리키는 대상과 본문이 의미하는 작업을 함께 읽어 보자.

## 먼저 주소를 읽어 보자

장바구니 7번 항목에는 상품, 단가, 수량 등이 있다. 그중 수량만 독립적인 리소스로 정의하면 `/api/cart/items/7/quantity`가 나타내는 상태는 수량 하나다. 여기에 수량 전체를 새 값으로 쓰는 동작에는 PUT이 자연스럽다.

~~~http
PUT /api/cart/items/7/quantity HTTP/1.1
Content-Type: application/json
X-Requested-With: small-shop

{"quantity":3}
~~~

작은상점에서 실제 사용하는 형태다. 서버는 3을 기존 값에 더하지 않는다. 로그인한 구매자의 항목과 재고를 확인하고 수량을 3으로 설정한다. 성공하면 204를 반환하고 화면은 장바구니 합계를 다시 조회한다.

## PATCH를 선택할 수 있는 경우

이번에는 주소가 장바구니 항목 전체를 가리킨다고 가정하자. 나머지 속성을 유지하면서 수량만 바꾸는 명령을 보낼 수 있다. 아래는 JSON Patch를 지원한다고 가정한 예시이며 상점의 실제 엔드포인트는 아니다.

~~~http
PATCH /api/cart/items/7 HTTP/1.1
Content-Type: application/json-patch+json

[{"op":"replace","path":"/quantity","value":3}]
~~~

PATCH는 변경 지시를 담는 메서드다. 어떤 문법으로 지시할지는 서버가 지원하는 미디어 타입이 결정한다. 여러 동작을 한 패치로 보낼 때는 전체가 적용되거나 전부 적용되지 않아야 한다.

## 반복해 보면 다른 점

| 질문 | PUT | PATCH |
| --- | --- | --- |
| 본문은 무엇인가? | 대상 리소스에 원하는 새 상태 | 현재 상태를 바꾸는 지시 |
| 같은 요청의 반복 | 멱등적이어야 한다 | 지시 내용에 따라 다르다 |
| 상점 예시 | 수량 리소스 전체를 3으로 설정 | 항목 중 수량 필드를 3으로 교체 |

수량을 3으로 교체하는 예시는 두 방식 모두 반복해도 3이다. 반면 배열 끝에 요소를 추가하는 패치를 반복하면 새 요소가 계속 붙을 수 있다. 그래서 PATCH 자체가 멱등성을 보장하지 않는다.

## 마지막으로 저장한 사람이 이겨도 될까

두 탭이 각각 수량을 2와 4로 설정하면 각 요청은 멱등적이어도 먼저 저장한 값이 사라질 수 있다. 오래된 화면의 덮어쓰기를 막아야 한다면 리소스 버전을 ETag로 제공하고 변경 시 `If-Match`로 검사하는 방법을 검토한다. 지금은 재고와 소유자를 검사하고, 수량 저장 후 서버가 계산한 합계를 표시한다. 별도의 PATCH API는 추가하지 않았다.

## 참고 자료

- [RFC 9110 § 9.3.4 · PUT](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.4)
- [RFC 5789 · PATCH Method for HTTP](https://www.rfc-editor.org/rfc/rfc5789.html)
- [RFC 6902 · JSON Patch](https://www.rfc-editor.org/rfc/rfc6902.html)
- [RFC 9110 § 13.1.1 · If-Match](https://www.rfc-editor.org/rfc/rfc9110.html#section-13.1.1)

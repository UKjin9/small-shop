# 화면을 React로 바꿀 때 SQL도 고쳐야 할까?

화면 하나를 바꾸는 데 몇 파일을 열어야 하는지 보면 코드 사이의 관계가 드러난다. 장바구니 수량 변경을 따라가며 결합도와 응집도를 살펴봤다.

## 변경이 퍼지는 방향

**결합도**는 모듈이 서로의 세부사항에 얼마나 의존하는지 나타낸다. 예를 들어 구매 화면에서 SQL의 열 이름까지 알고 있다면 열 이름 하나를 바꿀 때 화면도 수정해야 한다. **응집도**는 한곳에 모인 코드가 얼마나 밀접한 목적을 가지는지 보여 준다. 수량 변경과 재고 검사는 같이 이해해야 하지만 버튼 색상과 재고 검사는 달리 관리할 수 있다.

작은상점에서 화면을 교체하기 전에는 HTML 폼이 수량을 전송하고, 서버가 처리 후 이동할 주소와 안내 문구를 돌려줬다. 지금은 같은 작업을 React에서 요청하고 서버가 처리 결과를 HTTP로 돌려준다.

## CartController에서 사라진 일

예전에는 장바구니 조회 한 번에 컨트롤러가 세션을 열어 로그인 ID를 읽고, 상품 목록과 합계를 각각 구해 화면 모델에 담았다. 마지막에 반환한 `"cart"`는 Thymeleaf가 열 화면의 이름이었다. React로 전환하면서 조회 메서드는 다음과 같이 바뀌었다.

~~~java
@GetMapping
public CartResDto getCart(@SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
    return cartService.getCart(memberId);
}
~~~

Spring MVC가 로그인 세션에서 회원 번호를 읽는다. 서비스는 항목별 소계를 더하고 `CartResDto.of(items, total)`로 응답을 만든다. React는 숫자로 받은 합계에 통화 기호를 붙인다. 이제 통화 표시를 바꾸는 일과 합계 계산을 바꾸는 일은 서로 다른 파일에서 끝난다.

| 작업 | 기존 폼 요청 | 현재 API | 성공 응답 |
| --- | --- | --- | --- |
| 조회 | GET /cart | GET /api/cart | 200과 장바구니 JSON |
| 담기 | POST /cart/add | POST /api/cart/items | 204 |
| 수량 설정 | POST /cart/update | PUT /api/cart/items/{cartId}/quantity | 204 |
| 삭제 | POST /cart/delete | DELETE /api/cart/items/{cartId} | 204 |

수량이 2개일 때 3개를 더 담으면 5개가 된다. 재고가 충분하다면 같은 요청을 한 번 더 보냈을 때 8개가 된다. 반면 수량을 3으로 설정하는 PUT은 두 번 보내도 3개다. 기존 폼도 수량을 교체했다. 이번에 바꾼 부분은 그 의미를 URL과 메서드에 드러낸 것이다.

[이전 컨트롤러](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/cart/CartController.java)와 [변경한 컨트롤러](https://github.com/UKjin9/small-shop/blob/04cb801a065be989d1b6b80021cd1f02ff106826/src/main/java/com/example/shop/cart/controller/CartController.java)를 비교해 보자. 수량이 음수일 때 어디서 실행이 멈추는지는 [요청 검증 실습](https://ukjin9-notes.chummybug64.chatgpt.site/posts/annotation-reflection/)에서 이어진다.

## 장바구니 수량을 3으로 지정할 때

~~~http
PUT /api/cart/items/7/quantity HTTP/1.1
Content-Type: application/json
X-Requested-With: small-shop

{"quantity":3}
~~~

| 위치 | 알아야 하는 사실 |
| --- | --- |
| React | 사용자가 입력한 값, 저장 중인지, 오류를 어디에 표시할지 |
| Controller | URL의 장바구니 번호, 요청 수량, 세션의 회원 번호 |
| Service | 변경된 행이 없을 때 반환할 비즈니스 오류 |
| MyBatis | 실제 변경할 행의 소유자, 현재 재고, DB 열 이름 |

브라우저가 판매자나 구매자 ID를 선택해 보내지 않아도 서버는 세션에서 소유자를 안다. 요청에 다른 사용자의 ID를 끼워 넣거나 다른 사람의 장바구니 번호를 사용해도 그 사람의 항목은 바뀌지 않아야 한다. 이 규칙을 통합 테스트로 고정했다.

## 코드가 줄어도 결합도는 올라갈 수 있다

서버에서 `{"html":"<strong>…</strong>"}`을 만들어 보내면 React는 응답을 그대로 표시할 수 있다. 대신 강조 표시를 바꾸려고 백엔드까지 수정해야 한다. 작은상점에서는 수량과 금액을 숫자로 보내고, React에서 원화 표시를 붙였다.

~~~javascript
const won = value => value.toLocaleString('ko-KR') + '원'
won(12000) // '12,000원'
~~~

표시 형식은 프론트에서 바꾸더라도 최종 주문 금액은 서버가 DB 가격으로 계산한다. 누구에게 어떤 값의 결정권이 있는지를 구분한 것이다.

## 남겨 둔 의존성

장바구니 서비스가 CartResDto.of를 호출하므로 응답 타입이 달라지면 서비스도 영향을 받을 수 있다. 지금은 화면이 하나라 변환을 이곳에 모았다. 다른 형식의 응답이 필요해지면 조회 결과를 각각의 컨트롤러에서 변환하는 방안을 검토할 수 있다. 로그인은 처음부터 ID와 역할만 골라 응답한다. 회원 조회 결과에는 비밀번호 해시가 들어 있기 때문이다.

## 참고 자료

- [Martin Fowler · Presentation Domain Data Layering](https://martinfowler.com/bliki/PresentationDomainDataLayering.html)

# 작은상점에서 주문 상품과 가격을 함께 관리한 이유

한 주문에 키보드 2개와 마우스 3개가 들어 있다. 각각의 단가는 1,000원과 3,200원이다. 합계가 11,600원이어도 주문 상세의 단가가 뒤바뀌면 판매 내역을 신뢰할 수 없다. 그래서 [주문 테스트](../../src/test/java/com/example/shop/order/OrderTest.java)는 합계와 상품별 단가, 수량을 모두 검사한다.

## 주문이 저장되는 과정

기존 `OrderService.purchase()`는 주문 목록과 단가 목록을 따로 만들었다. 저장할 때 두 목록의 같은 위치에 있는 값을 꺼냈다. 한쪽에 정렬이나 필터가 추가되면 대응 관계가 깨질 수 있었다.

1. [OrderService](../../src/main/java/com/example/shop/order/service/OrderService.java)가 구매할 상품 번호와 수량을 [OrderLine](../../src/main/java/com/example/shop/order/domain/OrderLine.java)으로 받는다. 전체 구매 시 장바구니를 상품 번호 순으로 잠근다.
2. [OrderMapper.xml](../../src/main/resources/mapper/OrderMapper.xml)의 조건부 재고 차감이 성공하면 PostgreSQL이 당시 단가를 돌려준다. 브라우저가 보낸 가격은 주문에 쓰지 않는다.
3. [OrderItem](../../src/main/java/com/example/shop/order/domain/OrderItem.java)이 상품 번호, 수량, 단가를 함께 보관한다. 수량과 단가를 곱하기 전에 `long`으로 변환한다. 합계가 DB 정수 범위를 벗어나면 예외를 던져 재고 차감도 되돌린다.
4. 주문 상세는 MyBatis `foreach`로 최대 1,000개씩 INSERT한다. 장바구니 전체 구매 후에는 주문에 포함된 회원과 상품이 일치하는 행을 한 번에 삭제한다. 바로 구매에서는 해당 상품의 잔여 수량을 따로 계산한다.
5. [NotificationService](../../src/main/java/com/example/shop/notification/service/NotificationService.java)가 주문과 같은 트랜잭션에서 판매 알림을 저장한다. 메일 전송은 커밋 이후에 시작한다.

1,001개 상품을 담은 주문에서는 주문 상세 저장에 INSERT 2회, 장바구니 정리에 DELETE 1회가 필요하다. 재고 차감은 상품별로 처리한다. 쿼리 개수를 줄인 부분과 전체 응답 시간의 개선 폭은 구분해야 한다. 이 작업에서는 응답 시간을 비교하지 않았다.

## 장바구니 조회를 파일별로 읽기

| 순서 | 파일 | 확인할 질문 |
| --- | --- | --- |
| 1 | [CartController](../../src/main/java/com/example/shop/cart/controller/CartController.java) | 회원 번호를 어떤 세션 값에서 읽는가? |
| 2 | [CartService](../../src/main/java/com/example/shop/cart/service/CartService.java) | 어떤 데이터로 총액을 계산하는가? |
| 3 | [CartMapper](../../src/main/java/com/example/shop/cart/mapper/CartMapper.java)와 [SQL](../../src/main/resources/mapper/CartMapper.xml) | 회원 번호와 장바구니 번호가 어떻게 바인딩되는가? |
| 4 | [CartItem](../../src/main/java/com/example/shop/cart/domain/CartItem.java) | 한 항목의 소계는 어디서 계산하는가? |
| 5 | [CartItemResDto](../../src/main/java/com/example/shop/cart/dto/res/CartItemResDto.java)와 [CartResDto](../../src/main/java/com/example/shop/cart/dto/res/CartResDto.java) | 조회 결과를 React가 사용하는 필드로 어떻게 변환하는가? |

## 선택한 설계와 비용

- **응집도**를 높이기 위해 기능별로 파일을 묶었다. 서비스에서 조회 응답 DTO를 조립하므로 서비스가 응답 형식을 알게 된다. 지금은 소비자가 React 한 곳이라 이 구조를 선택했다.
- **Builder**는 같은 타입의 필드가 많은 응답에 사용한다. 변환은 `from` 또는 `of`를 통해 호출하고 응답 Builder는 클래스 안에서만 사용한다. 주문 번호 하나를 돌려주는 응답에는 생성자를 유지했다.
- **입력 검증**은 `@Valid`와 요청 DTO의 제약 조건으로 처리한다. 재고 부족과 중복 가입처럼 저장 상태에 따라 바뀌는 결과는 서비스에서 [BusinessException](../../src/main/java/com/example/shop/common/exception/BusinessException.java)으로 전달한다. [공통 예외 처리기](../../src/main/java/com/example/shop/common/exception/GlobalExceptionHandler.java)는 기존 HTTP 상태 코드와 `message` 응답 형식을 유지한다.
- 장바구니 행 잠금은 같은 장바구니의 동시 주문을 막는다. 바로 구매 재전송을 구별하는 별도의 요청 키는 도입하지 않았다.

## 책임과 의존성을 다시 점검한 결과

- **권한**은 [SecurityConfig](../../src/main/java/com/example/shop/common/config/SecurityConfig.java)의 필터 체인에서 확인한다. 역할은 회원이 로그인할 때 DB에서 조회한 값으로 정한다. 회원 한 명에게 한 가지 역할을 부여하는 현재 스키마를 따른다. 로그인 이후 역할이 바뀌면 세션의 역할은 다음 로그인까지 유지되므로 주문 저장 시 구매자 역할을 DB에서도 검사한다.
- **같은 출처 정책**을 전제로 React가 보내는 `X-Requested-With: small-shop` 헤더가 있는 요청은 CSRF 토큰 검사에서 제외한다. 이 헤더는 인증 수단이 아니다. 다른 출처에 쿠키와 사용자 정의 헤더를 허용하도록 배포 구조를 바꾼다면 CSRF 정책도 다시 검토한다.
- **비밀번호 처리**는 [MemberService](../../src/main/java/com/example/shop/member/service/MemberService.java)에 `PasswordEncoder`를 생성자로 주입한다. 기존 BCrypt 해시와 UTF-8 72바이트 제한을 유지한다. 회원가입 이메일은 요청 DTO에서 `@Email`과 기존 허용 문자 규칙으로 검증한다.
- **객체 생성**은 필요한 경로만 열어 둔다. 두 수량 요청 DTO는 기본 생성자를 사용한다. 장바구니 전체 응답과 판매 알림은 비공개 생성자로 만들고, 필드가 많은 상품과 장바구니 항목은 Builder를 유지한다. 주문 항목은 `OrderItem.of`에서 상품 번호, 수량, 단가가 모두 양수인지 확인한다.
- **메일**은 [AsyncConfig](../../src/main/java/com/example/shop/common/config/AsyncConfig.java)에서 비동기 실행을 활성화한다. [MailService](../../src/main/java/com/example/shop/notification/service/MailService.java)는 생성자에서 발송 가능 여부를 확인하고 주문 커밋 후 발송한다. 전송 실패를 자동 재시도하지 않는다.

[검증 기록과 재현 절차](../testing/verification.md)

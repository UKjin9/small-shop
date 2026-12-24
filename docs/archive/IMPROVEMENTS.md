# 작은상점 코드 개선 기록

> 이 글은 React 전환 전의 기록이다. 현재 변경 사항은 [검증 기록](../testing/verification.md)에서 확인한다.

## 장바구니에서 수량을 바꾸면

구매자가 7번 장바구니 항목을 3개로 바꾸는 흐름을 따라가 보자.

1. [SessionInterceptor](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/config/SessionInterceptor.java)가 로그인 상태와 구매자 권한을 확인한다.
2. [CartController](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/cart/CartController.java)의 `update`가 폼 Map에서 `cartId=7`, `quantity=3`을 숫자로 변환한다. 구매자 아이디는 세션에서 가져온다.
3. [CartService](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/service/cart/CartService.java)가 수량이 양수인지 확인하고 SQL에 필요한 값만 Map에 담는다.
4. [CartMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/CartMapper.xml)의 UPDATE가 본인의 항목인지, 재고가 충분한지 확인한다. 조건을 만족한 행이 없으면 서비스는 false를 반환한다.
5. 컨트롤러가 실패 문구를 FlashAttribute에 담아 장바구니로 돌아간다. 다음 요청에서 `Model`에 목록과 합계를 넣으면 Thymeleaf가 HTML을 만든다.

재고 조건을 SQL에도 두는 이유는 화면을 연 뒤 다른 사람이 구매해 재고가 달라질 수 있기 때문이다.

## 무엇을 왜 바꿨나

| 변경 | 이전에 생기던 문제 | 지금 확인할 코드 |
|---|---|---|
| Lombok 생성자 | 의존성을 바꿀 때마다 생성자 매개변수와 대입문도 수정해야 했다. | `@RequiredArgsConstructor`가 초기화하지 않은 final 필드를 받는 생성자를 만들고 Spring이 의존성을 주입한다. |
| 메일 로그 | Logger 선언이 반복되고 클래스 이름을 직접 적어야 했다. | MailService의 `@Slf4j`가 log 필드를 만든다. 설정 누락과 발송 실패 로그는 유지한다. |
| 서비스 분리 | 컨트롤러에 화면 처리와 상품 검증, 장바구니 합계 계산이 섞여 있었다. | ProductService는 상품명·가격·재고를 검사한다. CartService는 수량 변경과 합계를 담당한다. NotificationService는 판매자 알림 조회를 담당한다. 단순 조회는 위임 코드가 한 단계 늘어난다. |
| 세션 공통 처리 | 여러 곳에서 같은 문자열 키와 형변환을 반복했다. | SessionUtil에서 로그인 정보 저장과 조회를 관리한다. 로그인 시 세션 교체와 로그아웃 시 무효화는 MemberController에 남겨 두었다. |
| 공통 예외 처리 | 폼 숫자 변환 실패와 URL 숫자 변환 실패가 다른 경로로 처리됐다. | GlobalExceptionHandler가 상품 상세·장바구니·주문에서 잘못된 숫자나 필수 번호 누락을 HTTP 400과 invalidInput.html로 안내한다. 없는 상품은 404, 재고 부족은 기존 화면의 안내 문구를 유지한다. |
| 자동 테스트 | 수정할 때마다 브라우저와 DB에서 수동으로 확인해야 했다. | [ShopTest](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/test/java/com/example/shop/ShopTest.java)에서 Spring, MyBatis, PostgreSQL을 함께 실행해 결과를 검증한다. |

## 인덱스를 선택한 이유

[테이블 생성 SQL](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/sql/schema.sql) 끝에 인덱스를 추가했다. 기존 DB에는 마지막 CREATE INDEX 네 문장만 실행하면 된다.

| 테이블과 컬럼 | 사용 목적 |
|---|---|
| products (seller_id, product_id DESC) | 판매자별 상품을 최신 번호순으로 조회 |
| notifications (seller_id, notification_id DESC) | 판매자가 최근 알림 10건을 반복 조회 |
| order_items (order_id) | 판매 알림을 생성할 때 방금 주문한 항목을 조회 |
| orders (member_id) | 회원별 주문 조회에 대비한 인덱스. 현재는 주문 내역 화면이 없어 효과를 확인하지 못했다. |

인덱스는 저장 공간을 쓰고 데이터 변경 시 갱신 비용이 든다. 현재 로컬 데이터로 상품과 알림을 EXPLAIN한 결과는 Seq Scan이었다. 행이 적을 때는 전체를 읽는 편이 저렴할 수 있다. 데이터가 늘면 아래 쿼리로 다시 확인한다.

```sql
EXPLAIN ANALYZE
SELECT *
FROM notifications
WHERE seller_id = 1
ORDER BY notification_id DESC
LIMIT 10;
```

## 테스트 실행

로컬 PostgreSQL을 켜고 프로젝트 루트에서 JDK 21 이상으로 `mvn test`를 실행한다. IntelliJ에서는 ShopTest 옆 실행 버튼을 사용해도 된다. DB 접속 설정은 기존 config 폴더를 사용한다.

테스트는 하나의 DB 연결에서 pg_temp 임시 테이블만 사용한다. 각 테스트 전에 임시 데이터를 초기화하고 연결이 닫히면 테이블도 사라진다. 테스트용 메일 계정 설정은 비워 두어 실제 메일을 발송하지 않는다.

- 중복 가입 거절과 비밀번호 일치·불일치
- 세션으로 장바구니 소유자 결정, 수량 변경, 재고 초과 거절과 삭제
- 미로그인 이동, 구매자의 판매자 화면 접근 차단, 잘못된 숫자 입력
- 바로 구매 후 남은 수량, 장바구니 전체 구매 후 재고와 판매 알림
- 두 번째 상품 재고 부족 시 첫 번째 상품의 재고 복구, 주문 미생성, 장바구니 유지

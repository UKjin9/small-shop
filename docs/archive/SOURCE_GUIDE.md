# 작은상점 소스 읽기

> 이 글은 React 전환 전의 Thymeleaf 버전(`v1.0.0-original`)을 설명한다. 현재 실행 방법과 화면별 대응 코드는 [README](../../README.md)에서 확인한다.

## 기능별 파일 찾기

먼저 역할별 패키지를 열고 그 안에서 기능 이름을 찾는다. 예를 들어 판매 알림 조회는 다음 순서로 읽는다.

1. [NotificationController](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/notification/NotificationController.java)가 세션에서 판매자 아이디를 가져온다.
2. [NotificationService](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/service/notification/NotificationService.java)가 최근 알림 조회를 요청한다.
3. [NotificationMapper](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/mapper/notification/NotificationMapper.java)의 메서드와 [NotificationMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/NotificationMapper.xml)의 SQL이 연결된다. XML의 namespace에는 인터페이스의 전체 패키지 이름을 적는다.

상품 목록은 구매자와 판매자 모두 `controller/product`에서 찾는다. 여러 기능이 공유하는 [SessionUtil](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/common/SessionUtil.java), [FormNumbers](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/common/FormNumbers.java), [GlobalExceptionHandler](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/common/GlobalExceptionHandler.java)는 `common`에 있다. 로그인과 권한 검사를 담당하는 인터셉터는 `config`에 있다.

[개선 이유와 테스트 실행 방법](IMPROVEMENTS.md)

처음에는 **장바구니 담기** 한 번을 끝까지 따라가 보자. 그다음 같은 방식으로 가입과 주문을 읽으면 어떤 값이 화면, 세션, DB에서 오는지 구분하기 쉽다. 아래의 상품 번호와 가격은 학습용 예시다.

## 1. 버튼을 누르면 어디로 갈까?

구매자 buyer01이 12,000원짜리 상품 10번을 2개 담는 상황이다.

1. detail.html의 폼은 POST /cart/add로 전송된다. 숨은 입력란의 name은 productId이고 수량 입력란은 quantity다. 같은 폼에서 바로 구매를 누르면 버튼의 formaction이 목적지를 /orders/direct로 바꾼다.
2. Spring MVC가 URL과 HTTP 메서드에 맞는 자바 메서드를 찾는다. SessionInterceptor.java가 먼저 로그인과 구매자 권한을 검사한다.
3. CartController.java의 클래스 경로 `/cart`와 메서드 경로 `/add`가 합쳐진다. `add`의 `@RequestParam Map<String, String> form`에는 `{productId="10", quantity="2"}`가 들어온다. 숫자처럼 보여도 여기서는 문자열이다.
4. `SessionUtil.getLoginId(session)`에서 buyer01을 꺼낸다. 폼에서 임의로 loginId를 보내도 그 값으로 구매자를 정하지 않는다.
5. FormNumbers.java의 `id`는 번호를 long으로, `quantity`는 수량을 int로 변환한다. 누락, 잘못된 숫자, 범위 초과는 HTTP 400으로 처리한다. 수량이 재고 범위 안에 있는지는 SQL에서 확인한다.

CartController와 CartService에서 각각 처리하는 부분을 나누어 보면 다음과 같다.

```java
// CartController.add
boolean added = service.add(loginId, FormNumbers.id(form, "productId"), FormNumbers.quantity(form));

// CartService.add 내부
Map<String, Object> params = Map.of(
    "loginId", loginId,
    "productId", productId,
    "quantity", quantity
);
int changed = mapper.add(params);
```

`Map.of`는 지정한 키와 값으로 수정할 수 없는 Map을 만든다. 값이 문자열, Long, Integer로 섞여 있어 값 타입을 Object로 잡았다. 화면의 모든 필드를 일괄 복사하지 않고 SQL에 필요한 값만 고른다.

6. CartService.add는 양수인 수량만 받아 CartMapper.java의 `int add(Map<String, Object> params)`를 호출한다. MyBatis가 인터페이스의 전체 이름과 일치하는 XML의 namespace를 찾고 메서드 이름과 같은 `id="add"`를 실행한다. `#{quantity}`는 Map에서 quantity 키를 찾아 SQL 파라미터에 바인딩한다.
7. CartMapper.xml의 `buyer`는 로그인 아이디로 회원 번호를 조회하는 공통 구문이다. `<include>`가 이 구문을 여러 SQL에 넣는다. `add`는 상품이 있고 수량이 1 이상 재고 이하일 때 행을 추가한다.
8. 이미 같은 상품이 있으면 `(member_id, product_id)` 중복 제약에 따라 `ON CONFLICT`가 동작한다. 기존 수량이 1개라면 `EXCLUDED.quantity`가 새로 요청한 2개이므로 3개가 된다. 재고가 2개뿐이면 합산하지 않고 변경 행 수가 0이 된다. 이때 컨트롤러가 오류 메시지를 남긴다.
9. `return "redirect:/cart"`는 브라우저에 GET /cart를 다시 요청하라고 알린다. `cart()`가 `findAll`을 호출하면 carts와 products를 JOIN해 상품명, 단가, 재고, 담은 수량을 읽는다. `Item.subtotal()`은 단가와 수량을 곱하고 `mapToLong(...).sum()`은 모든 소계를 더한다.
10. `model.addAttribute("items", items)`로 목록을 전달하고 `return "cart"`로 cart.html을 렌더링한다. `th:each`는 목록의 각 행을 반복한다. 처음 담은 2개라면 소계는 24,000원이다. 아직 상품 재고는 줄지 않는다.

| 장바구니 버튼 | 요청 | SQL에서 확인할 점 |
|---|---|---|
| 수량 변경 | POST /cart/update | update는 cartId로 행을 찾고 기존 수량을 새 값으로 교체한다. |
| 삭제 | POST /cart/delete | delete는 cartId와 구매자 번호가 모두 맞는 행만 지운다. |
| 전체 구매 | POST /orders/cart | DB에 저장된 수량으로 주문한다. 입력란만 고쳤다면 먼저 수량 변경을 눌러야 한다. |

productId는 상품 번호, cartId는 장바구니 한 줄의 번호다. 같은 상품을 두 사람이 담으면 productId는 같고 cartId는 다르다.

## 2. 실행과 설정

- pom.xml에서 Maven이 가져올 라이브러리를 정한다. Java 21, Spring Boot 3.5.16, Web, Thymeleaf, MyBatis, PostgreSQL 드라이버, BCrypt용 Crypto, Mail을 사용한다. Maven 플러그인이 실행 가능한 JAR을 만든다.
- ShopApplication.java의 `main`이 `SpringApplication.run`을 호출한다. `@SpringBootApplication`이 자동 설정과 패키지 탐색을 시작한다. 내장 Tomcat이 HTTP 요청을 받는다.
- application.properties에서 로컬 서버 주소, DB, XML 경로, SMTP, 세션 쿠키를 설정한다. 실행 작업 디렉터리인 프로젝트 루트의 config 폴더에서 postgres.env와 naver.properties를 읽는다. 비밀번호는 소스에 적지 않는다.
- sql/schema.sql은 테이블 생성용이다. 기존 DB를 사용할 때 매번 실행할 필요는 없다.

| 테이블 | 한 행의 의미 | 연결 방식 |
|---|---|---|
| members | 계정 하나 | member_id가 기본키다. login_id와 email은 각각 중복을 허용하지 않는다. |
| products | 판매 상품 하나 | seller_id가 판매자의 member_id를 가리킨다. |
| carts | 구매자 한 명이 담은 상품 한 종류 | member_id와 product_id 조합은 유일하다. |
| orders | 구매 한 번 | member_id가 구매자이고 total_price는 전체 금액이다. |
| order_items | 주문에 포함된 상품 한 종류 | order_id, product_id와 당시 단가, 수량을 저장한다. |
| notifications | 판매된 주문 항목에 대한 알림 한 건 | seller_id가 수신자다. order_item_id는 중복될 수 없다. |

## 3. 가입, 로그인, 권한

### 가입

GET /signup은 MemberController.java의 `signup()`에서 signup.html을 연다. POST /signup은 `register()`에서 아이디, 비밀번호, 이름, 이메일, 회원 유형을 Map으로 받는다.

- MemberController.register는 Map의 getOrDefault로 누락된 값을 빈 문자열로 받는다. if문으로 회원 유형, 필수값, 길이, 이메일 형식을 검사한다. 비밀번호는 UTF-8 기준 72바이트까지 허용한다. 오류가 있으면 비밀번호를 뺀 Map만 화면에 전달한다.
- MemberService.java의 `signup`은 아이디와 이름 양끝 공백을 제거하고 이메일을 소문자로 바꾼다. 비밀번호는 BCrypt로 해시한다.
- MemberMapper.java와 MemberMapper.xml의 `insert`는 가공한 Map으로 회원을 저장한다. 중복이면 `ON CONFLICT DO NOTHING`으로 저장을 건너뛴다. 성공하면 로그인 화면으로 이동하고 실패하면 비밀번호를 제외한 값을 다시 표시한다.

### 로그인과 로그아웃

login.html에서 아이디와 비밀번호를 POST /login으로 보낸다. `MemberService.login`은 `findByLoginId`에 아이디만 전달한다. 조회한 Member의 해시와 입력한 비밀번호를 `matches`로 비교한다. 실패하면 /login?error로 돌아간다.

성공하면 이전 세션을 무효화하고 새 세션에 memberId, loginId, role을 저장한다. 브라우저는 JSESSIONID 쿠키로 다음 요청에서도 같은 서버 세션을 찾는다. POST /logout은 `invalidate()`로 세션을 종료한다.

### 접근 권한

WebConfig.java가 인터셉터를 등록한다. /login, /signup, /error는 검사에서 제외된다. SessionInterceptor.java의 `preHandle`은 정적 파일을 통과시키고 `getSession(false)`로 기존 세션만 찾는다.

| 요청 | 처리 |
|---|---|
| 로그인하지 않은 보호 경로 요청 | 로그인으로 리다이렉트하고 컨트롤러 실행 중단 |
| GET / | HomeController.java가 SELLER를 /seller로, BUYER를 /products로 보냄 |
| /seller 아래 | 판매자 허용 |
| /products, /cart, /orders 아래 | 구매자 허용 |
| 권한 불일치 또는 허용 목록에 없는 새 컨트롤러 경로 | HTTP 403 |

컨트롤러의 `HttpSession`은 로그인한 사람의 값을 읽는 데 쓰인다. 권한 검사는 인터셉터가 담당하고, 다른 사람의 상품이나 장바구니를 건드리지 못하게 하는 소유자 조건은 SQL에도 있다. 현재 로컬 실습 구성에는 CSRF 토큰 검사가 없다.

## 4. 판매자 상품 등록과 구매자 조회

| 요청 | 담당 메서드 | 처리 |
|---|---|---|
| GET /seller | ProductController.myProducts | 세션 아이디로 findBySeller를 호출해 내 상품만 조회 |
| GET /seller/products/new | ProductController.form | productForm.html 표시 |
| POST /seller/products | ProductController.register | 등록 Map을 검사하고 insert 호출 |
| GET /products | BuyerController.products | findAll로 전체 상품을 최신 등록 순서로 조회 |
| GET /products/detail?id=10 | BuyerController.detail | findById로 10번 상품 조회. 없으면 HTTP 404 |

ProductController.java는 상품명, 설명, 가격, 재고를 받아 ProductService.register에 검사를 맡긴다. 이름은 공백만 입력할 수 없고 최대 100자다. 가격은 양수, 재고는 0 이상인 정수여야 한다. 판매자는 세션의 loginId로 결정한다. ProductMapper.xml의 `INSERT ... SELECT`가 회원 번호를 찾아 저장한다.

BuyerController.java는 링크의 단일 쿼리 값만 `@RequestParam long id`로 받는다. ProductMapper.java의 Summary는 목록에 필요한 번호, 이름, 가격, 재고를 담는다. Product.java는 상세 조회와 판매자 목록에 쓰이며 설명을 포함한다. 조회 결과 클래스에는 Lombok의 `@Value`를 붙였다. 생성자와 getter가 자동으로 만들어지므로 Java에서는 `product.getPrice()`로 가격을 읽고 Thymeleaf에서는 `${product.price}`를 사용한다.

index.html은 판매자와 구매자가 공유한다. `th:if`와 `th:unless`가 seller 값에 따라 등록 버튼, 장바구니 링크, 상품 설명을 구분한다. `th:fragment`로 정의한 헤더는 다른 페이지의 `th:replace`에서 재사용한다. `th:text`는 모델 값을 화면에 출력하고 `th:href`는 링크, `th:action`은 폼 전송 주소를 만든다. style.css가 입력 폼, 상품 카드, 수량 버튼, 알림의 모양을 정한다.

## 5. 주문과 재고

OrderController.java의 `direct`는 POST /orders/direct로 들어온 상품 번호와 수량을 변환하고 세션의 아이디와 묶어 `buyNow`를 호출한다. 결과는 상세 화면으로 돌려보낸다. `cart`는 POST /orders/cart에서 `buyCart`를 호출하고 장바구니로 돌아간다. `addAttribute`는 URL에 붙일 상품 번호를, `addFlashAttribute`는 다음 화면에서 한 번 보여 줄 주문 번호나 오류를 전달한다.

OrderService.java의 두 진입점에 `@Transactional`이 있다. 한 번의 구매에서 실행한 여러 SQL을 묶어서 성공하면 확정하고, 처리 중 발생한 런타임 예외가 서비스 밖으로 전달되면 되돌린다. 컨트롤러는 서비스 호출이 끝난 뒤 예외를 받아 안내 문구를 표시한다.

| 단계 | OrderMapper.java와 OrderMapper.xml에서 볼 내용 |
|---|---|
| 1. lockCart | FOR UPDATE로 장바구니 행을 잠근다. 바로 구매는 해당 상품만, 전체 구매는 본인의 모든 행을 읽는다. 바로 구매는 장바구니에 없어도 가능하다. |
| 2. purchase | 두 경로가 공유하는 서비스 메서드다. 상품 번호와 수량을 담은 Line 목록을 순회한다. |
| 3. deductStock | 재고가 요청 수량 이상일 때만 차감하고 RETURNING price로 단가를 돌려준다. 결과가 없으면 구매를 취소한다. |
| 4. insertOrder | 서버에서 단가와 수량으로 합계를 계산한다. DB 정수 범위를 확인하고 주문 한 건을 저장해 order_id를 받는다. |
| 5. insertItem | 상품 종류별로 order_items에 단가와 수량을 저장한다. 이때 같은 주문 번호를 사용한다. |
| 6. 알림 저장 | NotificationMapper.createForOrder로 알림을 저장하고 이벤트를 발행한다. |
| 7. reduce 또는 remove | 바로 구매는 장바구니에 남은 수량을 계산한다. 전체 구매는 구매한 행을 삭제한다. 이후 트랜잭션을 확정한다. |

재고 차감의 핵심은 조건과 차감이 같은 SQL 안에 있다는 점이다.

```sql
UPDATE products SET stock = stock - #{quantity}
WHERE product_id = #{productId} AND stock >= #{quantity} AND #{quantity} > 0
RETURNING price
```

OrderMapper.xml에서 데이터를 바꾸는 이 문장이 `<select>`인 이유는 PostgreSQL이 UPDATE 결과로 가격을 반환하기 때문이다. `affectData="true"`는 이 쿼리가 데이터를 변경한다는 사실을 MyBatis에 알려 준다.

**실습 예시** 12,000원짜리 A를 2개, 5,000원짜리 B를 1개 구매하면 orders는 29,000원 한 건, order_items는 두 건이다. B의 재고가 부족하면 A의 재고 차감도 취소되고 장바구니가 유지된다. 결제 대행사 호출은 없다.

## 6. 판매 알림과 이메일

NotificationMapper.java와 NotificationMapper.xml에서 `createForOrder`가 주문 항목과 상품을 연결해 수신할 판매자를 찾는다. `WITH saved AS (...)`는 방금 저장한 알림의 판매자 번호와 메시지를 반환한다. 여기에 members를 연결해 이메일 주소와 메시지를 담은 Sale을 만든다. 한 주문에 상품 두 종류가 있으면 같은 판매자라도 알림과 메일이 각각 두 건 생긴다.

- **화면** — sales.html은 판매자 목록과 등록 화면에 포함되는 알림 영역이다. sales.js가 GET /seller/notifications를 호출한다. NotificationController.java의 `recent`가 세션 아이디를 NotificationService에 전달해 최근 10건을 Notice 목록으로 돌려준다. `@RestController`이므로 브라우저는 JSON을 받는다.
- **새 알림 판별** — 첫 조회에는 목록만 표시한다. 이후 응답 처리가 끝나고 5초 뒤 다시 요청해 직전 조회에 없던 번호가 있으면 6초 동안 팝업을 표시한다. 현재 코드는 DB의 is_read를 갱신하지 않는다.
- **메일** — MailService.java의 `@TransactionalEventListener`는 주문이 확정된 뒤에만 실행된다. `@Async`가 별도 스레드에서 네이버 SMTP로 판매자의 가입 이메일에 안내를 보낸다. 계정 설정 전에는 발송을 생략한다. 발송 실패는 로그에 기록되고 완료된 주문은 유지된다. 자동 재시도는 없다.

## 7. 디버거로 직접 따라가기

IntelliJ에서 ShopApplication을 디버그 모드로 한 번만 실행한다. 기존 서버가 8080 포트를 쓰고 있다면 먼저 중지한다. 각 줄 왼쪽 여백을 눌러 중단점을 설정하고 브라우저에서 해당 버튼을 눌러 본다.

| 중단점 | 확인할 변수와 질문 |
|---|---|
| MemberController.login의 세션 저장 부분 | member.getRole()은 어디에서 왔는가? |
| SessionInterceptor.preHandle | path와 role에 따라 allowed가 어떻게 달라지는가? |
| CartController.add | form의 quantity가 문자열에서 정수로 바뀌는 지점은 어디인가? |
| OrderService.purchase의 deductStock 호출 직후 | price와 total은 상품을 순회할 때 어떻게 변하는가? |
| MailService.sendSale | 주문 확정 후 어떤 상품의 메시지가 전달되는가? |

Lombok의 `@RequiredArgsConstructor`는 컴파일할 때 초기값이 없는 `final` 필드를 받는 생성자를 만든다. Spring이 이 생성자를 호출할 때 필요한 객체를 전달한다. MyBatis 인터페이스의 구현체는 실행 시 생성되므로 직접 작성한 구현 클래스가 없다. SQL을 읽고 싶을 때는 메서드와 같은 이름의 XML id를 찾으면 된다.

## 전체 소스 바로가기

- [ShopApplication.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/ShopApplication.java)
- [SessionInterceptor.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/config/SessionInterceptor.java)
- [WebConfig.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/config/WebConfig.java)
- [BuyerController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/product/BuyerController.java)
- [CartController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/cart/CartController.java)
- [FormNumbers.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/common/FormNumbers.java)
- [HomeController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/home/HomeController.java)
- [MemberController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/member/MemberController.java)
- [NotificationController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/notification/NotificationController.java)
- [OrderController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/order/OrderController.java)
- [ProductController.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/controller/product/ProductController.java)
- [Product.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/dto/Product.java)
- [CartMapper.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/mapper/cart/CartMapper.java)
- [MemberMapper.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/mapper/member/MemberMapper.java)
- [NotificationMapper.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/mapper/notification/NotificationMapper.java)
- [OrderMapper.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/mapper/order/OrderMapper.java)
- [ProductMapper.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/mapper/product/ProductMapper.java)
- [MailService.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/service/mail/MailService.java)
- [MemberService.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/service/member/MemberService.java)
- [OrderService.java](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/java/com/example/shop/service/order/OrderService.java)
- [application.properties](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/application.properties)
- [CartMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/CartMapper.xml)
- [MemberMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/MemberMapper.xml)
- [NotificationMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/NotificationMapper.xml)
- [OrderMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/OrderMapper.xml)
- [ProductMapper.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/mapper/ProductMapper.xml)
- [style.css](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/static/css/style.css)
- [sales.js](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/static/js/sales.js)
- [cart.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/cart.html)
- [detail.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/detail.html)
- [index.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/index.html)
- [login.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/login.html)
- [productForm.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/productForm.html)
- [sales.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/sales.html)
- [signup.html](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/src/main/resources/templates/signup.html)
- [schema.sql](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/sql/schema.sql)
- [pom.xml](https://github.com/UKjin9/small-shop/blob/v1.0.0-original/pom.xml)

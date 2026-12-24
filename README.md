# 작은상점

구매자는 상품을 찾아 장바구니에 담거나 바로 구매하고, 판매자는 자신의 상품과 최근 판매 알림을 확인한다. 실제 결제는 없다. React가 화면을 표시하고 Spring Boot가 세션, 재고, 주문을 처리한다.

[공개 개발 블로그](https://ukjin9-notes.chummybug64.chatgpt.site) · [학습 원고 15편](docs/study/README.md) · [변경 이유와 검증 결과](docs/testing/verification.md)

## 원본에서 달라진 점

[원본 v1.0.0-original](https://github.com/UKjin9/small-shop/tree/v1.0.0-original)과 비교할 때는 장바구니 수량 변경부터 따라가면 된다. React가 수량을 보내고 Spring MVC가 입력을 검증한다. MyBatis가 PostgreSQL에서 회원 번호와 재고를 확인해 행을 변경한다.

| 원본에서 해결할 문제 | 선택한 방법 | 확인 방법 |
| --- | --- | --- |
| 화면 이동과 주문 처리가 한 요청에 섞여 있었다 | React가 화면을 맡고 Spring Boot가 JSON과 상태 코드를 반환한다 | [장바구니 변경 전후](docs/study/03-coupling-cohesion.md) |
| 문자열 폼에서 수량을 직접 변환했다 | 요청 DTO에 양수 조건을 선언하고 `@Valid`로 검사한다 | [400과 409가 갈리는 지점](docs/study/15-annotation-reflection.md) |
| 상품 추가와 수량 설정이 모두 POST였다 | 추가는 POST, 수량 교체는 PUT으로 구분한다 | [같은 수량을 두 번 지정한 테스트](src/test/java/com/example/shop/cart/CartTest.java) |
| 같은 장바구니를 동시에 두 번 주문할 수 있었다 | 주문 트랜잭션에서 대상 행을 `FOR UPDATE`로 잠근다 | [두 요청으로 재현한 실험](docs/study/14-cart-lock.md) |

이번 변경은 `improvement/react-cart-api` 브랜치에 모았다. 이후 개선은 작업마다 새 `improvement/<주제>` 브랜치를 만든다. 앞선 변경이 필요한 작업은 해당 개선 브랜치에서 시작하고, 독립적인 작업은 기준 브랜치에서 시작한다.

## 실행 환경

### 1. 데이터베이스

빈 PostgreSQL DB를 준비해 [스키마](sql/schema.sql)를 한 번만 적용한다. `config/postgres.env`에 `POSTGRES_PASSWORD`를 설정하거나 같은 이름의 환경 변수를 사용한다. 다른 접속 주소와 사용자는 `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`으로 지정할 수 있다. `config/`는 Git에서 제외한다.

### 2. 백엔드

IntelliJ에서 루트의 [pom.xml](pom.xml)을 Maven 프로젝트로 연다. 프로젝트 SDK와 Maven 실행 JDK는 21 이상으로 지정한다. 작업 디렉터리를 프로젝트 루트로 두고 [ShopApplication](src/main/java/com/example/shop/ShopApplication.java)을 실행한다. Maven이 PATH에 있다면 `mvn spring-boot:run`으로도 시작할 수 있다.

변경 전 버전의 서버가 이미 떠 있다면 종료 후 새 소스로 다시 시작한다. 예전에 생성된 `target/*.jar`에 이번 수정이 들어 있지 않을 수 있다. API 서버는 `http://127.0.0.1:8080/api` 아래에서 동작한다.

### 3. React 화면

Node.js 22.12 이상을 권장한다. 별도 PowerShell에서 실행한다.

~~~powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
~~~

[작은상점 열기](http://127.0.0.1:5173/)에서 시작한다. 포트가 사용 중이면 Vite가 출력한 주소를 따른다. 기본 접속 주소의 8080은 API용이고 화면은 5173에서 제공한다. 처음 설치하거나 잠금 파일이 바뀐 경우에만 `npm.cmd ci`가 필요하다. 이후에는 `npm.cmd run dev`로 실행한다.

Vite는 `/api` 요청을 Spring으로 전달한다. 다른 포트로 API를 띄웠다면 프론트 실행 전 `$env:SHOP_API='http://127.0.0.1:다른포트'`로 지정한다. 두 앱의 배포 주기를 분리할 수 있고, 화면은 HTML 응답 구조와 관계없이 JSON을 사용한다. 별도 호스팅 시에는 React 경로를 index.html로 연결하고 `/api`를 Spring으로 전달하는 설정이 필요하다. 이 저장소는 로컬 실습용이다.


## 화면과 코드 연결

| 화면 | React | Spring API |
| --- | --- | --- |
| 로그인·가입 | [Auth.jsx](frontend/src/Auth.jsx) | `GET /api/session`, `POST /api/signup`, `POST /api/login`, `POST /api/logout` |
| 전체 상품·상세 | [Products.jsx](frontend/src/Products.jsx) | `GET /api/products`, `GET /api/products/{id}` |
| 판매자 목록·등록 | [Products.jsx](frontend/src/Products.jsx) | `GET /api/seller/products`, `POST /api/seller/products` |
| 최근 판매 알림 | [Sales](frontend/src/Products.jsx) | `GET /api/seller/notifications` |
| 장바구니 | [Cart.jsx](frontend/src/Cart.jsx) | `GET /api/cart`, `POST /api/cart/items` |
| 수량 설정·삭제 | [Cart.jsx](frontend/src/Cart.jsx) | `PUT /api/cart/items/{cartId}/quantity`, `DELETE /api/cart/items/{cartId}` |
| 바로 구매·전체 구매 | [Products.jsx](frontend/src/Products.jsx) · [Cart.jsx](frontend/src/Cart.jsx) | `POST /api/orders/direct`, `POST /api/orders/cart` |

화면 전환과 로그인 복원은 [main.jsx](frontend/src/main.jsx), HTTP 요청은 [api.js](frontend/src/api.js)를 보면 된다. 로그인 성공 시 세션을 교체한다. 세션 쿠키로 사용자를 구분하고, 서버에서 역할과 소유권을 확인한다. 변경 요청에는 `X-Requested-With: small-shop`을 붙인다. 프론트와 API는 같은 출처로 사용하며 다른 출처의 임의 요청을 허용하지 않는다.

## 도메인별 코드 읽기

백엔드는 `member`, `product`, `cart`, `order`, `notification`으로 나눴다. 각 기능에 필요한 컨트롤러와 서비스, 도메인 객체, DTO, 매퍼를 같은 패키지 아래 두었다. 세션과 예외 처리는 `common`에 모았다. MyBatis SQL은 [resources/mapper](src/main/resources/mapper)에 두었다.

[설계 변경 전후 비교](docs/architecture/domain-refactoring.md)에서 장바구니 요청이 도달하는 파일 순서와 주문 금액을 계산하는 과정을 볼 수 있다. 패키지 이동 전 버전을 실행했다면 Maven 프로젝트를 다시 불러오고 IntelliJ에서 Rebuild Project를 한 번 실행한다. 기존 클래스가 빌드 폴더에 남으면 같은 이름의 빈이 중복 등록될 수 있다.

## 세션과 요청·응답 DTO

[SecurityConfig](src/main/java/com/example/shop/common/config/SecurityConfig.java)는 구매자·판매자 API의 접근 규칙을 정의한다. 로그인과 회원가입, 세션 조회는 로그인 전에도 가능하다. 등록되지 않은 경로는 기본적으로 차단한다. [LoginSession](src/main/java/com/example/shop/common/auth/LoginSession.java)은 로그인 성공 시 이전 세션을 폐기하고 새 세션에 인증 정보와 회원 번호를 저장한다. `GET /api/session`은 로그인 상태에서 아이디와 역할만 반환하고 비로그인 상태에서 204를 반환한다.

[CartController](src/main/java/com/example/shop/cart/controller/CartController.java)는 `@SessionAttribute(LoginSession.MEMBER_ID)`로 회원 번호를 받는다. MyBatis는 회원 번호로 데이터를 조회하고, 현재 DB의 회원 역할과 소유권도 확인한다. 화면에 표시하는 로그인 ID와 DB 기본키인 회원 번호를 구분한다.

- [요청 DTO](src/main/java/com/example/shop/cart/dto/req)는 입력으로 받을 필드를 정의한다. 예를 들어 `CartQuantityReqDto`는 수량만 받는다. 장바구니 항목 번호는 URL에서, 회원 번호는 세션에서 읽는다.
- [응답 DTO](src/main/java/com/example/shop/cart/dto/res)는 화면에 전달할 필드를 정한다. `CartItemResDto.from`은 조회 결과에서 상품명, 가격, 재고 등 필요한 값만 복사한다. 비밀번호는 로그인 및 가입 요청에서만 받는다.

## 구매와 판매 알림

- 바로 구매는 선택한 수량만 구매한다. 같은 상품이 장바구니에 있다면 구매 수량만큼 줄이거나 해당 항목을 지운다.
- 장바구니에 같은 상품을 더 담으면 수량을 더한다. 수량 변경은 원하는 수량으로 교체한다. 변경하고 저장하지 않은 항목이 있으면 전체 구매 버튼이 비활성화된다.
- [OrderService](src/main/java/com/example/shop/order/service/OrderService.java)는 장바구니 조회와 잠금, 조건부 재고 차감, 주문과 판매 알림 저장, 장바구니 정리를 한 트랜잭션으로 묶는다. 재고가 부족하면 전체를 롤백한다.
- 판매자는 최근 10건을 확인한다. 직전 응답을 받은 후 5초가 지나면 다시 조회한다. 주문 커밋 후 이메일을 비동기로 보내며 실패 시 로그만 남긴다.
- 메일 설정이 없으면 발송을 생략한다. 네이버 SMTP를 사용하는 경우 [네이버 도움말](https://help.naver.com/service/30029/contents/21344?lang=ko)을 확인하고 `config/naver.properties`에 `spring.mail.username`과 `spring.mail.password`를 설정한다. 계정이 구성돼 있으면 **실제 메일이 발송**될 수 있다. 본인이 관리하는 주소만 사용한다.

## 테스트

순수 단위 테스트는 PowerShell에서 `mvn "-Dtest=OrderItemTest,MemberServiceTest" test`로 실행할 수 있다. 통합 테스트는 PostgreSQL 연결이 필요하다. Maven의 `test` 목표로 기본 테스트를 실행한다. 별도의 테스트 DB가 있을 때만 동시 주문 테스트를 추가한다. [재현 절차](docs/testing/verification.md)에 설정과 기대 결과를 적었다. 프론트는 `frontend`에서 `npm.cmd run build`로 빌드한다.

원본은 `v1.0.0-original` 태그로 보존했다. [기존 해설](docs/archive/SOURCE_GUIDE.md), [이전 개선 기록](docs/archive/IMPROVEMENTS.md), [학습 초안](docs/archive/backend-study.md), [초기 검토안](docs/archive/STUDY_REVIEW.md)은 전환 전 구조를 설명한다.

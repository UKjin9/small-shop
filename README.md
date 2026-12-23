# 작은상점

[전체 소스 해설과 디버깅 실습](SOURCE_GUIDE.md)

## 판매 알림과 메일

판매자 화면은 5초마다 최근 판매 알림 10건을 조회합니다. 주문 상품별로 알림을 저장하고 커밋 후 이메일을 보냅니다. 발송 실패 시 서버 로그에 기록하며 자동 재시도는 없습니다.

네이버 SMTP(smtp.naver.com, 465, SSL/TLS)를 사용합니다. 계정 설정 전에는 메일 발송을 생략합니다.

1. [네이버 IMAP/SMTP 사용](https://help.naver.com/service/30029/contents/21344?lang=ko)을 켜고 [애플리케이션 비밀번호](https://help.naver.com/service/5640/contents/8584?lang=ko)를 생성합니다.
2. 프로젝트 루트의 `config/naver.properties`에 발신 주소와 네이버 애플리케이션 비밀번호를 입력합니다. 표시용 공백을 빼고 저장합니다. 이 파일은 공유하지 않습니다.

```properties
spring.mail.username=sender@naver.com
spring.mail.password=
```

3. 서버를 다시 시작합니다. 이후 구매부터 판매자의 가입 이메일로 실제 메일을 보냅니다. 수신 주소를 인증하지 않으므로 실습할 때는 본인이 관리하는 주소로 가입하세요.

## 구매

상품 상세의 바로 구매는 선택한 수량만 구매하며 장바구니에 같은 상품이 있으면 그 수량만큼 뺍니다.
장바구니 전체 구매는 수량 변경 버튼으로 저장한 수량을 기준으로 합니다.
OrderService의 @Transactional 메서드에서 결제 없이 재고 차감, 주문 저장, 장바구니 정리를 함께 처리합니다.

## 실행

1. 이 PC의 로컬 PostgreSQL 17을 시작하려면 프로젝트 루트의 `start-db.cmd`를 실행합니다. 재부팅 후에도 이 파일로 시작합니다. 서버와 DBeaver 연결을 종료한 뒤 `stop-db.cmd`로 중지합니다.
2. IntelliJ에서 pom.xml을 Maven 프로젝트로 열고 프로젝트 SDK와 Maven 실행 JDK를 21 이상으로 설정합니다.
3. ShopApplication의 main을 실행하고 http://127.0.0.1:8080/ 에 접속합니다. 이미 서버가 실행 중이면 바로 접속합니다.
4. 회원 유형은 가입할 때만 선택합니다. 아이디와 비밀번호로 로그인하면 구매자는 /products, 판매자는 /seller로 이동합니다.

## DB 연결

DBeaver에서 `ShoppingMall-Local`을 엽니다. 호스트는 `127.0.0.1`, 포트는 `5432`, 데이터베이스는 `shoppingmall`, 사용자는 `postgres`입니다. 비밀번호를 요청하면 `config/postgres.env`의 등호 뒤 값을 입력합니다.

이 PC의 데이터 폴더는 `%LOCALAPPDATA%\ShoppingMallPG17\data`입니다. 기존 Docker 컨테이너 shoppingmall-db는 이전 시점의 복사본이며 이후 변경은 동기화되지 않습니다. 로컬 서버와 포트가 겹치므로 함께 실행하지 마세요.

application.properties에서 PostgreSQL의 shoppingmall DB에 연결합니다.
실행 작업 디렉터리를 pom.xml이 있는 프로젝트 루트로 지정합니다. DB 비밀번호는 `config/postgres.env`에서 읽습니다. 루트의 config 폴더는 Git과 JAR에서 제외합니다.
sql/schema.sql은 이미 적용했으므로 다시 실행할 필요가 없습니다.

## 코드 읽는 순서

입력값이 있는 폼은 `@RequestParam Map<String, String> form`으로 받습니다. HTML의 name이 키가 됩니다.
장바구니 추가를 예로 들면 CartController가 productId와 quantity를 숫자로 바꾸고 세션의 loginId와 함께 Map에 담습니다.
CartMapper.xml은 이 값을 `#{productId}`, `#{quantity}`, `#{loginId}`로 읽습니다.
장바구니 전체 구매와 로그아웃은 입력란이 없어 세션만 사용합니다. 상품 상세 링크의 id는 단일 URL 파라미터입니다.

- 가입은 templates/signup.html → MemberController → MemberService → MemberMapper → mapper/MemberMapper.xml의 INSERT 순서입니다.
- POST /login은 MemberController에서 처리합니다. MemberService가 MyBatis로 회원을 조회하고 BCrypt로 비밀번호를 검증합니다. 새 HttpSession에 회원 번호, 아이디, DB의 role을 저장합니다.
- WebConfig에 등록한 SessionInterceptor가 컨트롤러 실행 전에 로그인 여부와 경로별 권한을 확인합니다. HomeController는 회원 유형에 맞는 첫 화면을 선택합니다. 각 컨트롤러는 HttpSession을 받아 session.getAttribute("loginId")로 로그인 아이디를 직접 조회합니다.
- 로컬 실습용으로 폼 위조 방지 토큰 검증을 생략했습니다. 외부에 배포하기 전에 보호 기능을 적용하세요.
- 판매자는 ProductController에서 상품을 등록하고 자신의 상품만 조회합니다.
- 구매자는 BuyerController에서 전체 목록(/products)과 상세 화면(/products/detail?id=10)을 조회합니다. @RequestParam은 상세 조회에서는 URL의 id를, 장바구니 변경과 삭제에서는 폼의 cartId를 읽습니다.
- 로그아웃 폼은 POST /logout으로 세션을 종료합니다.
- 구매자는 상세 화면에서 장바구니에 담고 /cart에서 수량을 변경하거나 삭제합니다. CartMapper.xml에서 로그인한 회원의 항목만 조회하고 수정하는 조건과 중복 상품 수량을 더하는 ON CONFLICT 구문을 확인해 보세요.

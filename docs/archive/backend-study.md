# 주문 버튼을 두 번 누르면 어떻게 될까? 쇼핑몰로 배우는 백엔드 기본기

> 이 글은 React 전환 전의 학습 자료다. 실제 개선 결과와 주제별 예시는 [개발 노트 15편](../study/README.md)에서 확인한다.

장바구니에 마지막 남은 운동화 한 켤레를 담았다. 구매 버튼을 눌렀는데 화면이 멈췄다. 한 번 더 누르자 주문 완료 화면이 떴고, 상품 목록에는 여전히 재고가 1개로 보인다.

이때 개발자가 확인할 질문은 세 가지다.

- 같은 구매 요청이 두 번 도착해도 주문은 한 건만 생기는가?
- 다른 고객까지 동시에 구매하면 누가 마지막 한 켤레를 가져가는가?
- 주문이 끝났는데 왜 화면에는 재고가 남아 있는가?

각각 **멱등성, 동시성 제어, 데이터 일관성**에 관한 질문이다. 이 글에서는 Java와 Spring Boot, MyBatis, PostgreSQL로 만든 쇼핑몰을 따라가며 세 질문에 답한다. 실제 코드에서 확인한 내용과 학습용 설계 제안을 구분했다.

## 1. 코드를 읽기 쉽게 만드는 기준

### 결합도와 응집도

**결합도(Coupling)**는 한 모듈이 다른 모듈의 세부 사항에 얼마나 의존하는지 나타낸다. 주문 서비스가 메일 서버 주소, 인증 방식, 메일 문구까지 알면 메일 제공자를 바꿀 때 주문 코드도 고쳐야 한다. 메일 발송을 별도 컴포넌트로 옮기고 주문 완료 이벤트만 전달하면 주문 서비스가 알아야 할 정보가 줄어든다.

**응집도(Cohesion)**는 한 모듈 안에 모인 코드가 얼마나 밀접한 목적을 공유하는지 나타낸다. 할인 대상 판정과 할인액 계산은 같은 정책이 바뀔 때 함께 바뀐다. 둘을 한곳에 두면 정책을 이해하기 쉽다. 여기에 메일 HTML 생성까지 넣으면 서로 다른 이유로 같은 파일을 수정하게 된다.

코드 리뷰에서는 “정책 하나를 바꾸려면 몇 군데를 고쳐야 하는가?”와 “이 클래스가 바뀌는 이유를 한 문장으로 말할 수 있는가?”를 물어보자.

### SOLID를 주문 서비스에 적용하기

| 원칙 | 핵심 의미 | 쇼핑몰에서의 적용 |
| --- | --- | --- |
| S · 단일 책임 원칙(SRP) | 같은 이유로 바뀌는 코드를 모은다 | 주문 금액 계산과 홍보 메일 문구 편집을 분리한다 |
| O · 개방 폐쇄 원칙(OCP) | 예상되는 변경을 기존 핵심 로직의 수정 없이 확장할 수 있게 한다 | 할인 정책을 주입하면 새 정책을 추가해도 주문 계산 흐름을 유지할 수 있다 |
| L · 리스코프 치환 원칙(LSP) | 하위 타입은 상위 타입이 약속한 동작을 지켜야 한다 | 할인액이 0원 이상이고 원가 이하라는 약속을 모든 정책이 지킨다 |
| I · 인터페이스 분리 원칙(ISP) | 사용자가 쓰지 않는 기능에 의존하지 않게 한다 | 상품 목록 조회 전용 코드에는 가격 변경 권한까지 포함한 인터페이스가 필요 없다 |
| D · 의존 역전 원칙(DIP) | 상위 정책과 하위 구현이 추상화에 의존하게 한다 | 주문 서비스가 정의한 알림 발송 계약을 SMTP 어댑터가 구현한다 |

예를 들어 정액 할인 정책을 만들 때 다음 계약을 정했다고 하자.

```java
interface DiscountPolicy {
    // 입력은 0원 이상이다. 반환값은 0원 이상, 주문 금액 이하다.
    long discount(long amount);
}

class FixedDiscount implements DiscountPolicy {
    public long discount(long amount) {
        return Math.min(1_000L, amount);
    }
}
```

500원짜리 상품에도 무조건 1,000원을 반환하면 컴파일은 되지만 결제 금액은 음수가 된다. 이게 LSP 위반이다. 모든 구현에 0원, 500원, 1,000원, 2,000원 입력을 넣어 계약을 검사해 보자. 새 정책 추가가 쉬운지는 OCP, 추가한 정책을 안심하고 교체할 수 있는지는 LSP로 판단할 수 있다.

### 클린 코드 작성법

좋은 이름은 코드가 요구하는 조건을 드러낸다. 실제 바로 구매 메서드는 다음처럼 입력을 꺼낸다.

```java
long productId = (Long) params.get("productId");
int quantity = (Integer) params.get("quantity");
```

호출자가 키를 잘못 쓰거나 숫자 타입을 다르게 넣어도 컴파일러가 잡아 주지 못한다. 서비스 경계에 다음 타입을 도입하는 방법이 있다.

```java
record BuyNowCommand(long productId, int quantity) {
    BuyNowCommand {
        if (quantity < 1) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다.");
        }
    }
}
```

호출 형태를 `buyNow(String loginId, BuyNowCommand command)`로 바꾸면 구매자와 주문 입력이 구분된다. 구매자 ID는 인증된 세션에서 가져오고, 매퍼가 요구하는 형식으로 바꾸는 작업은 DB 호출 직전에 한다.

- 함수는 업무 단계에 맞게 나눈다. 바로 구매와 장바구니 구매가 공통으로 쓰는 재고 차감과 주문 저장은 `purchase()`로 묶을 수 있다.
- 주석에는 결정의 이유를 쓴다. 금액을 곱하기 전에 `long`으로 변환하는 이유는 중간 계산에서 발생할 수 있는 정수 오버플로다.
- 리팩터링 전후로 같은 테스트를 돌린다. 수량 0 거부, 재고 부족 시 전체 취소, 일부 구매 후 장바구니 잔량을 확인한다.

참고 자료는 [Robert C. Martin의 SOLID 설명](https://blog.cleancoder.com/uncle-bob/2020/10/18/Solid-Relevance.html)과 [Martin Fowler의 함수 추출](https://refactoring.com/catalog/extractFunction.html)이다.

## 2. 같은 상품이라는 말의 두 가지 의미

Java에서 **동일성(Identity)**은 두 참조가 같은 객체를 가리키는지, **동등성(Equality)**은 정해진 기준에 따라 두 객체의 값이 같은지를 뜻한다.

```java
record ProductId(long value) {}

ProductId a = new ProductId(7);
ProductId b = new ProductId(7);
ProductId c = a;

System.out.println(a == b);      // false
System.out.println(a.equals(b)); // true
System.out.println(a == c);      // true
System.out.println(new HashSet<>(List.of(a, b, c)).size()); // 1
```

참조 타입의 `==`는 동일성을 검사한다. 기본형의 `==`는 값을 비교한다. 일반 클래스가 상속하는 기본 `Object.equals()`는 동일성을 검사하지만, 위의 record는 구성 요소로 동등성을 판단하는 메서드를 자동 생성한다.

직접 `equals()`를 구현한다면 동등한 객체는 같은 `hashCode()`를 반환해야 한다. 해시값이 같아도 서로 다른 객체일 수 있다. HashMap 키에 쓰인 필드를 삽입 후 변경하면 검색할 때 다른 위치를 찾을 수 있으므로 불변 키가 유리하다.

**주문에 적용하면** 상품 번호와 수량이 같은 두 주문도 고객이 의도한 별개의 구매일 수 있다. 요청 본문이 같다는 사실만으로 중복 주문을 판정하면 정상 주문까지 막을 수 있다.

[Java Object의 equals와 hashCode 계약](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Object.html)

## 3. 응답을 잃어버렸을 때 다시 보내도 될까?

### 멱등성(Idempotency)

같은 요청을 한 번 보냈을 때와 여러 번 보냈을 때 서버에 의도한 효과가 같으면 멱등하다. 요청마다 로그가 남거나 응답 코드가 달라도 된다. 예를 들어 첫 삭제가 204, 두 번째 삭제가 404여도 상품이 삭제된 상태는 같다.

| 요청의 의미 | 초기 수량 | 한 번 실행 | 두 번 실행 | 멱등성 |
| --- | --- | --- | --- | --- |
| 수량을 3으로 설정 | 1 | 3 | 3 | 있음 |
| 수량을 3만큼 증가 | 1 | 4 | 7 | 없음 |

### PUT과 PATCH

PUT은 대상 리소스를 요청에 담긴 표현으로 생성하거나 교체한다. PATCH는 대상에 적용할 변경 내용을 전송한다. 기준은 URL이 가리키는 리소스의 범위다.

```http
PUT /carts/me/items/7 HTTP/1.1
Content-Type: application/json

{"quantity":3,"giftWrap":false}
```

여기서는 장바구니 상품 한 줄의 수정 가능한 전체 상태를 보냈다. 장바구니의 다른 상품들은 교체 대상에 포함되지 않는다. 생략한 필드의 처리 규칙은 API 계약에 명시해야 한다.

```http
PATCH /carts/me/items/7 HTTP/1.1
Content-Type: application/merge-patch+json

{"quantity":3}
```

JSON Merge Patch에서는 생략한 `giftWrap`이 그대로 유지된다. 객체 속성의 `null`은 해당 속성 삭제를 의미하며 배열은 통째로 교체된다. PUT은 HTTP 의미상 멱등하다. PATCH는 일반적으로 멱등성이 보장되지 않지만 위처럼 값을 지정하는 변경은 멱등하게 설계할 수 있다.

**멱등해도 다른 사람의 수정을 덮어쓸 수 있다.** 조회 당시 응답의 `ETag: "v7"`을 수정 요청의 `If-Match: "v7"`에 넣자. 서버가 현재 버전과 원자적으로 비교해 불일치 시 412 응답을 보내면, 클라이언트는 최신 내용을 다시 조회할 수 있다.

### POST 주문을 안전하게 재시도하는 설계

1. 사용자가 구매를 확정할 때 클라이언트가 고유한 키를 만든다. 통신 오류로 다시 보낼 때는 같은 `Idempotency-Key`를 사용한다.
2. 서버가 구매자, 작업 종류, 키 조합에 DB 유일 제약을 걸고 요청 내용의 요약값을 저장한다. 먼저 조회한 다음 제약 없이 저장하면 동시에 들어온 두 요청이 모두 통과할 수 있다.
3. 하나의 DB에서 처리할 수 있는 주문이라면 키 선점, 재고 차감, 주문 생성, 결과 저장을 한 트랜잭션에서 처리한다.
4. 이미 완료된 키와 같은 요청에는 기존 주문 번호를 반환한다. 같은 키에 다른 내용이 오면 충돌로 거절한다. 처리 중인 요청의 대기 방식과 키 보관 기간도 정한다.

외부 결제까지 있다면 DB 롤백만으로 승인된 결제를 취소할 수 없다. 결제사에도 동일한 결제 시도를 식별할 키를 전달하고, 응답이 끊긴 경우 승인 내역을 확인하는 복구 절차가 필요하다.

근거는 [HTTP 멱등성 및 PUT](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2.2), [PATCH 표준](https://www.rfc-editor.org/rfc/rfc5789.html), [JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396.html)에서 확인할 수 있다. [Stripe의 멱등 요청 문서](https://docs.stripe.com/api/idempotent_requests)는 실제 서비스의 구현 사례다.

## 4. 마지막 재고 한 개를 두 사람이 동시에 사려 한다면

고객 A와 B의 주문 키는 다르다. 두 요청 모두 정상이다. 두 사람이 재고 1을 읽고 각자 주문을 만든 뒤 재고를 0으로 저장하면, DB의 재고는 0인데 판매 수량은 2개가 된다. 이를 막으려면 재고 확인과 변경 사이에 다른 요청이 끼어드는 상황을 다뤄야 한다.

### 낙관적 락과 비관적 락

**낙관적 락(Optimistic Locking)**은 읽을 때 버전을 기억해 두고 수정할 때 그 버전이 여전히 유효한지 확인한다.

```sql
UPDATE products
SET stock = stock - 1, version = version + 1
WHERE product_id = 7 AND version = 5 AND stock >= 1;
```

두 요청이 버전 5를 읽었다면 먼저 성공한 요청이 6으로 올린다. 뒤의 요청이 0행을 수정했다면 버전 충돌, 품절, 상품 부재 등을 다시 확인한다. 모든 관련 쓰기 경로가 버전 규칙을 지켜야 한다. 실제 UPDATE 과정에서는 DB가 행 잠금을 사용할 수 있다.

**비관적 락(Pessimistic Locking)**은 변경하려는 행을 먼저 잠그고 판단한다.

```sql
BEGIN;
SELECT stock FROM products WHERE product_id = 7 FOR UPDATE;
-- 조회 결과가 충분할 때만 다음 변경을 진행한다.
UPDATE products SET stock = stock - 1
WHERE product_id = 7 AND stock >= 1;
COMMIT;
```

PostgreSQL에서 같은 행을 변경하거나 충돌하는 잠금을 얻으려는 트랜잭션은 대기할 수 있다. 일반 SELECT는 이전에 커밋된 값을 읽을 수 있다. 잠금 중에 외부 결제 응답을 기다리면 대기 시간이 길어진다. 여러 행을 잠글 때는 순서를 통일해 교착 상태 가능성을 줄인다.

| 상황 | 먼저 검토할 방법 | 비용 |
| --- | --- | --- |
| 충돌이 드문 상품 설명 편집 | 버전 기반 낙관적 락 | 충돌 시 재조회와 수정 내용 병합 |
| 여러 값을 읽고 판단한 뒤 함께 변경 | 짧은 트랜잭션과 비관적 락 | 대기와 교착 상태 처리 |
| 재고가 충분할 때만 차감 | 조건부 UPDATE | 변경 결과 확인과 실패 처리 |

### 실제 코드에서 발견한 차이

쇼핑몰의 `OrderMapper.xml`에서 `deductStock`은 `stock >= 요청 수량` 조건을 UPDATE에 넣고 `RETURNING price`로 가격을 받는다. 서비스는 결과가 없으면 예외를 던진다. 이 방식은 재고 조건을 변경 시점에 검사한다. 버전 번호를 비교하는 낙관적 락과 구분해 두자.

반면 `lockCart`의 이름과 주석은 장바구니 행 잠금을 의도하지만 실제 SELECT는 `ORDER BY product_id`에서 끝난다. 정렬만으로 행이 잠기지는 않는다. 재고가 넉넉하면 두 요청이 같은 장바구니를 읽어 각각 구매할 가능성이 있다.

개선 후보는 해당 SELECT 끝에 `FOR UPDATE`를 붙이고 기존 주문 트랜잭션 안에서 조회와 삭제를 마치는 것이다. 이미 존재하는 행에 대한 잠금이므로 빈 장바구니에 새로 들어오는 행까지 막지는 않는다. 바로 구매 요청의 중복 방지에는 별도로 멱등성 설계가 필요하다.

### 두 개의 SQL 창으로 재현하기

별도 연습 DB에서 첫 번째 창으로 아래 테이블을 한 번만 만든다. 두 창은 서로 다른 연결이어야 한다.

```sql
CREATE TABLE study_stock (id integer PRIMARY KEY, stock integer NOT NULL);
INSERT INTO study_stock VALUES (7, 1);
```

**창 A**에서 실행하고 커밋은 보류한다.

```sql
BEGIN ISOLATION LEVEL READ COMMITTED;
UPDATE study_stock SET stock = stock - 1
WHERE id = 7 AND stock >= 1 RETURNING stock;
```

**창 B**에서 같은 BEGIN과 UPDATE를 실행하면 A의 처리가 끝날 때까지 기다린다. 이제 A에서 `COMMIT;`을 실행한다. B는 변경된 행에 조건을 다시 평가한다. 예상 결과는 A가 재고 0을 반환하고 B가 0행을 변경하는 것이다. B에서도 `COMMIT;`으로 끝낸다.

다시 재고를 1로 설정하고 이번에는 A에서 ROLLBACK을 해 보자. A의 변경이 취소되므로 B가 한 건을 차감할 수 있다.

[PostgreSQL 행 잠금](https://www.postgresql.org/docs/current/explicit-locking.html#LOCKING-ROWS)과 [Martin Fowler의 낙관적 잠금 설명](https://martinfowler.com/eaaCatalog/optimisticOfflineLock.html)을 참고했다.

## 5. 데이터베이스 격리 수준

트랜잭션의 **원자성**은 여러 작업을 함께 성공시키거나 취소하는 성질이다. **격리성**은 여러 트랜잭션이 동시에 실행될 때 서로의 작업을 어떻게 관찰하는지에 관한 성질이다. 주문 저장과 재고 차감을 한 트랜잭션으로 묶어도 동시 실행 문제를 따로 검토해야 하는 이유다.

- **Dirty Read**는 다른 트랜잭션이 아직 커밋하지 않은 가격을 읽는 현상이다. 상대가 롤백하면 존재한 적 없는 가격으로 주문하게 된다.
- **Non-repeatable Read**는 같은 행을 두 번 읽었는데 그 사이 다른 트랜잭션이 커밋해 가격이 달라지는 현상이다.
- **Phantom Read**는 같은 조건으로 목록을 다시 조회할 때 다른 트랜잭션의 변경으로 조건에 맞는 행의 집합이 달라지는 현상이다.
- **직렬화 이상**은 동시 실행 결과를 어떤 순서의 순차 실행으로도 설명할 수 없는 경우다.

아래는 SQL 표준이 허용하는 현상이다. ‘가능’은 해당 현상이 반드시 발생한다는 뜻은 아니다.

| 격리 수준 | Dirty Read | Non-repeatable Read | Phantom Read | 직렬화 이상 |
| --- | --- | --- | --- | --- |
| Read Uncommitted | 가능 | 가능 | 가능 | 가능 |
| Read Committed | 방지 | 가능 | 가능 | 가능 |
| Repeatable Read | 방지 | 방지 | 가능 | 가능 |
| Serializable | 방지 | 방지 | 방지 | 방지 |

**PostgreSQL의 실제 동작**에는 차이가 있다. Read Uncommitted는 Read Committed처럼 동작한다. 기본값인 Read Committed에서는 일반 SELECT가 문장 시작 시점의 스냅샷을 본다. Repeatable Read에서는 첫 일반 쿼리 시점에 확보한 스냅샷을 유지해 팬텀 읽기도 막는다.

그런데 스냅샷이 고정돼도 문제가 생길 수 있다. 두 관리자가 “항상 판매 중인 상품을 하나 이상 유지한다”는 규칙을 검사한다. 둘 다 판매 상품이 두 개임을 보고 서로 다른 상품을 하나씩 판매 중지한다. 둘 다 커밋하면 판매 상품이 사라진다. 이를 **쓰기 편향(Write Skew)**이라고 한다. Serializable은 이런 실행을 모두 성공시키지 않으며, 애플리케이션은 직렬화 실패 시 판단에 사용한 조회부터 트랜잭션 전체를 재시도해야 한다.

[PostgreSQL 격리 수준과 동시 갱신 규칙](https://www.postgresql.org/docs/current/transaction-iso.html)

## 6. 주문이 끝났는데 화면에는 왜 재고가 남아 있을까?

### 강한 일관성과 최종적 일관성

여기서 강한 일관성은 단일 데이터 항목의 선형화 가능성 기준으로 설명한다.

| 구분 | 강한 일관성(Strong Consistency) | 최종적 일관성(Eventual Consistency) |
| --- | --- | --- |
| 쓰기 성공 응답 뒤에 시작한 읽기 | 해당 쓰기 또는 이후 쓰기의 결과를 본다 | 이전 값을 볼 수 있다 |
| 복제 지연이 생기면 | 최신 상태를 보장하려고 대기하거나 실패할 수 있다 | 읽기 가능한 복제본에서 과거 값을 줄 수 있다 |
| 적용 예 | 주문 확정 직전 재고 판단에 필요한 최신 상태 | 검색 색인, 인기 상품 집계 |

최종적 일관성은 추가 변경이 멈추고 전파가 정상적으로 계속되면 복제본이 같은 값으로 수렴한다는 보장이다. ‘3초 안에 반영’ 같은 시간 제한은 별도 약속이다. 강한 읽기를 사용해도 읽기와 차감 사이의 경쟁은 남으므로 주문 확정에는 조건부 갱신 같은 제어가 필요하다.

### Cache-Aside 패턴

애플리케이션이 캐시와 원본 DB 사이에서 조회와 저장을 직접 관리한다.

1. 상품 7을 요청하면 `product:7` 키로 캐시를 확인한다.
2. 값이 있으면 바로 반환한다. 이를 캐시 히트라고 한다.
3. 값이 없으면 DB에서 읽고 만료 시간(TTL)을 설정해 캐시에 저장한 뒤 반환한다.
4. 상품을 변경하면 DB 커밋이 성공한 뒤 해당 캐시 키를 삭제한다. 다음 조회가 새 값으로 채운다.

**커밋 후 삭제해도 오래된 값이 살아나는 경우**가 있다.

| 순서 | 조회 요청 A | 주문 요청 B |
| --- | --- | --- |
| 1 | 캐시가 비어 DB에서 재고 1을 읽음 | |
| 2 | 캐시 저장 직전에 지연됨 | 재고 0을 커밋하고 캐시 삭제 |
| 3 | 뒤늦게 캐시에 재고 1을 저장 | |

TTL은 오래된 값이 남는 시간을 줄인다. 더 엄격한 요구가 있다면 별도로 유지하는 최신 버전과 비교해 과거 값의 저장을 거부하거나, 주문 직후 조회는 원본으로 보낸다. 캐시 삭제 실패에 대비해 재처리 경로도 둔다. 캐시를 사용한다고 수렴이 자동으로 보장되지는 않는다.

### HTTP Cache-Control 헤더

서버 내부 캐시를 지워도 브라우저나 CDN에 응답이 남을 수 있다. HTTP 응답의 `Cache-Control`은 이런 캐시가 응답을 저장하고 재사용하는 규칙을 전달한다.

| 응답 지시어 | 의미 |
| --- | --- |
| `max-age=60` | 응답 나이가 60초 미만인 동안 신선한 것으로 취급 |
| `s-maxage=300` | 공유 캐시에서 max-age보다 우선하는 신선도 기간 |
| `public` | 다른 제한이 없다면 공유 캐시 저장을 명시적으로 허용 |
| `private` | 브라우저 같은 전용 캐시에만 저장 허용 |
| `no-cache` | 저장할 수 있지만 재사용 전에 원 서버 검증 필요 |
| `no-store` | 해당 요청과 응답을 캐시에 저장하지 않도록 지시 |
| `must-revalidate` | 신선도가 만료된 뒤에는 검증 성공 없이 재사용 금지 |

모두에게 같은 상품 설명은 `Cache-Control: public, max-age=60, s-maxage=300`을 적용할 수 있다. 민감한 주문 상세는 `Cache-Control: no-store`를 검토한다. 예시 시간은 서비스의 허용 지연에 맞춰 조정한다.

```http
HTTP/1.1 200 OK
Cache-Control: no-cache
ETag: "product-7-v5"
```

브라우저가 다음 GET에 `If-None-Match: "product-7-v5"`를 보내면 서버는 변경이 없을 때 304로 응답하고 브라우저는 저장한 본문을 재사용한다. 내용이 바뀌었다면 새 본문과 ETag를 200으로 받는다. 앞서 수정 충돌을 막을 때 쓴 `If-Match`와 역할을 비교해 보자.

참고 자료는 [AWS의 읽기 일관성 사례](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/HowItWorks.ReadConsistency.html), [Microsoft의 Cache-Aside 패턴](https://learn.microsoft.com/en-us/azure/architecture/patterns/cache-aside), [RFC 9111의 Cache-Control](https://www.rfc-editor.org/rfc/rfc9111.html#section-5.2)이다.

## 7. 주문 확인 메일을 기다려야 할까?

### 동기와 비동기, 블로킹과 논블로킹

두 쌍은 관찰하는 대상이 다르다. 여기서는 Java API를 사용하는 호출자 입장에서 구분한다.

- **동기(Synchronous)**는 호출 흐름 안에서 작업 결과를 직접 받는다.
- **비동기(Asynchronous)**는 작업을 요청하고 완료 결과를 나중에 Future, 콜백, 이벤트 등으로 받는다.
- **블로킹(Blocking)**은 호출한 스레드가 결과나 진행 조건을 기다리며 다음 코드로 넘어가지 못한다.
- **논블로킹(Non-blocking)**은 당장 진행할 수 없을 때도 제어권을 돌려준다.

| 조합 | Java에서 관찰할 수 있는 동작 |
| --- | --- |
| 동기 + 블로킹 | `HttpClient.send()`가 응답을 돌려줄 때까지 기다린다 |
| 동기 + 논블로킹 | 논블로킹 SocketChannel에서 직접 read를 호출해 현재 읽은 바이트 수를 받는다. 0이면 나중에 다시 시도한다 |
| 비동기 + 블로킹 대기 | `sendAsync()`로 작업을 시작한 뒤 곧바로 미완료 Future의 `get()`에서 기다린다 |
| 비동기 + 논블로킹 호출 | `sendAsync()`에 `thenAccept()`를 연결하고 호출자는 다른 일을 진행한다 |

세 번째 행에서는 작업 시작과 결과 대기가 서로 다른 호출이다. 네 번째 행도 내부의 모든 스레드가 논블로킹이라는 보장은 없다. 논블로킹 read를 쉬지 않고 반복하면 CPU를 낭비하므로 여러 연결을 처리할 때는 Selector로 준비된 채널을 확인할 수 있다.

주문 완료 메일은 주문 커밋 후에만 보내는 편이 좋다. Spring의 `@TransactionalEventListener`는 기본적으로 커밋 이후에 실행되지만 그 자체로 별도 스레드 실행을 보장하지 않는다. 응답 지연을 줄이려면 실행기를 통한 비동기 처리를 검토한다. 서버가 중단돼도 발송 요청을 잃지 않아야 한다면 주문과 같은 트랜잭션에 발송할 이벤트를 저장하고 별도 작업자가 읽어 발송하는 **트랜잭셔널 아웃박스**를 고려한다. 재처리 때 같은 이벤트를 식별할 방법도 필요하다.

[Java HttpClient](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/HttpClient.html)와 [SelectableChannel](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/channels/SelectableChannel.html), [Spring 트랜잭션 이벤트](https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html)

## 8. 어노테이션은 어떻게 동작할까?

어노테이션(Annotation)은 클래스나 메서드 등에 붙이는 메타데이터다. 실제 동작은 그 정보를 읽는 컴파일러, 어노테이션 프로세서, 프레임워크 등이 담당한다.

| 보존 정책 | 정보가 남는 범위 |
| --- | --- |
| SOURCE | 컴파일 과정에서 사용하고 클래스 파일에 남기지 않는다. 예를 들어 @Override가 있다 |
| CLASS | 클래스 파일에 남지만 런타임 리플렉션으로 읽을 수 있다고 보장하지 않는다. 기본 정책이다 |
| RUNTIME | 실행 중 리플렉션으로 조회할 수 있다 |

**리플렉션(Reflection)**은 실행 중 클래스 정보를 조사하고 메서드 등을 동적으로 호출할 수 있는 Java 기능이다. 다음 코드를 UTF-8로 저장한 뒤 `javac -encoding UTF-8 Demo.java`로 컴파일하고 `java Demo`로 실행해 보자. JDK 17에서 `java Demo.java`로 바로 실행하면 먼저 선언된 Timed에서 main을 찾으므로 컴파일과 실행을 나눠 진행한다.

```java
import java.lang.annotation.*;
import java.lang.reflect.Method;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Timed {}

public class Demo {
    @Timed
    public void order() {
        System.out.println("주문 처리");
    }

    public static void main(String[] args) throws Exception {
        Method method = Demo.class.getDeclaredMethod("order");
        if (method.isAnnotationPresent(Timed.class)) {
            System.out.println("측정 대상 발견");
        }
        method.invoke(new Demo());
    }
}
```

`@Target`은 표식을 붙일 수 있는 위치를 지정한다. 위 코드에서 `RUNTIME`을 `CLASS`로 바꿔 다시 컴파일하면 ‘측정 대상 발견’은 출력되지 않지만 ‘주문 처리’는 출력된다. 표식 확인과 메서드 실행은 독립적이기 때문이다.

Spring은 빈을 구성할 때 어노테이션 정보 등을 바탕으로 어떤 부가 기능을 적용할지 판단할 수 있다. 매 요청마다 모든 클래스를 리플렉션으로 검색할 필요는 없다. 컴파일 시점에 처리되는 어노테이션도 있으므로 모든 어노테이션을 리플렉션과 동일시하면 안 된다.

[Java RetentionPolicy](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/annotation/RetentionPolicy.html)와 [Reflection API](https://docs.oracle.com/javase/tutorial/reflect/index.html)

## 9. AOP로 바로 구매와 장바구니 구매의 처리 시간 측정하기

AOP(Aspect-Oriented Programming, 관점 지향 프로그래밍)는 여러 업무 흐름에 반복해서 등장하는 관심사를 한곳에 정의하고 필요한 지점에 적용하는 방식이다. 예를 들어 주문 금액 계산은 주문 업무에 속하고, 여러 메서드의 실행 시간 측정은 횡단 관심사에 해당한다.

### 이미 쓰고 있는 AOP 찾기

쇼핑몰의 `OrderService.buyNow()`와 `buyCart()`에는 이미 `@Transactional`이 있다. 일반적인 Spring 프록시 방식에서 호출은 다음 순서로 흐른다.

1. 컨트롤러가 주입받은 주문 서비스 프록시를 호출한다.
2. 트랜잭션 인터셉터가 설정에 따라 트랜잭션을 시작하거나 기존 트랜잭션에 참여한다.
3. 실제 서비스가 내부의 `purchase()`를 호출해 재고를 차감하고 주문을 저장한다.
4. 새 트랜잭션을 시작한 경우 정상 종료하면 커밋하고 예외 발생 시 롤백 규칙을 적용한다. 기본적으로 RuntimeException과 Error가 롤백 대상이다.

private 메서드인 `purchase()`도 바깥 메서드의 트랜잭션 안에서 실행된다. 다만 같은 객체 내부 호출은 프록시를 거치지 않으므로 내부 메서드에 별도의 AOP 설정을 붙여도 새로 적용되지 않는다.

### 개선 제안과 코드

두 구매 경로 중 어느 쪽에서 지연이 발생하는지 비교하고 싶다. 각 메서드에 타이머와 예외 처리 코드를 복사하면 측정 형식을 바꿀 때마다 두 곳을 고쳐야 한다. 앞에서 만든 `@Timed`를 두 public 메서드에 붙이고 측정을 한곳에 모아 보자.

Spring Boot 3.x 프로젝트에서 `spring-boot-starter-aop`를 의존성에 추가한다고 가정한다. 아래는 학습용 제안이다. `Timed.java`는 서비스에서 import할 수 있도록 앞의 선언을 `public @interface Timed {}`로 바꾸고 Aspect와 같은 패키지에 둔다.

```java
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class TimingAspect {
    private static final Logger log =
        LoggerFactory.getLogger(TimingAspect.class);

    @Around("@annotation(timed)")
    public Object measure(ProceedingJoinPoint call, Timed timed)
            throws Throwable {
        long start = System.nanoTime();
        boolean returned = false;
        try {
            Object result = call.proceed();
            returned = true;
            return result;
        } finally {
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            log.info("method={} returned={} elapsedMs={}",
                call.getSignature().toShortString(), returned, elapsedMs);
        }
    }
}
```

| AOP 용어 | 예제에서 찾기 |
| --- | --- |
| Aspect | 측정 기능을 모은 TimingAspect |
| Join Point | Spring AOP가 가로챌 수 있는 빈의 메서드 실행 지점 |
| Pointcut | `@annotation(timed)`가 측정할 메서드를 선택하는 조건 |
| Advice | `measure()`가 호출 전후에 수행하는 부가 작업 |
| Proxy | 실제 서비스 앞에서 적용 대상 Advice를 실행하는 대리 객체 |

`proceed()`가 다음 인터셉터 또는 실제 메서드로 호출을 넘긴다. 주문에서는 정확히 한 번 호출해야 한다. 예외를 잡아 정상값으로 바꾸면 트랜잭션 처리에도 영향을 줄 수 있으므로 여기서는 그대로 전파한다. `finally` 덕분에 실패한 호출의 시간도 기록된다.

로그의 `returned=true`는 감싼 호출이 정상 반환했다는 의미다. 트랜잭션 Advice와의 순서에 따라 커밋 시간이 측정에서 빠질 수 있다. 실제 주문 성공 건수는 커밋 이후의 결과로 집계하자. 개인정보가 포함될 수 있는 인자 전체도 로그에서 제외했다.

### 적용 후 검증할 항목

- Spring에서 주입받은 빈을 통해 바로 구매와 장바구니 구매를 실행한다. 각각 시간 로그가 한 번씩 남아야 한다.
- 두 번째 상품에서 재고 부족을 발생시킨다. 예외가 전달되고 첫 번째 상품의 차감이 롤백되며 실패 로그가 남는지 확인한다.
- 측정 전후의 주문 번호 반환과 장바구니 잔량이 같은지 비교한다.
- 느린 요청이 발견되면 SQL 실행 시간과 잠금 대기를 나눠 확인한다. 전체 시간만으로 병목의 원인을 확정할 수 없다.

재고 차감, 금액 계산, 장바구니 제거는 주문의 결과를 결정하므로 서비스 코드에서 순서를 읽을 수 있게 유지한다. AOP로 처리 시간을 측정해도 앞에서 발견한 SQL의 잠금 누락은 따로 수정해야 한다.

참고 자료는 Spring 공식 문서의 [프록시와 내부 호출](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html), [Around Advice](https://docs.spring.io/spring-framework/reference/core/aop/ataspectj/advice.html), [선언적 트랜잭션](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html)이다.

## 10. 복습하기

처음의 운동화 주문 사례로 돌아가 다음 질문에 답해 보자.

1. **재고가 100개라면 조건부 UPDATE만으로 더블 클릭을 막을 수 있을까?** 두 요청 모두 재고 조건을 만족한다. 같은 구매 시도를 구분하는 키와 중복 처리를 막는 제약이 필요하다.
2. **서로 다른 고객이 마지막 한 개를 주문했다면 멱등 키로 해결될까?** 각자의 키가 다르다. DB가 재고 조건을 확인하면서 원자적으로 차감해야 한다.
3. **DB 재고가 0인데 상품 페이지가 1을 표시한다면 어디부터 볼까?** 원본 DB와 읽기 복제본, 애플리케이션 캐시, CDN과 브라우저 응답을 차례로 비교한다.
4. **메일을 커밋 후에 보내면 주문 응답도 바로 끝날까?** 실행 시점과 실행 스레드는 별개의 문제다. 리스너가 응답 스레드에서 얼마나 오래 실행되는지 확인한다.
5. **측정 어노테이션을 붙였는데 로그가 없다면?** 런타임 보존 여부, Aspect 빈 등록, 포인트컷 일치 여부, 프록시를 통한 호출 여부를 확인한다.

주문 장애를 조사할 때는 먼저 같은 구매 시도가 몇 번 도착했는지, DB에서 몇 건이 커밋됐는지, 사용자가 어느 시점의 데이터를 봤는지 구분하자. 이 세 가지를 확인하면 재시도 처리, 트랜잭션, 캐시 중 어디를 먼저 살펴볼지 정할 수 있다.

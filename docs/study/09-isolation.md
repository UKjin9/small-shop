# 한 트랜잭션에서 재고가 10개였다가 9개가 된 이유

PostgreSQL 17에서 연결 두 개를 열었다. 같은 SELECT를 세 번 실행하고 다른 연결의 커밋 시점에 따라 무엇이 달라지는지 기록했다.

## 한 연결은 읽고, 다른 연결은 쓴다

격리 수준은 동시에 실행되는 트랜잭션들이 서로의 변경을 언제 볼 수 있고 어떤 결과를 허용하는지 정한다. 기본 설정을 추측하지 않으려면 `SHOW transaction_isolation`부터 실행하면 된다. 실험한 PostgreSQL 17.12의 기본값은 Read Committed였다.

테스트용 DB에 상품 한 줄만 두고 연결 A와 B를 사용했다. 매번 초기 재고를 10으로 되돌렸다. B가 재고를 9로 바꿀 때 A의 조회 결과를 기록했다. 아래 표는 JDBC 연결 두 개로 실행한 결과다.

| A의 격리 수준 | 첫 조회 | B가 수정 후 커밋 전 | B가 커밋한 뒤 | A도 종료하고 다시 조회 |
| --- | --- | --- | --- | --- |
| Read Uncommitted | 10 | 10 | 9 | 9 |
| Read Committed | 10 | 10 | 9 | 9 |
| Repeatable Read | 10 | 10 | 10 | 9 |
| Serializable | 10 | 10 | 10 | 9 |

## 두 SQL 창으로 따라 하기

비어 있는 실습용 DB에서 한 번만 테이블을 만든다. 서로 다른 연결에서 볼 수 있도록 일반 테이블을 사용하고 생성 작업을 커밋한다.

~~~sql
CREATE TABLE visibility_check (id int PRIMARY KEY, stock int);
INSERT INTO visibility_check VALUES (1, 10);
~~~

연결 A에서 먼저 읽는다. 아래 첫 줄의 격리 수준을 바꿔가며 비교할 수 있다.

~~~sql
BEGIN ISOLATION LEVEL READ COMMITTED;
SELECT stock FROM visibility_check WHERE id = 1;
~~~

연결 B에서 재고를 바꾸고 잠시 멈춘다.

~~~sql
BEGIN;
UPDATE visibility_check SET stock = 9 WHERE id = 1;
~~~

A에서 같은 SELECT를 한 번 실행하고, B에서 `COMMIT`한다. 이제 A에서 아래 두 조회를 비교한다.

~~~sql
SELECT stock FROM visibility_check WHERE id = 1;
COMMIT;
SELECT stock FROM visibility_check WHERE id = 1;
~~~

## 무엇을 관찰했나

- 커밋하지 않은 값을 읽는 **더티 리드**는 관찰되지 않았다. PostgreSQL은 Read Uncommitted도 Read Committed로 처리한다.
- 같은 행을 다시 조회했을 때 값이 바뀌는 **반복 불가능 읽기**가 Read Committed에서 관찰됐다. 각 문장이 시작할 때 새로운 스냅샷을 보기 때문이다.
- Repeatable Read에서는 첫 데이터 조회로 잡은 스냅샷을 유지했다. PostgreSQL의 이 수준은 조건을 만족하는 행 집합이 달라지는 **팬텀 읽기**도 방지한다. 이번 단일 행 실험 자체로 팬텀을 측정한 것은 아니다.

## 가장 높은 수준을 기본으로 쓰면 될까

표만 보면 마지막 두 단계가 같다. 두 트랜잭션이 서로 다른 행을 고쳐 공동 규칙을 깨는 경우에는 차이가 생긴다. Serializable은 성공한 트랜잭션의 결과가 어떤 직렬 실행 순서와 일치하도록 필요할 때 한쪽을 실패시킨다. 이 경우 애플리케이션이 전체 트랜잭션을 다시 시작할 준비가 필요하다.

작은상점에서는 모든 요청의 격리 수준을 높이지 않았다. 주문할 장바구니 행을 읽는 위치에서만 잠금을 추가하고, 재고는 실제 차감 시점에 확인했다.

## 참고 자료

- [PostgreSQL 17 · Transaction Isolation](https://www.postgresql.org/docs/17/transaction-iso.html)

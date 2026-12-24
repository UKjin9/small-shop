# 작은상점 개발 노트

[공개 블로그](https://ukjin9-notes.chummybug64.chatgpt.site)에 올린 15편의 Markdown 원고다. 각 글에서 직접 관찰한 결과와 학습용 코드, 앞으로 검토할 제안을 구분했다.

| 공개 글 | 로컬 파일 |
| --- | --- |
| [SOLID](https://ukjin9-notes.chummybug64.chatgpt.site/posts/solid/) | [원고](01-solid.md) |
| [클린 코드](https://ukjin9-notes.chummybug64.chatgpt.site/posts/clean-code/) | [원고](02-clean-code.md) |
| [결합도와 응집도](https://ukjin9-notes.chummybug64.chatgpt.site/posts/coupling-cohesion/) | [원고](03-coupling-cohesion.md) |
| [동일성과 동등성](https://ukjin9-notes.chummybug64.chatgpt.site/posts/identity-equality/) | [원고](04-identity-equality.md) |
| [멱등성](https://ukjin9-notes.chummybug64.chatgpt.site/posts/idempotency/) | [원고](05-idempotency.md) |
| [PUT과 PATCH](https://ukjin9-notes.chummybug64.chatgpt.site/posts/put-patch/) | [원고](06-put-patch.md) |
| [Cache Aside](https://ukjin9-notes.chummybug64.chatgpt.site/posts/cache-aside/) | [원고](07-cache-aside.md) |
| [Cache-Control](https://ukjin9-notes.chummybug64.chatgpt.site/posts/cache-control/) | [원고](08-cache-control.md) |
| [DB 격리 수준](https://ukjin9-notes.chummybug64.chatgpt.site/posts/isolation/) | [원고](09-isolation.md) |
| [최종적 일관성](https://ukjin9-notes.chummybug64.chatgpt.site/posts/eventual-consistency/) | [원고](10-eventual-consistency.md) |
| [강한 일관성과 최종적 일관성](https://ukjin9-notes.chummybug64.chatgpt.site/posts/consistency-models/) | [원고](11-consistency-models.md) |
| [Sync·Async와 Blocking·Non-blocking](https://ukjin9-notes.chummybug64.chatgpt.site/posts/async-blocking/) | [원고](12-async-blocking.md) |
| [AOP](https://ukjin9-notes.chummybug64.chatgpt.site/posts/spring-aop/) | [원고](13-spring-aop.md) |
| [낙관적 락과 비관적 락](https://ukjin9-notes.chummybug64.chatgpt.site/posts/cart-lock/) | [원고](14-cart-lock.md) |
| [어노테이션과 리플렉션](https://ukjin9-notes.chummybug64.chatgpt.site/posts/annotation-reflection/) | [원고](15-annotation-reflection.md) |

## 프로젝트에서 확인한 결과

- 장바구니 동시 구매는 [테스트](../../src/test/java/com/example/shop/order/OrderConcurrencyTest.java)와 [주문 쿼리](../../src/main/resources/mapper/OrderMapper.xml)를 함께 읽는다.
- 같은 수량을 두 번 저장하는 경우와 본인 소유권은 [CartTest](../../src/test/java/com/example/shop/cart/CartTest.java), 주문 롤백은 [OrderTest](../../src/test/java/com/example/shop/order/OrderTest.java)에서 확인한다.
- 상품 설명 캐시, 요청 키 기반 중복 방지, 시간 측정용 AOP는 학습 예시다. 현재 실행 코드에 있는 기능과 구분한다.

이 폴더는 게시 시점의 원고 사본이다. 프로젝트에서 글을 수정하거나 GitHub에 올리는 것만으로 Sites에 자동 반영되지는 않는다. 다음 수정은 원고와 Sites의 해당 글을 함께 갱신하고 공개 결과를 확인한다.

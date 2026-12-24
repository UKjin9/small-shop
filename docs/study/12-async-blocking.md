# 이메일을 보내는 동안 누가 기다릴까?

주문을 끝낸 스레드와 메일 서버의 응답을 기다리는 스레드를 따로 그려 보면 동기·비동기와 블로킹·논블로킹이 구분된다.

## 질문을 두 개로 나누기

동기와 비동기는 문맥에 따라 다르게 쓰인다. 여기서는 호출한 작업의 완료를 어떻게 이어받는지와 대기하는 동안 스레드가 무엇을 할 수 있는지로 나눠 본다.

- **동기(Sync)** 호출에서는 그 호출 흐름 안에서 결과를 얻고 다음 단계로 넘어간다.
- **비동기(Async)** 처리에서는 먼저 작업을 맡기고 완료 이벤트나 Future 등을 통해 나중에 결과를 받을 수 있다.
- **블로킹(Blocking)** 호출은 필요한 결과가 준비될 때까지 호출 스레드를 대기시킬 수 있다.
- **논블로킹(Non-blocking)** 호출은 준비된 데이터가 없으면 그 사실을 바로 알려 호출자가 다른 일을 할 수 있게 한다.

예를 들어 Java의 논블로킹 SocketChannel에서 읽을 데이터가 없으면 `read`가 0을 반환할 수 있다. 호출자는 다음에 언제 확인할지 정해야 한다. 반대로 비동기 작업을 시작해도 곧바로 아직 끝나지 않은 결과에 `get()`을 호출하면 그 자리에서 스레드가 기다린다.

## 주문 커밋과 메일 발송의 순서

작은상점에는 두 설정이 함께 있었다. 다음은 핵심 부분을 줄인 예다.

~~~java
@Async
@TransactionalEventListener
public void notifySeller(Sale sale) {
    sender.send(createMail(sale));
}
~~~

1. 주문 서비스에서 재고를 차감하고 주문과 판매 알림을 저장한 뒤 이벤트를 발행한다.
2. `@TransactionalEventListener`의 기본 단계는 AFTER_COMMIT이다. 트랜잭션이 성공해야 리스너가 실행될 조건이 충족된다.
3. 비동기 실행을 활성화한 환경에서 `@Async`가 호출을 작업 실행기로 넘긴다. 정상적으로 위임되면 주문 요청 스레드는 메일 전송 완료를 기다리지 않아도 된다.
4. 실제 SMTP 호출을 맡은 작업 스레드는 네트워크 응답을 기다리며 블로킹될 수 있다.

## 어노테이션 하나를 빼면

`@Async`만 제거하면 커밋 뒤에 발송하는 순서는 남는다. 하지만 리스너가 같은 스레드에서 실행되면 메일 서버가 느린 만큼 응답이 늦어질 수 있다. 반대로 커밋 시점과 무관하게 비동기 호출만 하면 나중에 롤백될 주문을 미리 알릴 위험이 있다.

## 무엇을 검증하고 무엇을 남겼나

실습에서는 외부 발송을 끈 상태에서 주문 뒤 판매자 알림이 보이고, 롤백 뒤에는 알림이 남지 않는 것을 확인했다. 실제 SMTP 전송 속도나 수신 성공을 측정하지 않았다.

이미 작업 위임과 커밋 이후 처리가 있으므로 비동기 계층을 더 만들지 않았다. 메일이 반드시 도착해야 하는 요구가 생기면 실패를 기록하고 재시도할 수 있어야 한다. 실행기가 가득 찼을 때 작업을 거부하는 경우와 재시도 도중 같은 메일이 두 번 나가는 경우도 살펴봐야 한다.

## 참고 자료

- [Spring · @Async와 작업 실행기](https://docs.spring.io/spring-framework/reference/integration/scheduling.html)
- [Spring · Transaction-bound Events](https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html)
- [Oracle · SelectableChannel의 블로킹 모드](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/channels/SelectableChannel.html)

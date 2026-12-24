# 주문 시간을 재는 코드는 어디에 둘까?

바로 구매와 장바구니 구매를 함께 관찰하려면 같은 타이머가 두 군데 필요하다. Spring AOP가 개입할 지점과 오히려 드러내야 할 업무 규칙을 구분한다.

## 이미 사용하던 AOP

주문 코드를 읽다 보면 `@Transactional`이 붙은 메서드 안에 커밋이나 롤백을 직접 호출하는 코드가 없다. Spring의 기본 프록시 방식에서는 외부에서 빈을 호출할 때 대리 객체가 먼저 요청을 받고 트랜잭션 처리를 적용한다.

AOP는 여러 기능에서 반복되는 관심사를 모아 선택한 지점에 적용하는 방식이다. 메서드 실행 시간을 기록하는 예제로 용어를 연결해 보자.

| 용어 | 주문 시간 측정에서 하는 일 |
| --- | --- |
| 조인 포인트 | Spring 빈의 메서드가 실행되는 지점 |
| 포인트컷 | 그중 시간 측정 표시가 있는 메서드를 선택하는 조건 |
| 어드바이스 | 시작 시각을 읽고 결과가 돌아오면 소요 시간을 기록하는 코드 |
| 애스펙트 | 조건과 실행할 동작을 한곳에 모은 구성 요소 |

## 타이머를 옮기는 최소 예제

아래는 AOP 의존성이 있는 연습 프로젝트에서 쓸 수 있는 예제다. 먼저 대상 메서드에 붙일 표시를 만든다. 각각의 public 타입은 별도 파일에 둔다.

~~~java
package example;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TimedOrder {}
~~~

~~~java
package example;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class OrderTimer {
    private final System.Logger log =
        System.getLogger(OrderTimer.class.getName());

    @Around("@annotation(example.TimedOrder)")
    public Object measure(ProceedingJoinPoint call) throws Throwable {
        long start = System.nanoTime();
        try {
            return call.proceed();
        } finally {
            long elapsed = System.nanoTime() - start;
            log.log(System.Logger.Level.INFO,
                    "{0} {1} ns", call.getSignature().getName(), elapsed);
        }
    }
}
~~~

예제는 `example` 패키지를 사용한다. 포인트컷의 `example.TimedOrder`는 실제 어노테이션의 전체 이름과 일치해야 한다. 측정할 `buyNow`와 `buyCart`에 `@TimedOrder`를 붙인다. `proceed()`는 원래 호출을 이어간다. 주문을 두 번 실행하지 않도록 한 번만 호출한다. 예외는 그대로 전달하고 시간 기록은 finally에서 수행한다.

## 숫자를 읽기 전에 확인할 세 가지

1. 같은 클래스 안에서 호출하는 private 메서드는 외부 프록시를 통과하지 않는다. 공통으로 부르는 내부 메서드에만 표시를 붙이면 측정이 누락될 수 있다.
2. 타이머와 트랜잭션 어드바이스의 실행 순서에 따라 커밋이나 롤백 시간이 빠질 수 있다. 한 메서드의 실행 시간과 사용자가 경험한 전체 응답 시간은 범위가 다르다.
3. 호출 인자를 전부 로그에 남기면 회원 정보까지 따라올 수 있다. 측정에 필요한 메서드명과 소요 시간만 기록한다.

## 이번에는 직접 추가하지 않은 이유

현재 확인한 장애는 두 요청이 같은 장바구니 행을 읽어서 발생한 중복 주문이었다. 실행 시간을 기록해도 두 번째 주문은 막히지 않는다. 그래서 상점에는 잠금 검증을 남기고 타이머는 연습 예제로 두었다.

실제로 같은 측정 코드가 반복된다면 그때 성공과 실패에 로그가 한 번씩 남는지, 예외가 그대로 전파되는지, 첫 상품 차감이 롤백되는지를 검증하고 도입할 수 있다.

## 참고 자료

- [Spring · 프록시와 내부 호출](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html)
- [Spring · Around Advice](https://docs.spring.io/spring-framework/reference/core/aop/ataspectj/advice.html)
- [Spring · @Transactional 적용 범위](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html)

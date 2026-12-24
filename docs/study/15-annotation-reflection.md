# 어노테이션을 붙이면 누가 읽고 실행할까?

직접 만든 어노테이션을 Java로 읽어 보고, Spring이 트랜잭션을 적용할 때 표시와 실제 처리 코드가 어떻게 연결되는지 살펴본다.

## 표시와 실행을 나누기

어노테이션은 클래스나 메서드에 붙일 수 있는 메타데이터다. `@Transactional`이라는 표시 자체에 DB 커밋 코드가 들어 있는 것은 아니다. 이 정보를 읽고 의미를 해석해 동작하는 주체가 필요하다.

리플렉션은 실행 중에 클래스, 메서드, 필드 등의 정보를 조회하거나 허용된 범위에서 동적으로 호출하는 Java API다. 두 개념의 관계는 작은 프로그램으로 확인할 수 있다.

## 실행 가능한 예제

아래 코드를 `Demo.java`로 저장하고 Java 21에서 `java Demo.java`를 실행한다.

~~~java
import java.lang.annotation.*;

public class Demo {
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface Label {
        String value();
    }

    @Label("장바구니 구매")
    public void buy() {
        System.out.println("주문 처리");
    }

    public static void main(String[] args) throws Exception {
        var method = Demo.class.getDeclaredMethod("buy");
        var label = method.getAnnotation(Label.class);
        if (label != null) System.out.println(label.value());
        method.invoke(new Demo());
    }
}
~~~

첫 줄에는 ‘장바구니 구매’, 다음 줄에는 ‘주문 처리’가 출력된다. 첫 줄은 어노테이션 값을 읽어서 출력하고, 두 번째 줄은 메서드를 호출한 결과다. `invoke`를 지우면 이름표만 읽고 구매 메서드를 실행하지 않는다.

## 보존 기간을 바꾸면

| 정책 | 언제까지 남는가? | 위 예제의 결과 |
| --- | --- | --- |
| SOURCE | 소스 처리 단계 | 주문 처리만 출력 |
| CLASS | 클래스 파일에 기록, 일반 런타임 리플렉션에서 조회되지 않음 | 주문 처리만 출력 |
| RUNTIME | 실행 중 리플렉션에서 조회 가능 | 두 줄 모두 출력 |

`@Retention`을 생략하면 기본값은 CLASS다. `@Target`은 붙일 수 있는 위치를 제한한다. 예제의 표시는 메서드에만 붙일 수 있다. 인자가 있는 메서드를 찾아야 한다면 이름과 매개변수 타입도 함께 넘겨야 한다.

## 장바구니에 음수를 보내면 어디에서 멈출까?

작은상점의 [CartController](https://github.com/UKjin9/small-shop/blob/04cb801a065be989d1b6b80021cd1f02ff106826/src/main/java/com/example/shop/cart/controller/CartController.java)에서 수량을 변경하는 메서드다.

~~~java
@PutMapping("/items/{cartId}/quantity")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void update(@PathVariable long cartId, @Valid @RequestBody CartQuantityReqDto change,
                   @SessionAttribute(LoginSession.MEMBER_ID) long memberId) {
    cartService.update(memberId, cartId, change.getQuantity());
}
~~~

구매자로 로그인한 상태에서 본인 장바구니의 7번 항목을 바꾼다고 가정한다. 브라우저는 로그인 세션 쿠키도 함께 보낸다.

~~~http
PUT /api/cart/items/7/quantity HTTP/1.1
Content-Type: application/json
X-Requested-With: small-shop

{"quantity":-3}
~~~

1. Spring MVC가 `@PathVariable`로 URL에서 항목 번호 7을 읽고, `@RequestBody`에 지정된 타입으로 JSON을 변환한다.
2. `@Valid`가 붙어 있어 변환한 객체를 검증한다. [CartQuantityReqDto](https://github.com/UKjin9/small-shop/blob/04cb801a065be989d1b6b80021cd1f02ff106826/src/main/java/com/example/shop/cart/dto/req/CartQuantityReqDto.java)의 `@Positive`가 수량은 0보다 커야 한다는 조건을 정의한다.
3. -3은 이 조건을 어긴다. 컨트롤러 본문에 진입하기 전에 검증이 실패해 400 응답이 돌아간다. 서비스의 수량 변경 메서드도 호출되지 않는다.

재고가 5개라면 같은 항목에 아래 값을 보내 결과를 비교할 수 있다.

| 수량 | 검증이 끝나는 위치 | HTTP 응답 |
| --- | --- | --- |
| -3 | DTO의 양수 조건 위반 | 400 |
| 6 | SQL의 재고 조건 때문에 변경된 행이 없어 서비스에서 거절 | 409 |
| 3 | 수량 변경 성공 | 204 |

`@Valid`가 검사하는 범위는 요청 객체다. URL의 `cartId`가 양수인지, 로그인한 회원이 그 항목을 소유하는지까지 판단하지 않는다. 회원 번호는 세션에서 가져오고, [변경 쿼리](https://github.com/UKjin9/small-shop/blob/04cb801a065be989d1b6b80021cd1f02ff106826/src/main/resources/mapper/CartMapper.xml)는 회원 번호와 장바구니 번호를 함께 확인한다.

## Spring과 Lombok을 구분하기

작은상점에서 `@RequiredArgsConstructor`는 컴파일 과정에서 Lombok이 생성자 코드를 만들도록 한다. 반면 `@Transactional`은 Spring이 트랜잭션 속성을 확인하고 프록시를 통한 호출에 트랜잭션 경계를 적용하는 데 쓰인다. 같은 @ 모양이어도 처리 시점이 다르다.

Spring은 클래스 파일의 메타데이터나 캐시도 활용한다. 요청이 올 때마다 위 예제처럼 모든 메서드를 리플렉션으로 뒤진다고 가정하면 안 된다.

트랜잭션이 적용되지 않는다면 먼저 객체가 Spring에서 관리되는지, 프록시를 통해 들어온 호출인지, 예외가 롤백 조건에 해당하는지를 확인한다. 어노테이션이 보인다는 사실과 실제 실행 경로는 따로 검증해야 한다.

## 참고 자료

- [Oracle · RetentionPolicy](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/annotation/RetentionPolicy.html)
- [Oracle · AnnotatedElement](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/reflect/AnnotatedElement.html)
- [Spring · 선언적 트랜잭션](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html)

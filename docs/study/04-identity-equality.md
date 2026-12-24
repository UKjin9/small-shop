# 이름과 가격이 같으면 같은 상품일까?

객체 두 개가 같은 값을 갖는 일과 한 상품을 가리키는 일은 다르다. 자바의 ==, equals, hashCode를 상품 조회 예제로 구분한다.

## 서로 다른 두 번의 조회

판매자 두 명이 모두 같은 이름과 가격으로 머그컵을 등록했다. 설명과 재고까지 같다면 상품 정보만 읽은 두 객체를 어떻게 비교해야 할까?

참조형 변수에서 `==`는 두 변수가 같은 객체를 가리키는지 확인한다. 이를 **동일성**이라고 부른다. `equals`는 타입이 정의한 규칙에 따라 두 객체가 같은 값인지 확인한다. 이것이 **동등성**이다. 기본형의 `==`는 값을 비교한다.

## JShell로 비교해 보기

아래 예제는 Java 21의 JShell에서 실행할 수 있다.

~~~java
final class Product {
    private final String name;
    private final int price;
    private final int stock;

    Product(String name, int price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Product p && price == p.price
            && stock == p.stock && java.util.Objects.equals(name, p.name);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(name, price, stock);
    }
}
var first = new Product("머그컵", 12000, 8);
var copy  = new Product("머그컵", 12000, 8);
var same = first;

System.out.println(first == same);             // true
System.out.println(first == copy);             // false
System.out.println(first.equals(copy));        // true
System.out.println(first.hashCode() == copy.hashCode()); // true
~~~

실습용 Product는 이름, 가격, 재고를 모두 비교하도록 정의했다. 일반 클래스에서 Object의 기본 `equals`를 그대로 상속하면 서로 다른 인스턴스의 필드가 같아도 결과는 false다. 한쪽 값이 null일 수 있으면 `Objects.equals(a, b)`를 쓸 수 있다.

## Set에 넣으면 왜 하나만 남을까

~~~java
var values = new java.util.HashSet<Product>();
values.add(first);
values.add(copy);
System.out.println(values.size()); // 1
~~~

HashSet은 해시로 찾을 범위를 좁히고 동등성으로 중복을 결정한다. **동등한 두 객체는 해시 코드도 같아야 한다.** 해시 코드가 같아도 서로 다른 객체일 수 있다. 해시 계산에 참여하는 필드를 Set에 넣은 뒤 변경하면 원래 항목을 찾기 어려워질 수 있다.

## 상품 번호와 상품 정보의 차이

상점에서 재고가 8개에서 7개로 바뀌면 두 시점의 정보는 값으로는 다르다. 그래도 주문은 같은 상품 번호를 참조한다. 반대로 두 판매자의 상품 정보가 완전히 같아도 서로 다른 상품일 수 있다.

그래서 구매자 목록과 주문은 `productId`를 사용한다. 장바구니 한 줄의 수량을 바꿀 때는 `cartId`와 로그인한 회원을 함께 확인한다. 실제 변경 대상은 회원과 항목의 식별자로 판단한다.

## 참고 자료

- [Oracle · Object.equals와 hashCode의 계약](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Object.html)

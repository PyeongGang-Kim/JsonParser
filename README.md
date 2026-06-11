# JsonParser

외부 의존성 없이 Java 17로 구현한 경량 JSON 파서 라이브러리입니다.  
JSON 문자열 파싱, 직렬화, 파일 저장/로드를 지원합니다.

---

## 요구 사항

- Java 17 이상

---

## 빌드

```bash
javac --release 17 -encoding UTF-8 -d out $(find src -name "*.java" | tr '\n' ' ')
```

---

## 빠른 시작

```java
import com.jsonparser.Json;
import com.jsonparser.value.*;

// 파싱
JsonValue value = Json.parse("{\"name\":\"Alice\",\"age\":30}");

// 값 읽기
String name = value.asObject().get("name").asString().getValue(); // "Alice"
int    age  = value.asObject().get("age").asNumber().intValue();  // 30

// 직렬화
String compact = Json.stringify(value);  // {"name":"Alice","age":30}
String pretty  = Json.prettify(value);  // 들여쓰기 포함

// 파일 저장 / 로드
Json.saveToFile(value, Path.of("output.json"));
JsonValue loaded = Json.parseFile(Path.of("output.json"));
```

---

## 핵심 API — `Json` 클래스

모든 기능의 진입점입니다.

### 파싱

| 메서드 | 설명 |
|--------|------|
| `Json.parse(String json)` | JSON 문자열을 파싱 |
| `Json.parseFile(Path path)` | 파일에서 JSON을 읽어 파싱 (UTF-8) |
| `Json.parseFile(File file)` | 파일에서 JSON을 읽어 파싱 (UTF-8) |

### 직렬화

| 메서드 | 설명 |
|--------|------|
| `Json.stringify(JsonValue value)` | 압축된 한 줄 JSON 문자열 |
| `Json.prettify(JsonValue value)` | 2칸 들여쓰기가 적용된 JSON 문자열 |
| `Json.stringify(JsonValue, WriteOptions)` | 옵션을 지정하여 직렬화 |

### 파일 저장

| 메서드 | 설명 |
|--------|------|
| `Json.saveToFile(JsonValue, Path)` | Pretty 형식으로 파일 저장 (UTF-8) |
| `Json.saveToFile(JsonValue, Path, WriteOptions)` | 옵션을 지정하여 파일 저장 |
| `Json.saveToFile(JsonValue, File)` | Pretty 형식으로 파일 저장 (UTF-8) |
| `Json.writeToStream(JsonValue, OutputStream)` | 스트림에 압축 JSON 출력 |

### 값 생성 팩토리

코드에서 직접 JSON 트리를 구성할 때 사용합니다.

| 메서드 | 반환 타입 |
|--------|-----------|
| `Json.nullValue()` | `JsonNull` |
| `Json.of(boolean)` | `JsonBoolean` |
| `Json.of(long)` | `JsonNumber` |
| `Json.of(double)` | `JsonNumber` |
| `Json.of(String)` | `JsonString` |
| `Json.array()` | `JsonArray` |
| `Json.object()` | `JsonObject` |

---

## 타입 시스템 — `JsonValue`

모든 JSON 값은 `JsonValue` 인터페이스를 구현합니다.

```
JsonValue
├── JsonNull
├── JsonBoolean
├── JsonNumber
├── JsonString
├── JsonArray
└── JsonObject
```

### 타입 확인

```java
JsonValue v = Json.parse("42");

v.isNull();    // false
v.isNumber();  // true
v.isString();  // false
v.isBoolean(); // false
v.isArray();   // false
v.isObject();  // false
```

### 타입 캐스팅

`asXxx()` 메서드로 구체 타입으로 변환합니다.  
타입이 맞지 않으면 `UnsupportedOperationException`이 발생합니다.

```java
JsonValue v = Json.parse("\"hello\"");
String s = v.asString().getValue(); // "hello"

JsonValue n = Json.parse("3.14");
double d = n.asNumber().doubleValue(); // 3.14
```

---

## JsonNull

```java
JsonValue v = Json.parse("null");

v.isNull();          // true
v.asNull();          // JsonNull.INSTANCE
```

---

## JsonBoolean

```java
JsonValue v = Json.parse("true");

boolean b = v.asBoolean().getValue(); // true
```

---

## JsonNumber

```java
JsonValue v = Json.parse("98.5");
JsonNumber n = v.asNumber();

n.intValue();    // 98
n.longValue();   // 98L
n.doubleValue(); // 98.5
n.floatValue();  // 98.5f
n.getValue();    // BigDecimal — 정밀도 손실 없음
n.isIntegral();  // false (소수점 있음)
```

---

## JsonString

```java
JsonValue v = Json.parse("\"hello\"");

String s = v.asString().getValue(); // "hello"
```

이스케이프 시퀀스는 자동으로 처리됩니다.

```java
JsonValue v = Json.parse("\"line1\\nline2\\ttab\"");
// getValue() → "line1\nline2\ttab" (실제 줄바꿈·탭 문자)
```

---

## JsonArray

```java
JsonValue v = Json.parse("[1, \"two\", true, null]");
JsonArray arr = v.asArray();

arr.size();          // 4
arr.get(0);          // JsonNumber(1)
arr.get(1);          // JsonString("two")
arr.isEmpty();       // false
arr.values();        // List<JsonValue> (불변)

// 순회
for (JsonValue item : arr) {
    System.out.println(item);
}

// 코드에서 직접 구성
JsonArray newArr = Json.array();
newArr.add(Json.of(1L));
newArr.add(Json.of("two"));
newArr.add(Json.of(true));
```

---

## JsonObject

```java
JsonValue v = Json.parse("{\"name\":\"Bob\",\"age\":25}");
JsonObject obj = v.asObject();

obj.size();             // 2
obj.has("name");        // true
obj.get("name");        // JsonString("Bob")
obj.keys();             // Set<String> — 삽입 순서 유지
obj.entries();          // Set<Map.Entry<String, JsonValue>>

// 없는 키는 null 반환
JsonValue missing = obj.get("nonexistent"); // null

// Optional로 안전하게 접근
obj.getOptional("name")
   .map(val -> val.asString().getValue())
   .orElse("unknown"); // "Bob"

// 코드에서 직접 구성
JsonObject newObj = Json.object();
newObj.put("id",    Json.of(1L));
newObj.put("email", Json.of("bob@example.com"));
newObj.remove("id");
```

---

## 중첩 구조 탐색

```java
String json = """
    {
      "user": {
        "profile": {
          "nickname": "dev_alice"
        },
        "scores": [100, 95, 88]
      }
    }
    """;

JsonValue root = Json.parse(json);

// 체인 접근
String nickname = root.asObject()
                      .get("user").asObject()
                      .get("profile").asObject()
                      .get("nickname").asString()
                      .getValue();
// "dev_alice"

int firstScore = root.asObject()
                     .get("user").asObject()
                     .get("scores").asArray()
                     .get(0).asNumber()
                     .intValue();
// 100
```

---

## WriteOptions — 직렬화 옵션

### 사전 정의 옵션

```java
WriteOptions.COMPACT  // 공백 없이 압축 (기본값)
WriteOptions.PRETTY   // 2칸 들여쓰기
```

### 커스텀 옵션

```java
WriteOptions opts = WriteOptions.builder()
    .prettyPrint(true)
    .indent("\t")        // 탭 들여쓰기
    .build();

String result = Json.stringify(value, opts);
```

---

## 에러 처리

파싱 오류는 `JsonParseException`, 저장 오류는 `JsonWriteException`이 발생합니다.  
두 클래스 모두 `RuntimeException`을 상속하므로 `try-catch`는 선택 사항입니다.

```java
import com.jsonparser.exception.JsonParseException;
import com.jsonparser.exception.JsonWriteException;

try {
    JsonValue v = Json.parse("{\"key\": }");  // 구문 오류
} catch (JsonParseException e) {
    System.err.println("파싱 실패: " + e.getMessage());
    // 파싱 실패: Unexpected token at position 8: Token[RIGHT_BRACE, "}", pos=8]
}

try {
    Json.saveToFile(value, Path.of("/no/permission/out.json"));
} catch (JsonWriteException e) {
    System.err.println("저장 실패: " + e.getMessage());
}
```

### 자주 발생하는 오류 메시지

| 상황 | 메시지 예시 |
|------|-------------|
| 닫는 괄호 없음 | `Expected ',' or '}' in object at position N` |
| 콜론 누락 | `Expected COLON but got NUMBER at position N` |
| Trailing comma | `Trailing comma in object at position N` |
| 따옴표 미닫힘 | `Unterminated string starting at position N` |
| 잘못된 이스케이프 | `Invalid escape sequence '\q' at position N` |
| 제어 문자 | `Unescaped control character (0x1) at position N` |
| 잘못된 숫자 | `Invalid number: expected digit after '.' at position N` |
| 타입 불일치 | `Not a string: JsonNumber` |

---

## 패키지 구조

```
src/com/jsonparser/
├── Json.java                   진입점 (파사드)
├── exception/
│   ├── JsonParseException.java
│   └── JsonWriteException.java
├── lexer/
│   ├── Lexer.java              문자열 → 토큰 리스트
│   ├── Token.java
│   └── TokenType.java
├── parser/
│   └── JsonParser.java         토큰 리스트 → JsonValue 트리
├── value/
│   ├── JsonValue.java          sealed interface
│   ├── JsonNull.java
│   ├── JsonBoolean.java
│   ├── JsonNumber.java
│   ├── JsonString.java
│   ├── JsonArray.java
│   └── JsonObject.java
└── writer/
    ├── JsonWriter.java         JsonValue → 문자열 / 파일 / 스트림
    └── WriteOptions.java
```

---

## RFC 8259 준수 사항

- 객체/배열의 trailing comma 금지
- 문자열 내 제어 문자(0x00–0x1F) 반드시 이스케이프
- `\uXXXX` 유니코드 이스케이프 지원
- 숫자 선행 0 비허용 (`01` → 에러)
- 루트 값 뒤 잉여 토큰 비허용

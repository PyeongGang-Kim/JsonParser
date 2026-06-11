package com.jsonparser;

import com.jsonparser.exception.JsonParseException;
import com.jsonparser.value.*;
import com.jsonparser.writer.WriteOptions;

import java.io.IOException;
import java.nio.file.Path;

public class Main {

    // 에러가 나야 정상인 케이스 — 예외 메시지를 출력하고 계속 진행
    private static void expectError(String label, String json) {
        try {
            Json.parse(json);
            System.out.println("  FAIL  [" + label + "] — 예외가 발생하지 않음");
        } catch (JsonParseException e) {
            System.out.println("  OK    [" + label + "] " + e.getMessage());
        }
    }

    public static void main(String[] args) throws IOException {
        // ---------------------------------------------------------------
        // 1. 기본 파싱
        // ---------------------------------------------------------------
        String raw = """
            {
              "name": "Alice",
              "age": 30,
              "active": true,
              "score": 98.5,
              "address": {
                "city": "Seoul",
                "zip": "04524"
              },
              "tags": ["java", "backend", null],
              "nickname": null
            }
            """;

        JsonValue root = Json.parse(raw);
        JsonObject person = root.asObject();

        System.out.println("=== 파싱 결과 ===");
        System.out.println("name   : " + person.get("name").asString().getValue());
        System.out.println("age    : " + person.get("age").asNumber().intValue());
        System.out.println("active : " + person.get("active").asBoolean().getValue());
        System.out.println("score  : " + person.get("score").asNumber().doubleValue());
        System.out.println("city   : " + person.get("address").asObject().get("city").asString().getValue());
        System.out.println("tags   : " + person.get("tags").asArray().values());
        System.out.println("null?  : " + person.get("nickname").isNull());

        // ---------------------------------------------------------------
        // 2. 직렬화
        // ---------------------------------------------------------------
        System.out.println("\n=== 압축 직렬화 ===");
        System.out.println(Json.stringify(root));

        System.out.println("\n=== Pretty 직렬화 ===");
        System.out.println(Json.prettify(root));

        // ---------------------------------------------------------------
        // 3. 프로그래밍 방식 JSON 트리 구성
        // ---------------------------------------------------------------
        JsonObject newObj = Json.object();
        newObj.put("library", Json.of("json-parser"));
        newObj.put("version", Json.of(1L));
        newObj.put("ready",   Json.of(true));

        JsonArray features = Json.array();
        features.add(Json.of("parse"));
        features.add(Json.of("stringify"));
        features.add(Json.of("save to file"));
        newObj.put("features", features);

        System.out.println("\n=== 직접 구성한 JSON ===");
        System.out.println(Json.prettify(newObj));

        // ---------------------------------------------------------------
        // 4. 파일 저장 및 다시 읽기
        // ---------------------------------------------------------------
        Path outPath = Path.of("output.json");
        Json.saveToFile(root, outPath);
        System.out.println("\n=== 파일 저장 완료: " + outPath.toAbsolutePath() + " ===");

        JsonValue loaded = Json.parseFile(outPath);
        System.out.println("다시 읽은 name: " + loaded.asObject().get("name").asString().getValue());

        // ---------------------------------------------------------------
        // 5. 커스텀 WriteOptions (탭 인덴트)
        // ---------------------------------------------------------------
        WriteOptions tabOptions = WriteOptions.builder()
            .prettyPrint(true)
            .indent("\t")
            .build();
        System.out.println("\n=== 탭 인덴트 직렬화 ===");
        System.out.println(Json.stringify(newObj, tabOptions));

        // ---------------------------------------------------------------
        // 6. 에러 처리 테스트
        // ---------------------------------------------------------------
        System.out.println("\n=== 에러 처리 테스트 ===");

        // 입력 자체 문제
        expectError("빈 문자열",            "");
        expectError("공백만",              "   ");

        // 구문 오류
        expectError("닫는 괄호 없음",        "{\"a\":1");
        expectError("닫는 대괄호 없음",       "[1,2,3");
        expectError("콜론 누락",            "{\"a\" 1}");
        expectError("쉼표 누락",            "{\"a\":1 \"b\":2}");
        expectError("trailing comma 객체", "{\"a\":1,}");
        expectError("trailing comma 배열", "[1,2,]");
        expectError("루트 뒤 잉여 토큰",      "{} extra");

        // 문자열 오류
        expectError("닫는 따옴표 없음",       "{\"key\": \"value}");
        expectError("잘못된 이스케이프",       "{\"k\": \"\\q\"}");
        expectError("불완전한 유니코드",       "{\"k\": \"\\u00\"}");
        expectError("제어문자 미이스케이프",    "{\"k\": \"" + (char) 1 + "\"}");

        // 숫자 오류
        expectError("소수점 뒤 숫자 없음",    "{\"n\": 1.}");
        expectError("지수 뒤 숫자 없음",      "{\"n\": 1e}");
        expectError("마이너스만",            "{\"n\": -}");

        // 키워드 오류
        expectError("오타 키워드 tru",       "{\"b\": tru}");
        expectError("오타 키워드 nul",       "{\"v\": nul}");
        expectError("키워드 이어붙임 nulll",  "{\"v\": nulll}");

        // 타입 불일치 (asXxx 잘못 사용)
        System.out.println("\n=== 타입 불일치 테스트 ===");
        JsonValue num = Json.parse("42");
        try {
            num.asString();
            System.out.println("  FAIL  asString on number — 예외 없음");
        } catch (UnsupportedOperationException e) {
            System.out.println("  OK    asString on number: " + e.getMessage());
        }

        JsonValue obj2 = Json.parse("{\"x\":1}");
        try {
            obj2.asArray();
            System.out.println("  FAIL  asArray on object — 예외 없음");
        } catch (UnsupportedOperationException e) {
            System.out.println("  OK    asArray on object: " + e.getMessage());
        }
    }
}

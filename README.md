# Localized errors in Spring Boot

When a client asks for a missing user, the API returns HTTP `404` and the code `USER_NOT_FOUND`. The client can rely on that code in every language. The message changes with `Accept-Language`.

| Request language | Message for `GET /api/users/42` |
| --- | --- |
| `en` | User with id 42 not found |
| `uz` | 42 ID raqamli foydalanuvchi topilmadi |
| `ru` | Пользователь с идентификатором 42 не найден |

## Run the demo

Use JDK 17 and Maven 3.9 from the repository root. The [root POM](pom.xml) lists only the core module. Install the core and starter in your local Maven repository in this order so the demo can resolve both dependencies.

```sh
mvn -f exception-core/pom.xml install
mvn -f exception-i18n-spring-boot-starter/pom.xml install
mvn -f demo-exception-app/pom.xml test
mvn -f demo-exception-app/pom.xml spring-boot:run
```

Open [Swagger UI](http://localhost:8080/swagger-ui.html) or run these requests in another terminal. The [in-memory store](demo-exception-app/src/main/java/uz/xhamdam/demoexceptionapp/UserService.java) starts with one user. The first request returns `alice@example.com`.

```sh
curl http://localhost:8080/api/users/1
curl -i -H 'Accept-Language: uz' -H 'X-Trace-Id: demo-request' http://localhost:8080/api/users/42
```

The second request returns HTTP `404`. The timestamp varies.

```json
{
  "errorCode": "USER_NOT_FOUND",
  "message": "42 ID raqamli foydalanuvchi topilmadi",
  "path": "/api/users/42",
  "timestamp": "2026-12-22T19:48:34.830459600Z",
  "traceId": "demo-request"
}
```

## Follow a request through the code

1. [UserService](demo-exception-app/src/main/java/uz/xhamdam/demoexceptionapp/UserService.java) throws [AppException](exception-core/src/main/java/uz/xhamdam/AppException.java) with the missing ID. [UserErrors](demo-exception-app/src/main/java/uz/xhamdam/demoexceptionapp/UserErrors.java) defines the HTTP status and default message.
2. [GlobalExceptionHandler](exception-i18n-spring-boot-starter/src/main/java/uz/xhamdam/exception/i18n/GlobalExceptionHandler.java) reads the request locale and reuses `X-Trace-Id` or generates a trace ID.
3. [MessageResolver](exception-i18n-spring-boot-starter/src/main/java/uz/xhamdam/exception/i18n/MessageResolver.java) substitutes the ID into the translation. The [response customizer](demo-exception-app/src/main/java/uz/xhamdam/demoexceptionapp/CustomErrorResponseCustomizer.java) builds the JSON response.

## Add a translation

Copy [messages.properties](demo-exception-app/src/main/resources/messages.properties) to a file such as `messages_fr.properties` in the same directory. Keep each key and its numbered placeholders. The demo uses UTF-8 and falls back to the English bundle regardless of the server language.

If a key is missing from every bundle, the starter uses `ErrorCode.defaultMessage()`. When that is empty, `exception.i18n.show-code-when-missing` determines whether to show the code or an empty string.

[LocalizedErrorTests](demo-exception-app/src/test/java/uz/xhamdam/demoexceptionapp/LocalizedErrorTests.java) sends real HTTP requests on a random local port. It covers English, Uzbek, Russian and the fallback for an untranslated language.

<details>
<summary>Optional local Nexus repository</summary>

The [Compose file](infrastructure/docker-compose.yml) starts Nexus for publishing Maven artifacts. The demo only needs the local Maven cache.

```sh
docker compose -f infrastructure/docker-compose.yml up -d
```

Configure the releases and snapshots repositories in Maven settings to match the module POMs. Nexus listens on `http://localhost:8081/`.

</details>

package uz.xhamdam.demoexceptionapp;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "server.address=127.0.0.1")
class LocalizedErrorTests {

  @LocalServerPort
  int port;

  private static final HttpClient client = HttpClient.newHttpClient();

  @ParameterizedTest
  @CsvSource({
      "en, User with id 42 not found",
      "uz, 42 ID raqamli foydalanuvchi topilmadi",
      "ru, Пользователь с идентификатором 42 не найден",
      "fr, User with id 42 not found"
  })
  void missingUserPreservesErrorCodeAndTraceAcrossLocales(String language, String message)
      throws Exception {
    var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/users/42"))
        .header("Accept-Language", language)
        .header("X-Trace-Id", "demo-request")
        .GET()
        .build();
    var response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

    assertEquals(404, response.statusCode());
    var body = JsonPath.parse(response.body());
    assertEquals("USER_NOT_FOUND", body.read("$.errorCode", String.class));
    assertEquals(message, body.read("$.message", String.class));
    assertEquals("/api/users/42", body.read("$.path", String.class));
    assertEquals("demo-request", body.read("$.traceId", String.class));
  }
}

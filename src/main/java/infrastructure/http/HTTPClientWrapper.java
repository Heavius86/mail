package infrastructure.http;

import infrastructure.utils.Loggers;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.hc.core5.http.Header;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

/**
 * Обёртка над HTTPRequestClient, скрывающая низкоуровневую логику.
 * Предоставляет упрощённый API для выполнения HTTP-запросов.
 */
public class HTTPClientWrapper {

    private static final Logger logger = LogManager.getLogger(HTTPClientWrapper.class);

    private final HTTPRequestClient client;
    private String baseUrl;

    public HTTPClientWrapper() {
        this.client = new HTTPRequestClient();
    }

    /**
     * Устанавливает базовый URL для всех запросов.
     */
    public HTTPClientWrapper setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
        this.client.setBaseUrl(baseUrl);
        return this;
    }

    /**
     * Устанавливает заголовок по умолчанию для всех запросов.
     */
    public HTTPClientWrapper setDefaultHeader(String name, String value) {
        this.client.setDefaultHeader(name, value);
        return this;
    }

    /**
     * Выполняет GET запрос к указанному пути.
     *
     * @param path путь относительно базового URL
     * @return результат запроса
     */
    public Optional<HTTPResponse> get(String path) {
        return execute(() -> client.get(path), "GET", path);
    }

    /**
     * Выполняет POST запрос с телом.
     *
     * @param path   путь относительно базового URL
     * @param body   тело запроса в формате JSON
     * @return результат запроса
     */
    public Optional<HTTPResponse> post(String path, String body) {
        Loggers.CONSOLE.info("POST {}{} | Body: {}", baseUrl, path, body);
        return execute(() -> {
            client.setRequestBody(body);
            return client.post(path);
        }, "POST", path);
    }

    /**
     * Выполняет PUT запрос с телом.
     *
     * @param path   путь относительно базового URL
     * @param body   тело запроса в формате JSON
     * @return результат запроса
     */
    public Optional<HTTPResponse> put(String path, String body) {
        Loggers.CONSOLE.info("PUT {}{} | Body: {}", baseUrl, path, body);
        return execute(() -> {
            client.setRequestBody(body);
            return client.put(path);
        }, "PUT", path);
    }

    /**
     * Выполняет DELETE запрос.
     *
     * @param path путь относительно базового URL
     * @return результат запроса
     */
    public Optional<HTTPResponse> delete(String path) {
        Loggers.CONSOLE.info("DELETE {}{}", baseUrl, path);
        return execute(() -> client.delete(path), "DELETE", path);
    }

    /**
     * Выполняет PATCH запрос с телом.
     *
     * @param path   путь относительно базового URL
     * @param body   тело запроса в формате JSON
     * @return результат запроса
     */
    public Optional<HTTPResponse> patch(String path, String body) {
        Loggers.CONSOLE.info("PATCH {}{} | Body: {}", baseUrl, path, body);
        return execute(() -> {
            client.setRequestBody(body);
            return client.patch(path);
        }, "PATCH", path);
    }

    /**
     * Проверяет, успешен ли запрос (статус 2xx).
     *
     * @param response результат запроса
     * @return true если статус в диапазоне 200-299
     */
    public boolean isSuccess(HTTPResponse response) {
        return response != null && response.isSuccess();
    }

    /**
     * Получает значение конкретного заголовка из ответа.
     *
     * @param response    результат запроса
     * @param headerName  имя заголовка
     * @return значение заголовка или Optional.empty() если заголовок не найден
     */
    public Optional<String> getHeader(HTTPResponse response, String headerName) {
        if (response == null || response.getHeaders() == null) {
            return Optional.empty();
        }
        return Arrays.stream(response.getHeaders())
                .filter(h -> h.getName().equalsIgnoreCase(headerName))
                .map(Header::getValue)
                .findFirst();
    }

    /**
     * Закрывает HTTP-клиент и освобождает ресурсы.
     */
    public void close() {
        try {
            client.close();
        } catch (IOException e) {
            // ignore
        }
    }

    /**
     * Выполняет операцию с обработкой исключений.
     */
    @FunctionalInterface
    private interface ResponseSupplier {
        HTTPResponse execute() throws IOException;
    }

    private Optional<HTTPResponse> execute(ResponseSupplier supplier, String method, String path) {
        try {
            HTTPResponse response = supplier.execute();
            if (response != null) {
                Loggers.CONSOLE.info("{} {} | Status: {} | Response: {}", method, path, response.getStatusCode(), response.getBody());
            }
            return Optional.ofNullable(response);
        } catch (IOException e) {
            logger.error("{} {} | Error: {}", method, path, e.getMessage(), e);
            return Optional.empty();
        }
    }
}

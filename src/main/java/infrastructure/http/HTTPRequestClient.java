package infrastructure.http;

import infrastructure.utils.Loggers;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.ParseException;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.util.Timeout;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;

/**
 * Базовый клиент для отправки HTTP-запросов на основе Apache HTTP Client 5.
 * Поддерживает GET, POST, PUT, DELETE, PATCH запросы с произвольными заголовками и телом.
 */
public class HTTPRequestClient {

    private final CloseableHttpClient httpClient;
    private String baseUrl;
    private final Map<String, String> defaultHeaders = new HashMap<>();
    private String requestBody;
    private final Map<String, String> requestHeaders = new HashMap<>();

    public HTTPRequestClient() {
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(100);
        connectionManager.setDefaultMaxPerRoute(20);

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(Timeout.ofSeconds(30))
                .setResponseTimeout(Timeout.ofSeconds(30))
                .build();

        this.httpClient = HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .build();
    }

    /**
     * Устанавливает базовый URL для запросов.
     */
    public HTTPRequestClient setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
        return this;
    }

    /**
     * Устанавливает заголовок по умолчанию для всех запросов.
     */
    public HTTPRequestClient setDefaultHeader(String name, String value) {
        this.defaultHeaders.put(name, value);
        return this;
    }

    /**
     * Устанавливает тело запроса.
     */
    public HTTPRequestClient setRequestBody(String requestBody) {
        this.requestBody = requestBody;
        return this;
    }

    /**
     * Устанавливает заголовок для конкретного запроса.
     */
    public HTTPRequestClient setRequestHeader(String name, String value) {
        this.requestHeaders.put(name, value);
        return this;
    }

    /**
     * Отправляет GET запрос.
     */
    public HTTPResponse get(String path) throws IOException {
        HttpGet request = new HttpGet(buildUrl(path));
        addHeaders(request);
        return execute(request);
    }

    /**
     * Отправляет POST запрос.
     */
    public HTTPResponse post(String path) throws IOException {
        HttpPost request = new HttpPost(buildUrl(path));
        addHeaders(request);
        setEntity(request);
        return execute(request);
    }

    /**
     * Отправляет PUT запрос.
     */
    public HTTPResponse put(String path) throws IOException {
        HttpPut request = new HttpPut(buildUrl(path));
        addHeaders(request);
        setEntity(request);
        return execute(request);
    }

    /**
     * Отправляет DELETE запрос.
     */
    public HTTPResponse delete(String path) throws IOException {
        HttpDelete request = new HttpDelete(buildUrl(path));
        addHeaders(request);
        return execute(request);
    }

    /**
     * Отправляет PATCH запрос.
     */
    public HTTPResponse patch(String path) throws IOException {
        HttpPatch request = new HttpPatch(buildUrl(path));
        addHeaders(request);
        setEntity(request);
        return execute(request);
    }

    private void addHeaders(HttpUriRequest request) {
        defaultHeaders.forEach(request::addHeader);
        requestHeaders.forEach(request::addHeader);
        requestHeaders.clear();
    }

    private void setEntity(HttpUriRequest request) {
        if (requestBody != null && !requestBody.isEmpty()) {
            StringEntity entity = new StringEntity(requestBody, org.apache.hc.core5.http.ContentType.APPLICATION_JSON);
            request.setEntity(entity);
            defaultHeaders.putIfAbsent("Content-Type", "application/json");
        }
        requestBody = null;
    }

    private HTTPResponse execute(HttpUriRequest request)  {

       String urlAndMethod;
       try {
           urlAndMethod = request.getMethod() + " " + request.getUri();
       } catch (URISyntaxException e) {
           throw new RuntimeException(e);
       }

        try {
            return httpClient.execute(request, response -> {
                int statusCode = response.getCode();
                String reasonPhrase = response.getReasonPhrase();
                HttpEntity entity = response.getEntity();
                String body = entity != null ? EntityUtils.toString(entity) : null;
                Header[] headers = response.getHeaders();

                Loggers.FILE_LOGGER.info("{} {} {}", request.getMethod(), urlAndMethod, statusCode);
                return new HTTPResponse(statusCode, reasonPhrase, body, headers);
            });
        } catch (IOException e) {
            Loggers.FILE_LOGGER.error("HTTP request failed: {}", urlAndMethod, e);
            return null;
        }
    }

    private String buildUrl(String path) {
        if (path == null || path.isEmpty()) {
            return baseUrl != null ? baseUrl : "";
        }
        if (baseUrl == null || baseUrl.isEmpty()) {
            return path;
        }
        return baseUrl + (path.startsWith("/") ? path : "/" + path);
    }

    /**
     * Закрывает HTTP-клиент и освобождает ресурсы.
     */
    public void close() throws IOException {
        httpClient.close();
    }
}

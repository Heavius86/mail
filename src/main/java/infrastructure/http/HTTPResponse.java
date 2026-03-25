package infrastructure.http;

import org.apache.hc.core5.http.Header;

/**
 * Результат HTTP-запроса.
 */
public class HTTPResponse {

    private final int statusCode;
    private final String reasonPhrase;
    private final String body;
    private final Header[] headers;

    public HTTPResponse(int statusCode, String reasonPhrase, String body, Header[] headers) {
        this.statusCode = statusCode;
        this.reasonPhrase = reasonPhrase;
        this.body = body;
        this.headers = headers;
    }

    /**
     * HTTP статус-код ответа (200, 404, 500 и т.д.).
     */
    public int getStatusCode() {
        return statusCode;
    }

    /**
     * Текст статус-описания (OK, Not Found, Internal Server Error и т.д.).
     */
    public String getReasonPhrase() {
        return reasonPhrase;
    }

    /**
     * Тело ответа.
     */
    public String getBody() {
        return body;
    }

    /**
     * Заголовки ответа.
     */
    public Header[] getHeaders() {
        return headers;
    }

    /**
     * Возвращает true, если статус-код в диапазоне 2xx.
     */
    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }

    @Override
    public String toString() {
        return "HTTPResponse{" +
                "statusCode=" + statusCode +
                ", reasonPhrase='" + reasonPhrase + '\'' +
                ", body='" + body + '\'' +
                '}';
    }
}

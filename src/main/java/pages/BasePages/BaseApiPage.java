package pages.BasePages;

import infrastructure.http.HTTPClientWrapper;
import infrastructure.http.HTTPResponse;

import java.util.Optional;

public abstract class BaseApiPage {
    protected HTTPClientWrapper client;

    protected BaseApiPage() {
        this.client = new HTTPClientWrapper();
    }

    protected void setBaseUrl(String baseUrl) {
        client.setBaseUrl(baseUrl);
    }

    protected Optional<HTTPResponse> get(String path) {
        return client.get(path);
    }

    protected Optional<HTTPResponse> post(String path, String body) {
        return client.post(path, body);
    }

    protected Optional<HTTPResponse> put(String path, String body) {
        return client.put(path, body);
    }

    protected Optional<HTTPResponse> delete(String path) {
        return client.delete(path);
    }

    protected Optional<HTTPResponse> patch(String path, String body) {
        return client.patch(path, body);
    }

    protected boolean isSuccess(HTTPResponse response) {
        return client.isSuccess(response);
    }
}

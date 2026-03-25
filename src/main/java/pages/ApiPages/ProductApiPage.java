package pages.ApiPages;

import infrastructure.config.Configs;
import pages.BasePages.BaseApiPage;
import infrastructure.http.HTTPResponse;

import java.util.Optional;

public class ProductApiPage extends BaseApiPage {
    private static final String BASE_PATH = "/products";

    public ProductApiPage() {
        setBaseUrl(Configs.getInstanceAPI().baseUrl());
    }

    /**
     * POST /api/products — создать товар
     */
    public Optional<HTTPResponse> createProduct(String jsonBody) {
        return post(BASE_PATH, jsonBody);
    }

    /**
     * GET /api/products/{id} — получить товар по ID
     */
    public Optional<HTTPResponse> getProductById(String id) {
        return get(BASE_PATH + "/" + id);
    }

    /**
     * GET /api/products — получить все товары
     */
    public Optional<HTTPResponse> getAllProducts() {
        return get(BASE_PATH);
    }

    /**
     * GET /api/products/category/{category} — получить товары по категории
     */
    public Optional<HTTPResponse> getProductsByCategory(String category) {
        return get(BASE_PATH + "/category/" + category);
    }

    /**
     * PUT /api/products/{id} — обновить товар
     */
    public Optional<HTTPResponse> updateProduct(String id, String jsonBody) {
        return put(BASE_PATH + "/" + id, jsonBody);
    }

    /**
     * DELETE /api/products/{id} — удалить товар
     */
    public Optional<HTTPResponse> deleteProduct(String id) {
        return delete(BASE_PATH + "/" + id);
    }
}

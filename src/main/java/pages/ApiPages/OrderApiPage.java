package pages.ApiPages;

import infrastructure.config.Configs;
import pages.BasePages.BaseApiPage;
import infrastructure.http.HTTPResponse;

import java.util.Optional;

public class OrderApiPage extends BaseApiPage {
    private static final String BASE_PATH = "/orders";

    public OrderApiPage() {
        setBaseUrl(Configs.getInstanceAPI().baseUrl());
    }

    /**
     * POST /api/orders — создать заказ
     */
    public Optional<HTTPResponse> createOrder(String jsonBody) {
        return post(BASE_PATH, jsonBody);
    }

    /**
     * GET /api/orders/{id} — получить заказ по ID
     */
    public Optional<HTTPResponse> getOrderById(String id) {
        return get(BASE_PATH + "/" + id);
    }

    /**
     * GET /api/orders — получить все заказы
     */
    public Optional<HTTPResponse> getAllOrders() {
        return get(BASE_PATH);
    }

    /**
     * GET /api/orders/status/{status} — получить заказы по статусу
     */
    public Optional<HTTPResponse> getOrdersByStatus(String status) {
        return get(BASE_PATH + "/status/" + status);
    }

    /**
     * PATCH /api/orders/{id}/status — обновить статус заказа
     */
    public Optional<HTTPResponse> updateOrderStatus(String id, String jsonBody) {
        return patch(BASE_PATH + "/" + id + "/status", jsonBody);
    }

    /**
     * DELETE /api/orders/{id} — удалить заказ
     */
    public Optional<HTTPResponse> deleteOrder(String id) {
        return delete(BASE_PATH + "/" + id);
    }
}

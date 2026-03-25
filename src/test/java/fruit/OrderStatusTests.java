package fruit;

import com.fasterxml.jackson.core.JsonProcessingException;
import infrastructure.http.HTTPResponse;
import org.junit.jupiter.api.*;
import pages.BasePages.FruitTestBase;

import java.sql.SQLException;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ID: 3.x — Смена статусов заказа.
 * Проверяет все допустимые переходы между статусами.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class OrderStatusTests extends FruitTestBase {

    private int createProductAndReturnId(String name, String category, double price, int stock) throws JsonProcessingException {
        String json = createProductJson(name, category, price, stock);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);
        return extractId(response.get().getBody());
    }

    @Test
    @Order(1)
    @DisplayName("3.1: CREATED → CONFIRMED")
    void shouldTransitionFromCreatedToConfirmed() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        String orderJson = createOrderJson(Map.of(productId, 5));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);

        int orderId = extractId(createResponse.get().getBody());
        assertThat(extractStatus(createResponse.get().getBody())).isEqualTo("CREATED");

        // PATCH /api/orders/{id}/status
        String statusJson = updateStatusJson("CONFIRMED");
        Optional<HTTPResponse> patchResponse = orderApi.updateOrderStatus(String.valueOf(orderId), statusJson);
        assertSuccess(patchResponse);

        // API проверка
        assertThat(extractStatus(patchResponse.get().getBody())).isEqualTo("CONFIRMED");

        // DB проверка
        assertThat(getStatusFromDb(orderId)).isEqualTo("CONFIRMED");
    }

    @Test
    @Order(2)
    @DisplayName("3.2: CONFIRMED → DELIVERED")
    void shouldTransitionFromConfirmedToDelivered() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);

        String orderJson = createOrderJson(Map.of(productId, 3));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Сначала CONFIRMED
        String confirmJson = updateStatusJson("CONFIRMED");
        Optional<HTTPResponse> confirmResponse = orderApi.updateOrderStatus(String.valueOf(orderId), confirmJson);
        assertSuccess(confirmResponse);
        assertThat(extractStatus(confirmResponse.get().getBody())).isEqualTo("CONFIRMED");

        // Затем DELIVERED
        String deliveredJson = updateStatusJson("DELIVERED");
        Optional<HTTPResponse> deliveredResponse = orderApi.updateOrderStatus(String.valueOf(orderId), deliveredJson);
        assertSuccess(deliveredResponse);

        assertThat(extractStatus(deliveredResponse.get().getBody())).isEqualTo("DELIVERED");
        assertThat(getStatusFromDb(orderId)).isEqualTo("DELIVERED");
    }

    @Test
    @Order(3)
    @DisplayName("3.3: CREATED → CANCELLED")
    void shouldCancelCreatedOrder() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Апельсин", "FRUIT", 120.00, 150);

        String orderJson = createOrderJson(Map.of(productId, 2));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        String cancelJson = updateStatusJson("CANCELLED");
        Optional<HTTPResponse> cancelResponse = orderApi.updateOrderStatus(String.valueOf(orderId), cancelJson);
        assertSuccess(cancelResponse);

        assertThat(extractStatus(cancelResponse.get().getBody())).isEqualTo("CANCELLED");
        assertThat(getStatusFromDb(orderId)).isEqualTo("CANCELLED");
    }

    @Test
    @Order(4)
    @DisplayName("3.4: CONFIRMED → CANCELLED")
    void shouldCancelConfirmedOrder() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Виноград", "FRUIT", 250.00, 50);

        String orderJson = createOrderJson(Map.of(productId, 1));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Сначала CONFIRMED
        String confirmJson = updateStatusJson("CONFIRMED");
        orderApi.updateOrderStatus(String.valueOf(orderId), confirmJson);

        // Затем CANCELLED
        String cancelJson = updateStatusJson("CANCELLED");
        Optional<HTTPResponse> cancelResponse = orderApi.updateOrderStatus(String.valueOf(orderId), cancelJson);
        assertSuccess(cancelResponse);

        assertThat(extractStatus(cancelResponse.get().getBody())).isEqualTo("CANCELLED");
        assertThat(getStatusFromDb(orderId)).isEqualTo("CANCELLED");
    }

    @Test
    @Order(5)
    @DisplayName("3.5: DELIVERED → CANCELLED (недопустимо)")
    void shouldNotCancelDeliveredOrder() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        String orderJson = createOrderJson(Map.of(productId, 2));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Сначала DELIVERED
        String deliveredJson = updateStatusJson("DELIVERED");
        orderApi.updateOrderStatus(String.valueOf(orderId), deliveredJson);

        // Проверка статуса в БД
        assertThat(getStatusFromDb(orderId)).isEqualTo("DELIVERED");

        // Попытка отмены — должна быть ошибка
        String cancelJson = updateStatusJson("CANCELLED");
        Optional<HTTPResponse> cancelResponse = orderApi.updateOrderStatus(String.valueOf(orderId), cancelJson);

        // Ожидаем 400 или 422
        assertThat(cancelResponse).isPresent();
        int statusCode = cancelResponse.get().getStatusCode();
        assertThat(statusCode).isIn(400, 422);

        // Статус в БД не изменился
        assertThat(getStatusFromDb(orderId)).isEqualTo("DELIVERED");
    }

    @Test
    @Order(6)
    @DisplayName("3.6: Проверка остатков после CONFIRMED")
    void shouldDeductStockAfterConfirm() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int initialStock = 100;
        int quantity = 5;

        String orderJson = createOrderJson(Map.of(productId, quantity));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // CONFIRMED
        String confirmJson = updateStatusJson("CONFIRMED");
        orderApi.updateOrderStatus(String.valueOf(orderId), confirmJson);

        // Проверка stock в БД: 100 - 5 = 95
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - quantity);
    }

    @Test
    @Order(7)
    @DisplayName("3.7: Проверка восстановления stock после CANCELLED")
    void shouldRestoreStockAfterCancel() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);
        int initialStock = 200;
        int quantity = 10;

        String orderJson = createOrderJson(Map.of(productId, quantity));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Сначала CONFIRMED (stock спишется)
        String confirmJson = updateStatusJson("CONFIRMED");
        orderApi.updateOrderStatus(String.valueOf(orderId), confirmJson);
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - quantity);

        // Затем CANCELLED (stock восстановится)
        String cancelJson = updateStatusJson("CANCELLED");
        Optional<HTTPResponse> cancelResponse = orderApi.updateOrderStatus(String.valueOf(orderId), cancelJson);
        assertSuccess(cancelResponse);

        // Stock восстановлен
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock);
    }
}

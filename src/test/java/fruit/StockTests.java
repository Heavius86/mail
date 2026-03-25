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
 * ID: 4.x — Проверка остатков (stock management).
 * Проверяет корректность списания и возврата stock.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StockTests extends FruitTestBase {

    private int createProductAndReturnId(String name, String category, double price, int stock) throws JsonProcessingException {
        String json = createProductJson(name, category, price, stock);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);
        return extractId(response.get().getBody());
    }

    @Test
    @Order(1)
    @DisplayName("4.1: Создание заказа приводит к списанию остатков со склада")
    void shouldDeductStockOnOrderCreation() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int initialStock = 100;
        int quantity = 5;

        String orderJson = createOrderJson(Map.of(productId, quantity));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);

        // API проверка: stock уменьшен
        int newStock = extractStock(createResponse.get().getBody());
        assertThat(newStock).isEqualTo(initialStock - quantity);

        // DB проверка
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - quantity);
    }

    @Test
    @Order(2)
    @DisplayName("4.2: Заказ с quantity > stock (недостаточно товара)")
    void shouldRejectOrderWhenInsufficientStock() throws JsonProcessingException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 10);

        // quantity = 20 > stock = 10
        String orderJson = createOrderJson(Map.of(productId, 20));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertBadRequest(response);
    }

    @Test
    @Order(3)
    @DisplayName("4.3: Удаление заказа возвращает stock на склад")
    void shouldRestoreStockOnOrderDeletion() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);
        int initialStock = 200;
        int quantity = 10;

        String orderJson = createOrderJson(Map.of(productId, quantity));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Stock уменьшен
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - quantity);

        // Удаляем заказ
        Optional<HTTPResponse> deleteResponse = orderApi.deleteOrder(String.valueOf(orderId));
        assertSuccess(deleteResponse);

        // Stock восстановлен
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock);
    }

    @Test
    @Order(4)
    @DisplayName("4.4: Отмена заказа возвращает stock на склад")
    void shouldRestoreStockOnOrderCancellation() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Апельсин", "FRUIT", 120.00, 150);
        int initialStock = 150;
        int quantity = 7;

        String orderJson = createOrderJson(Map.of(productId, quantity));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Stock уменьшен
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - quantity);

        // Отменяем заказ
        String cancelJson = updateStatusJson("CANCELLED");
        Optional<HTTPResponse> cancelResponse = orderApi.updateOrderStatus(String.valueOf(orderId), cancelJson);
        assertSuccess(cancelResponse);

        // Stock восстановлен
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock);
    }

    @Test
    @Order(5)
    @DisplayName("4.5: Множественные заказы на один товар")
    void shouldHandleMultipleOrdersOnSameProduct() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int initialStock = 100;

        // Первый заказ: quantity = 30
        String order1Json = createOrderJson(Map.of(productId, 30));
        Optional<HTTPResponse> response1 = orderApi.createOrder(order1Json);
        assertSuccess(response1);

        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - 30);

        // Второй заказ: quantity = 20
        String order2Json = createOrderJson(Map.of(productId, 20));
        Optional<HTTPResponse> response2 = orderApi.createOrder(order2Json);
        assertSuccess(response2);

        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - 50);

        // Третий заказ: quantity = 60 (осталось 50, нехватает)
        String order3Json = createOrderJson(Map.of(productId, 60));
        Optional<HTTPResponse> response3 = orderApi.createOrder(order3Json);
        assertBadRequest(response3);

        // Stock не изменился
        assertThat(getStockFromDb(productId)).isEqualTo(initialStock - 50);
    }
}

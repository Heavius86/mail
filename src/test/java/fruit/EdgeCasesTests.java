package fruit;

import com.fasterxml.jackson.core.JsonProcessingException;
import infrastructure.http.HTTPResponse;
import org.junit.jupiter.api.*;
import pages.BasePages.FruitTestBase;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ID: 6.x — Граничные и негативные случаи.
 * Проверяет невалидные входные данные и edge cases.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class EdgeCasesTests extends FruitTestBase {

    private int createProductAndReturnId(String name, String category, double price, int stock) throws JsonProcessingException {
        String json = createProductJson(name, category, price, stock);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);
        return extractId(response.get().getBody());
    }

    @Test
    @Order(1)
    @DisplayName("6.1: quantity = 0 (недопустимо)")
    void shouldRejectZeroQuantity() throws JsonProcessingException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        String orderJson = createOrderJson(Map.of(productId, 0));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertBadRequest(response);
    }

    @Test
    @Order(2)
    @DisplayName("6.2: quantity = -1 (недопустимо)")
    void shouldRejectNegativeQuantity() throws JsonProcessingException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        String orderJson = createOrderJson(Map.of(productId, -1));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertBadRequest(response);
    }

    @Test
    @Order(3)
    @DisplayName("6.3: price = 0 (зависит от валидации)")
    void shouldHandleZeroPrice() throws JsonProcessingException {
        String json = createProductJson("Бесплатный товар", "FRUIT", 0, 10);
        Optional<HTTPResponse> response = productApi.createProduct(json);

        // Либо 201 (допустимо), либо 400 (недопустимо)
        assertThat(response).isPresent();
        int statusCode = response.get().getStatusCode();
        assertThat(statusCode).isIn(201, 400);
    }

    @Test
    @Order(4)
    @DisplayName("6.4: price < 0 (недопустимо)")
    void shouldRejectNegativePrice() throws JsonProcessingException {
        String json = createProductJson("Товар с отрицательной ценой", "FRUIT", -50.00, 100);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertBadRequest(response);
    }

    @Test
    @Order(5)
    @DisplayName("6.5: stock = 0, попытка заказа")
    void shouldRejectOrderWhenStockIsZero() throws JsonProcessingException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 0);

        String orderJson = createOrderJson(Map.of(productId, 1));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertBadRequest(response);
    }

    @Test
    @Order(6)
    @DisplayName("6.6: Пустой массив в POST /api/orders")
    void shouldRejectEmptyOrderArray() throws JsonProcessingException {
        String orderJson = mapper.writeValueAsString(Map.of());
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertBadRequest(response);
    }

    @Test
    @Order(7)
    @DisplayName("6.7: Обновление несуществующего товара")
    void shouldReturn404ForUpdatingNonExistentProduct() throws JsonProcessingException {
        String json = createProductJson("Яблоко", "FRUIT", 100.50, 100);
        Optional<HTTPResponse> response = productApi.updateProduct("99999", json);
        assertNotFound(response);
    }

    @Test
    @Order(8)
    @DisplayName("6.8: Удаление несуществующего товара")
    void shouldReturn404ForDeletingNonExistentProduct() {
        Optional<HTTPResponse> response = productApi.deleteProduct("99999");
        assertNotFound(response);
    }

    @Test
    @Order(9)
    @DisplayName("6.9: Обновление несуществующего заказа")
    void shouldReturn404ForUpdatingNonExistentOrder() throws JsonProcessingException {
        String statusJson = updateStatusJson("CONFIRMED");
        Optional<HTTPResponse> response = orderApi.updateOrderStatus("99999", statusJson);
        assertNotFound(response);
    }

    @Test
    @Order(10)
    @DisplayName("6.10: Удаление несуществующего заказа")
    void shouldReturn404ForDeletingNonExistentOrder() {
        Optional<HTTPResponse> response = orderApi.deleteOrder("99999");
        assertNotFound(response);
    }
}

package fruit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import infrastructure.http.HTTPResponse;
import org.junit.jupiter.api.*;
import pages.BasePages.FruitTestBase;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ID: 2.x — CRUD для заказов.
 * Каждый тест создаёт свои продукты и заказы, не зависит от других тестов.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class OrderCrudTests extends FruitTestBase {

    /**
     * Вспомогательный метод для создания продукта и возврата его ID.
     */
    private int createProductAndReturnId(String name, String category, double price, int stock) throws JsonProcessingException {
        String json = createProductJson(name, category, price, stock);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);
        return extractId(response.get().getBody());
    }

    @Test
    @Order(1)
    @DisplayName("2.1: Создать заказ из 1 позиции")
    void shouldCreateOrderWithOneItem() throws JsonProcessingException, SQLException {
        // Создаём продукт
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        // Создаём заказ
        String orderJson = createOrderJson(Map.of(productId, 5));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertSuccess(response);

        int orderId = extractId(response.get().getBody());

        // Проверка API
        assertThat(extractStatus(response.get().getBody())).isEqualTo("CREATED");
        assertThat(extractOrderProductsCount(response.get().getBody())).isEqualTo(1);

        // Проверка totalPrice: 100.50 * 5 = 502.50
        assertThat(extractTotalPrice(response.get().getBody())).isEqualTo(502.50, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Проверка БД
        assertThat(orderExistsInDb(orderId)).isTrue();
        assertThat(getOrderProductsCountFromDb(orderId)).isEqualTo(1);
    }

    @Test
    @Order(2)
    @DisplayName("2.2: Создать заказ из нескольких позиций")
    void shouldCreateOrderWithMultipleItems() throws JsonProcessingException, SQLException {
        int appleId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int bananaId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);

        String orderJson = createOrderJson(Map.of(
                appleId, 5,
                bananaId, 3
        ));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertSuccess(response);

        // Проверка API
        assertThat(extractOrderProductsCount(response.get().getBody())).isEqualTo(2);

        // totalPrice = 100.50*5 + 80.00*3 = 502.50 + 240.00 = 742.50
        assertThat(extractTotalPrice(response.get().getBody())).isEqualTo(742.50, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Проверка позиций в ответе
        List<JsonNode> orderProducts = extractOrderProducts(response.get().getBody());
        assertThat(orderProducts).hasSize(2);

        // Проверка БД
        int orderId = extractId(response.get().getBody());
        assertThat(getOrderProductsCountFromDb(orderId)).isEqualTo(2);
    }

    @Test
    @Order(3)
    @DisplayName("2.3: Получить заказ по ID")
    void shouldGetOrderById() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Апельсин", "FRUIT", 120.00, 150);

        String orderJson = createOrderJson(Map.of(productId, 2));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);

        int orderId = extractId(createResponse.get().getBody());

        // GET /api/orders/{id}
        Optional<HTTPResponse> getResponse = orderApi.getOrderById(String.valueOf(orderId));
        assertSuccess(getResponse);

        String body = getResponse.get().getBody();
        assertThat(extractId(body)).isEqualTo(orderId);
        assertThat(extractStatus(body)).isEqualTo("CREATED");
    }

    @Test
    @Order(4)
    @DisplayName("2.4: Получить все заказы")
    void shouldGetAllOrders() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Виноград", "FRUIT", 250.00, 50);

        orderApi.createOrder(createOrderJson(Map.of(productId, 1)));
        orderApi.createOrder(createOrderJson(Map.of(productId, 3)));

        Optional<HTTPResponse> response = orderApi.getAllOrders();
        assertSuccess(response);

        String body = response.get().getBody();
        assertThat(body).contains("Виноград");
    }

    @Test
    @Order(5)
    @DisplayName("2.5: Получить заказы по статусу CREATED")
    void shouldGetOrdersByStatus() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        orderApi.createOrder(createOrderJson(Map.of(productId, 2)));

        Optional<HTTPResponse> response = orderApi.getOrdersByStatus("CREATED");
        assertSuccess(response);

        String body = response.get().getBody();
        assertThat(body).contains("Яблоко");

        // DB проверка
        int count = orderDb.getOrdersByStatus("CREATED").size();
        assertThat(count).isGreaterThanOrEqualTo(1);
    }

    @Test
    @Order(6)
    @DisplayName("2.6: Удалить заказ")
    void shouldDeleteOrder() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Помидор", "VEGETABLE", 150.00, 300);

        String orderJson = createOrderJson(Map.of(productId, 1));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);

        int orderId = extractId(createResponse.get().getBody());

        // DELETE /api/orders/{id}
        Optional<HTTPResponse> deleteResponse = orderApi.deleteOrder(String.valueOf(orderId));
        assertSuccess(deleteResponse);

        // GET должен вернуть 404
        assertNotFound(orderApi.getOrderById(String.valueOf(orderId)));

        // DB проверка
        assertThat(orderExistsInDb(orderId)).isFalse();
    }

    @Test
    @Order(7)
    @DisplayName("2.7: POST заказ с несуществующим product")
    void shouldReturn404ForNonExistentProductInOrder() throws JsonProcessingException {
        String orderJson = createOrderJson(Map.of(99999, 1));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertNotFound(response);
    }

    @Test
    @Order(8)
    @DisplayName("2.8: POST заказ с quantity = 0")
    void shouldReturn400ForZeroQuantity() throws JsonProcessingException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        String orderJson = createOrderJson(Map.of(productId, 0));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertBadRequest(response);
    }
}

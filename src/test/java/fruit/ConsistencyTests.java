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
 * ID: 5.x — Целостность данных (data consistency).
 * Проверяет snapshot цен, foreign keys, каскадное удаление.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ConsistencyTests extends FruitTestBase {

    private int createProductAndReturnId(String name, String category, double price, int stock) throws JsonProcessingException {
        String json = createProductJson(name, category, price, stock);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);
        return extractId(response.get().getBody());
    }

    @Test
    @Order(1)
    @DisplayName("5.1: totalPrice в ответе = Σ(price × quantity)")
    void shouldCalculateTotalPriceCorrectly() throws JsonProcessingException, SQLException {
        int appleId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int bananaId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);
        int orangeId = createProductAndReturnId("Апельсин", "FRUIT", 120.00, 150);

        // quantity: apple=5, banana=3, orange=2
        // expected: 100.50*5 + 80.00*3 + 120.00*2 = 502.50 + 240.00 + 240.00 = 982.50
        String orderJson = createOrderJson(Map.of(
                appleId, 5,
                bananaId, 3,
                orangeId, 2
        ));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertSuccess(response);

        double totalPrice = extractTotalPrice(response.get().getBody());
        assertThat(totalPrice).isEqualTo(982.50, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Проверка позиций
        List<JsonNode> orderProducts = extractOrderProducts(response.get().getBody());
        assertThat(orderProducts).hasSize(3);
    }

    @Test
    @Order(2)
    @DisplayName("5.2: price в order_products = snapshot цены на момент заказа")
    void shouldSnapshotPriceAtOrderTime() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int initialPrice = 100;

        String orderJson = createOrderJson(Map.of(productId, 5));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Запоминаем цену в order_products
        double orderProductPrice = getOrderProductPriceFromDb(orderId, productId);
        assertThat(orderProductPrice).isEqualTo(100.50, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Обновляем цену в products
        String updateJson = updateProductJson("Яблоко", "FRUIT", 150.00, 100);
        Optional<HTTPResponse> updateResponse = productApi.updateProduct(String.valueOf(productId), updateJson);
        assertSuccess(updateResponse);

        // Цена в products изменилась
        assertThat(extractPrice(updateResponse.get().getBody())).isEqualTo(150.00, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Но цена в order_products осталась старой (snapshot)
        assertThat(getOrderProductPriceFromDb(orderId, productId)).isEqualTo(100.50, org.assertj.core.api.Assertions.withPrecision(0.01));
    }

    @Test
    @Order(3)
    @DisplayName("5.3: DELETE product с зависимыми заказами (foreign key)")
    void shouldNotDeleteProductWithDependentOrders() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        // Создаём заказ на этот продукт
        String orderJson = createOrderJson(Map.of(productId, 2));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);

        // Попытка удалить продукт — должна быть ошибка (foreign key constraint)
        Optional<HTTPResponse> deleteResponse = productApi.deleteProduct(String.valueOf(productId));
        assertThat(deleteResponse).isPresent();
        int statusCode = deleteResponse.get().getStatusCode();
        assertThat(statusCode).isIn(400, 409);

        // Продукт должен существовать
        assertThat(productExistsInDb(productId)).isTrue();
    }

    @Test
    @Order(4)
    @DisplayName("5.4: DELETE order удаляет order_products")
    void shouldDeleteOrderProductsOnOrderDeletion() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);

        String orderJson = createOrderJson(Map.of(productId, 3));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);
        int orderId = extractId(createResponse.get().getBody());

        // Проверяем, что order_products существуют
        assertThat(getOrderProductsCountFromDb(orderId)).isEqualTo(1);

        // Удаляем заказ
        Optional<HTTPResponse> deleteResponse = orderApi.deleteOrder(String.valueOf(orderId));
        assertSuccess(deleteResponse);

        // order_products должны быть удалены
        int count = orderDb.getOrderProducts(orderId).size();
        assertThat(count).isZero();
    }

    @Test
    @Order(5)
    @DisplayName("5.5: GET /api/products/category/FRUIT — только фрукты")
    void shouldReturnOnlyFruitsForFruitCategory() throws JsonProcessingException, SQLException {
        // Создаём продукты разных категорий
        createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        createProductAndReturnId("Банан", "FRUIT", 80.00, 200);
        createProductAndReturnId("Помидор", "VEGETABLE", 150.00, 300);
        createProductAndReturnId("Огурец", "VEGETABLE", 100.00, 250);

        Optional<HTTPResponse> response = productApi.getProductsByCategory("FRUIT");
        assertSuccess(response);

        String body = response.get().getBody();
        assertThat(body).contains("Яблоко");
        assertThat(body).contains("Банан");
        assertThat(body).doesNotContain("Помидор");
        assertThat(body).doesNotContain("Огурец");

        // DB проверка
        int count = 0;
        for (var product : productDb.getProductsByCategoryWithIdFilter("FRUIT")) {
            count++;
            assertThat(product.get("category")).isEqualTo("FRUIT");
        }
        assertThat(count).isEqualTo(2);
    }
}

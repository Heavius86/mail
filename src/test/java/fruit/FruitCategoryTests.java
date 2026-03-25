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
 * ID: 7.x — Функции FRUIT-категории (специфичные тесты).
 * Проверяют работу именно с фруктами.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FruitCategoryTests extends FruitTestBase {

    private int createProductAndReturnId(String name, String category, double price, int stock) throws JsonProcessingException {
        String json = createProductJson(name, category, price, stock);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);
        return extractId(response.get().getBody());
    }

    @Test
    @Order(1)
    @DisplayName("7.1: Создать FRUIT-товар с минимальным набором полей")
    void shouldCreateFruitWithMinimalFields() throws JsonProcessingException, SQLException {
        String json = createProductJson("Яблоко", "FRUIT", 100.50, 100);
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertSuccess(response);

        assertThat(response.get().getBody()).contains("Яблоко");
        assertThat(response.get().getBody()).contains("FRUIT");

        int productId = extractId(response.get().getBody());

        // DB проверка
        var product = productDb.getProductById(productId).get(0);
        assertThat(product.get("category")).isEqualTo("FRUIT");
    }

    @Test
    @Order(2)
    @DisplayName("7.2: Получить все FRUIT-товары")
    void shouldGetAllFruits() throws JsonProcessingException, SQLException {
        createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        createProductAndReturnId("Банан", "FRUIT", 80.00, 200);
        createProductAndReturnId("Апельсин", "FRUIT", 120.00, 150);

        Optional<HTTPResponse> response = productApi.getProductsByCategory("FRUIT");
        assertSuccess(response);

        String body = response.get().getBody();
        assertThat(body).contains("Яблоко");
        assertThat(body).contains("Банан");
        assertThat(body).contains("Апельсин");

        // DB проверка — COUNT
        int count = productDb.getProductsByCategory("FRUIT").size();
        assertThat(count).isEqualTo(3);
    }

    @Test
    @Order(3)
    @DisplayName("7.3: Создать заказ из FRUIT-товаров")
    void shouldCreateOrderFromFruitProducts() throws JsonProcessingException, SQLException {
        int appleId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int bananaId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);

        String orderJson = createOrderJson(Map.of(
                appleId, 5,
                bananaId, 3
        ));
        Optional<HTTPResponse> createResponse = orderApi.createOrder(orderJson);
        assertSuccess(createResponse);

        int orderId = extractId(createResponse.get().getBody());

        // Проверка позиций заказа в БД
        for (var orderProduct : orderDb.getOrderProducts(orderId)) {
            int productId = ((Number) orderProduct.get("product_id")).intValue();
            // Проверяем, что product существует и имеет category=FRUIT
            var product = productDb.getProductById(productId).get(0);
            assertThat(product.get("category")).isEqualTo("FRUIT");
        }
    }

    @Test
    @Order(4)
    @DisplayName("7.4: Обновить FRUIT-товар (увеличение цены)")
    void shouldIncreaseFruitPrice() throws JsonProcessingException, SQLException {
        int productId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);

        String updateJson = updateProductJson("Яблоко", "FRUIT", 150.00, 100);
        Optional<HTTPResponse> updateResponse = productApi.updateProduct(String.valueOf(productId), updateJson);
        assertSuccess(updateResponse);

        assertThat(extractPrice(updateResponse.get().getBody())).isEqualTo(150.00, org.assertj.core.api.Assertions.withPrecision(0.01));

        // DB проверка
        var product = productDb.getProductById(productId).get(0);
        assertThat(((Number) product.get("price")).doubleValue()).isEqualTo(150.00, org.assertj.core.api.Assertions.withPrecision(0.01));
    }

    @Test
    @Order(5)
    @DisplayName("7.5: Удалить FRUIT-товар и проверить уменьшение списка")
    void shouldDeleteFruitAndVerifyCountDecrease() throws JsonProcessingException, SQLException {
        int appleId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int bananaId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);

        // До удаления: 2 фрукта
        Optional<HTTPResponse> beforeResponse = productApi.getProductsByCategory("FRUIT");
        assertSuccess(beforeResponse);

        // Удаляем Яблоко
        Optional<HTTPResponse> deleteResponse = productApi.deleteProduct(String.valueOf(appleId));
        assertSuccess(deleteResponse);

        // После удаления: только Банан
        Optional<HTTPResponse> afterResponse = productApi.getProductsByCategory("FRUIT");
        assertSuccess(afterResponse);

        String body = afterResponse.get().getBody();
        assertThat(body).doesNotContain("Яблоко");
        assertThat(body).contains("Банан");

        // DB проверка
        int count = productDb.getProductsByCategory("FRUIT").size();
        assertThat(count).isEqualTo(1);
    }

    @Test
    @Order(6)
    @DisplayName("7.6: Заказ из нескольких FRUIT-товаров с проверкой totalPrice")
    void shouldCalculateTotalPriceForMultipleFruits() throws JsonProcessingException, SQLException {
        int appleId = createProductAndReturnId("Яблоко", "FRUIT", 100.50, 100);
        int bananaId = createProductAndReturnId("Банан", "FRUIT", 80.00, 200);
        int orangeId = createProductAndReturnId("Апельсин", "FRUIT", 120.00, 150);
        int grapeId = createProductAndReturnId("Виноград", "FRUIT", 250.00, 50);

        // quantity: apple=2, banana=3, orange=1, grape=4
        // expected: 100.50*2 + 80.00*3 + 120.00*1 + 250.00*4
        //         = 201.00 + 240.00 + 120.00 + 1000.00 = 1561.00
        String orderJson = createOrderJson(Map.of(
                appleId, 2,
                bananaId, 3,
                orangeId, 1,
                grapeId, 4
        ));
        Optional<HTTPResponse> response = orderApi.createOrder(orderJson);
        assertSuccess(response);

        double totalPrice = extractTotalPrice(response.get().getBody());
        assertThat(totalPrice).isEqualTo(1561.00, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Проверка количества позиций
        assertThat(extractOrderProductsCount(response.get().getBody())).isEqualTo(4);

        // DB проверка: все позиции — FRUIT
        int orderId = extractId(response.get().getBody());
        for (var orderProduct : orderDb.getOrderProducts(orderId)) {
            int productId = ((Number) orderProduct.get("product_id")).intValue();
            var product = productDb.getProductById(productId).get(0);
            assertThat(product.get("category")).isEqualTo("FRUIT");
        }
    }
}

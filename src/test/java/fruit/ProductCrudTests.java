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
 * ID: 1.1 — Создать FRUIT-товар
 * Предусловия: нет
 * Шаги:
 *   1. POST /api/products с данными FRUIT-товара
 *   2. GET /api/products/{id} для проверки создания
 *   3. SELECT FROM products WHERE id=X для проверки БД
 * Ожидаемый результат:
 *   - HTTP 201, тело ответа содержит id, name, category=FRUIT
 *   - В БД товар существует с правильными полями
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ProductCrudTests extends FruitTestBase {

    @Test
    @Order(1)
    @DisplayName("1.1: Создать FRUIT-товар")
    void shouldCreateFruitProduct() throws JsonProcessingException, SQLException {
        // 1. POST /api/products
        String json = createProductJson("Яблоко", "FRUIT", 100.50, 100);
        Optional<HTTPResponse> response = productApi.createProduct(json);

        // 2. Проверка API
        assertSuccess(response);
        assertThat(response.get().getBody()).contains("Яблоко");
        assertThat(response.get().getBody()).contains("FRUIT");

        int productId = extractId(response.get().getBody());

        // 3. Проверка БД
        assertThat(productExistsInDb(productId)).isTrue();
        var product = productDb.getProductById(productId).get(0);
        assertThat(product.get("name")).isEqualTo("Яблоко");
        assertThat(product.get("category")).isEqualTo("FRUIT");
        assertThat(((Number) product.get("price")).doubleValue()).isEqualTo(100.50, org.assertj.core.api.Assertions.withPrecision(0.01));
        assertThat(((Number) product.get("stock")).intValue()).isEqualTo(100);
    }

    @Test
    @Order(2)
    @DisplayName("1.2: Создать VEGETABLE-товар")
    void shouldCreateVegetableProduct() throws JsonProcessingException, SQLException {
        String json = createProductJson("Помидор", "VEGETABLE", 150.00, 300);
        Optional<HTTPResponse> response = productApi.createProduct(json);

        assertSuccess(response);
        assertThat(response.get().getBody()).contains("VEGETABLE");

        int productId = extractId(response.get().getBody());

        var product = productDb.getProductById(productId).get(0);
        assertThat(product.get("category")).isEqualTo("VEGETABLE");
        assertThat(((Number) product.get("stock")).intValue()).isEqualTo(300);
    }

    @Test
    @Order(3)
    @DisplayName("1.3: Получить товар по ID")
    void shouldGetProductById() throws JsonProcessingException, SQLException {
        // Создаём товар
        String createJson = createProductJson("Банан", "FRUIT", 80.00, 200);
        Optional<HTTPResponse> createResponse = productApi.createProduct(createJson);
        assertSuccess(createResponse);

        int productId = extractId(createResponse.get().getBody());

        // GET /api/products/{id}
        Optional<HTTPResponse> getResponse = productApi.getProductById(String.valueOf(productId));
        assertSuccess(getResponse);

        // Проверка тела ответа
        assertThat(getResponse.get().getBody()).contains("Банан");
        assertThat(extractPrice(getResponse.get().getBody())).isEqualTo(80.00, org.assertj.core.api.Assertions.withPrecision(0.01));

        // Проверка БД
        var product = productDb.getProductById(productId).get(0);
        assertThat(product.get("name")).isEqualTo("Банан");
    }

    @Test
    @Order(4)
    @DisplayName("1.4: Получить все товары")
    void shouldGetAllProducts() throws JsonProcessingException, SQLException {
        // Создаём несколько товаров
        productApi.createProduct(createProductJson("Яблоко", "FRUIT", 100.50, 100));
        productApi.createProduct(createProductJson("Помидор", "VEGETABLE", 150.00, 300));

        // GET /api/products
        Optional<HTTPResponse> response = productApi.getAllProducts();
        assertSuccess(response);

        // Проверка — в ответе должны быть созданные товары
        String body = response.get().getBody();
        assertThat(body).contains("Яблоко");
        assertThat(body).contains("Помидор");

        // Проверка БД — COUNT
        int count = productDb.getAllProducts().size();
        assertThat(count).isGreaterThanOrEqualTo(2);
    }

    @Test
    @Order(5)
    @DisplayName("1.5: Получить товары по категории FRUIT")
    void shouldGetProductsByCategory() throws JsonProcessingException, SQLException {
        productApi.createProduct(createProductJson("Яблоко", "FRUIT", 100.50, 100));
        productApi.createProduct(createProductJson("Банан", "FRUIT", 80.00, 200));
        productApi.createProduct(createProductJson("Помидор", "VEGETABLE", 150.00, 300));

        Optional<HTTPResponse> response = productApi.getProductsByCategory("FRUIT");
        assertSuccess(response);

        String body = response.get().getBody();
        assertThat(body).contains("Яблоко");
        assertThat(body).contains("Банан");

        // DB проверка
        int count = 0;
        for (var product : productDb.getProductsByCategoryWithIdFilter("FRUIT")) {
            count++;
            assertThat(product.get("category")).isEqualTo("FRUIT");
        }
        assertThat(count).isEqualTo(2);
    }

    @Test
    @Order(6)
    @DisplayName("1.6: Обновить товар (stock)")
    void shouldUpdateProductStock() throws JsonProcessingException, SQLException {
        String createJson = createProductJson("Апельсин", "FRUIT", 120.00, 150);
        Optional<HTTPResponse> createResponse = productApi.createProduct(createJson);
        assertSuccess(createResponse);

        int productId = extractId(createResponse.get().getBody());
        int newStock = 200;

        String updateJson = updateProductJson("Апельсин", "FRUIT", 120.00, newStock);
        Optional<HTTPResponse> updateResponse = productApi.updateProduct(String.valueOf(productId), updateJson);
        assertSuccess(updateResponse);

        // API проверка
        assertThat(extractStock(updateResponse.get().getBody())).isEqualTo(newStock);

        // DB проверка
        assertThat(getStockFromDb(productId)).isEqualTo(newStock);
    }

    @Test
    @Order(7)
    @DisplayName("1.7: Обновить товар (price)")
    void shouldUpdateProductPrice() throws JsonProcessingException, SQLException {
        String createJson = createProductJson("Виноград", "FRUIT", 250.00, 50);
        Optional<HTTPResponse> createResponse = productApi.createProduct(createJson);
        assertSuccess(createResponse);

        int productId = extractId(createResponse.get().getBody());
        double newPrice = 300.00;

        String updateJson = updateProductJson("Виноград", "FRUIT", newPrice, 50);
        Optional<HTTPResponse> updateResponse = productApi.updateProduct(String.valueOf(productId), updateJson);
        assertSuccess(updateResponse);

        // API проверка
        assertThat(extractPrice(updateResponse.get().getBody())).isEqualTo(newPrice, org.assertj.core.api.Assertions.withPrecision(0.01));

        // DB проверка
        var product = productDb.getProductById(productId).get(0);
        assertThat(((Number) product.get("price")).doubleValue()).isEqualTo(newPrice, org.assertj.core.api.Assertions.withPrecision(0.01));
    }

    @Test
    @Order(8)
    @DisplayName("1.8: Удалить товар")
    void shouldDeleteProduct() throws JsonProcessingException, SQLException {
        String createJson = createProductJson("Огурец", "VEGETABLE", 100.00, 250);
        Optional<HTTPResponse> createResponse = productApi.createProduct(createJson);
        assertSuccess(createResponse);

        int productId = extractId(createResponse.get().getBody());

        // DELETE /api/products/{id}
        Optional<HTTPResponse> deleteResponse = productApi.deleteProduct(String.valueOf(productId));
        assertSuccess(deleteResponse);

        // GET должен вернуть 404
        assertNotFound(productApi.getProductById(String.valueOf(productId)));

        // DB проверка
        assertThat(productExistsInDb(productId)).isFalse();
    }

    @Test
    @Order(9)
    @DisplayName("1.9: GET несуществующего товара")
    void shouldReturn404ForNonExistentProduct() {
        Optional<HTTPResponse> response = productApi.getProductById("99999");
        assertNotFound(response);
    }

    @Test
    @Order(10)
    @DisplayName("1.10: POST с невалидными данными")
    void shouldReturn400ForInvalidProductData() throws JsonProcessingException {
        // Отсутствует обязательное поле "name"
        String json = mapper.writeValueAsString(Map.of(
                "category", "FRUIT",
                "price", 100.50,
                "stock", 100
        ));
        Optional<HTTPResponse> response = productApi.createProduct(json);
        assertBadRequest(response);
    }
}

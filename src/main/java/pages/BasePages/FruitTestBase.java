package pages.BasePages;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import pages.ApiPages.OrderApiPage;
import pages.ApiPages.ProductApiPage;
import pages.DbPages.OrderDbPage;
import pages.DbPages.ProductDbPage;

import java.sql.SQLException;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Базовый класс для всех тестов Fruit Order.
 * Содержит API/DB страницы, ObjectMapper и вспомогательные методы.
 */
public class FruitTestBase {

    protected static final ObjectMapper mapper = new ObjectMapper();
    protected ProductApiPage productApi;
    protected OrderApiPage orderApi;
    protected ProductDbPage productDb;
    protected OrderDbPage orderDb;

    @BeforeEach
    void setUp() {
        productApi = new ProductApiPage();
        orderApi = new OrderApiPage();
        productDb = new ProductDbPage();
        orderDb = new OrderDbPage();
    }

    @AfterEach
    void tearDown() {
        // Очистка тестовых данных после каждого теста
        cleanTestProducts();
        cleanTestOrders();
    }

    // ======================== JSON Helpers ========================

    /**
     * Создать JSON для создания товара.
     */
    protected String createProductJson(String name, String category, double price, int stock) {
        try {
            return mapper.writeValueAsString(Map.of(
                    "name", name,
                    "category", category,
                    "price", price,
                    "stock", stock
            ));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Создать JSON для обновления товара.
     */
    protected String updateProductJson(String name, String category, double price, int stock) {
        return createProductJson(name, category, price, stock);
    }

    /**
     * Создать JSON для создания заказа.
     */
    protected String createOrderJson(Map<Integer, Integer> productQuantities) {
        List<Map<String, Object>> items = new ArrayList<>();
        productQuantities.forEach((productId, quantity) -> {
            items.add(Map.of("productId", productId, "quantity", quantity));
        });
        try {
            return mapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Создать JSON для обновления статуса заказа.
     */
    protected String updateStatusJson(String status) {
        try {
            return mapper.writeValueAsString(Map.of("status", status));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Извлечь поле из JSON-ответа.
     */
    protected int extractId(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            return node.get("id").asInt();
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    /**
     * Извлечь поле из JSON-ответа.
     */
    protected double extractPrice(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            return node.get("price").asDouble();
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    /**
     * Извлечь stock из JSON-ответа.
     */
    protected int extractStock(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            return node.get("stock").asInt();
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    /**
     * Извлечь status из JSON-ответа.
     */
    protected String extractStatus(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            return node.get("status").asText();
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    /**
     * Извлечь totalPrice из JSON-ответа.
     */
    protected double extractTotalPrice(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            return node.get("totalPrice").asDouble();
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    /**
     * Извлечь количество позиций в заказе.
     */
    protected int extractOrderProductsCount(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            return node.get("orderProducts").size();
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    /**
     * Извлечь список позиций заказа.
     */
    protected List<JsonNode> extractOrderProducts(String responseBody) throws JsonProcessingException {
        try {
            JsonNode node = mapper.readTree(responseBody);
            List<JsonNode> products = new ArrayList<>();
            node.get("orderProducts").forEach(products::add);
            return products;
        } catch (Exception e) {
            throw new JsonProcessingException("Failed to parse JSON: " + responseBody) {
            };
        }
    }

    // ======================== DB Helpers ========================

    /**
     * Получить stock товара из БД.
     */
    protected int getStockFromDb(int productId) throws SQLException {
        List<Map<String, Object>> result = productDb.getProductById(productId);
        if (!result.isEmpty()) {
            return ((Number) result.get(0).get("stock")).intValue();
        }
        throw new SQLException("Product not found in DB: id=" + productId);
    }

    /**
     * Получить статус заказа из БД.
     */
    protected String getStatusFromDb(int orderId) throws SQLException {
        List<Map<String, Object>> result = orderDb.getOrderById(orderId);
        if (!result.isEmpty()) {
            return (String) result.get(0).get("status");
        }
        throw new SQLException("Order not found in DB: id=" + orderId);
    }

    /**
     * Получить количество позиций заказа в БД.
     */
    protected int getOrderProductsCountFromDb(int orderId) throws SQLException {
        List<Map<String, Object>> result = orderDb.getOrderProducts(orderId);
        return result.size();
    }

    /**
     * Получить цену позиции заказа в БД.
     */
    protected double getOrderProductPriceFromDb(int orderId, int productId) throws SQLException {
        List<Map<String, Object>> result = orderDb.getOrderProducts(orderId);
        for (Map<String, Object> row : result) {
            if (((Number) row.get("product_id")).intValue() == productId) {
                return ((Number) row.get("price")).doubleValue();
            }
        }
        throw new SQLException("Order product not found: orderId=" + orderId + ", productId=" + productId);
    }

    /**
     * Получить количество позиций заказа в БД (reset cursor).
     */
    protected int getOrderProductsQuantityFromDb(int orderId) throws SQLException {
        List<Map<String, Object>> result = orderDb.getOrderProducts(orderId);
        return result.size();
    }

    /**
     * Проверить, что товар существует в БД.
     */
    protected boolean productExistsInDb(int productId) throws SQLException {
        List<Map<String, Object>> result = productDb.getProductById(productId);
        return !result.isEmpty();
    }

    /**
     * Проверить, что заказ существует в БД.
     */
    protected boolean orderExistsInDb(int orderId) throws SQLException {
        List<Map<String, Object>> result = orderDb.getOrderById(orderId);
        return !result.isEmpty();
    }

    // ======================== Cleanup ========================

    /**
     * Удалить все тестовые продукты .
     */
    protected void cleanTestProducts() {
        try {
            productDb.executeUpdate("DELETE FROM products");
        } catch (SQLException e) {
            // ignore cleanup errors
        }
    }

    /**
     * Удалить все тестовые заказы.
     */
    protected void cleanTestOrders() {
        try {
            orderDb.executeUpdate("DELETE FROM order_products ");
            orderDb.executeUpdate("DELETE FROM orders ");
        } catch (SQLException e) {
            // ignore cleanup errors
        }
    }

    // ======================== Assertions ========================

    /**
     * Проверить, что ответ успешный.
     */
    protected void assertSuccess(Optional<infrastructure.http.HTTPResponse> response) {
        assertThat(response).isPresent();
        assertThat(response.get().getStatusCode()).isBetween(200, 299);
    }

    /**
     * Проверить, что ответ — 404.
     */
    protected void assertNotFound(Optional<infrastructure.http.HTTPResponse> response) {
        assertThat(response).isPresent();
        assertThat(response.get().getStatusCode()).isEqualTo(404);
    }

    /**
     * Проверить, что ответ — 400.
     */
    protected void assertBadRequest(Optional<infrastructure.http.HTTPResponse> response) {
        assertThat(response).isPresent();
        assertThat(response.get().getStatusCode()).isEqualTo(400);
    }

    /**
     * Проверить, что ответ — 409.
     */
    protected void assertConflict(Optional<infrastructure.http.HTTPResponse> response) {
        assertThat(response).isPresent();
        assertThat(response.get().getStatusCode()).isEqualTo(409);
    }
}

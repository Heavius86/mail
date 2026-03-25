package pages.DbPages;

import pages.BasePages.BaseDbPage;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class ProductDbPage extends BaseDbPage {
    private static final String TABLE = "products";

    /**
     * Получить товар по ID из БД
     */
    public List<Map<String, Object>> getProductById(int id) throws SQLException {
        return executeQuery("SELECT * FROM " + TABLE + " WHERE id = " + id);
    }

    /**
     * Получить все товары из БД
     */
    public List<Map<String, Object>> getAllProducts() throws SQLException {
        return executeQuery("SELECT * FROM " + TABLE);
    }

    /**
     * Удалить товар по ID из БД
     */
    public int deleteProductById(int id) throws SQLException {
        return executeUpdate("DELETE FROM " + TABLE + " WHERE id = " + id);
    }

    /**
     * Получить товары по категории из БД
     */
    public List<Map<String, Object>> getProductsByCategory(String category) throws SQLException {
        return executeQuery("SELECT * FROM " + TABLE + " WHERE category = '" + category + "'");
    }

    /**
     * Получить товары по категории с фильтром по ID из БД
     */
    public List<Map<String, Object>> getProductsByCategoryWithIdFilter(String category) throws SQLException {
        return executeQuery("SELECT * FROM " + TABLE + " WHERE category = '" + category + "'");
    }

    /**
     * Посчитать количество товаров по категории из БД
     */
    public int countProductsByCategory(String category) throws SQLException {
        List<Map<String, Object>> result = executeQuery("SELECT COUNT(*) as cnt FROM " + TABLE + " WHERE category = '" + category + "'");
        if (!result.isEmpty()) {
            return ((Number) result.get(0).get("cnt")).intValue();
        }
        return 0;
    }
}

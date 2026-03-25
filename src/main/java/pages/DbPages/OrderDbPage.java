package pages.DbPages;

import pages.BasePages.BaseDbPage;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class OrderDbPage extends BaseDbPage {
    private static final String ORDERS_TABLE = "orders";
    private static final String ORDER_PRODUCTS_TABLE = "order_products";

    /**
     * Получить заказ по ID из БД
     */
    public List<Map<String, Object>> getOrderById(int id) throws SQLException {
        return executeQuery("SELECT * FROM " + ORDERS_TABLE + " WHERE id = " + id);
    }

    /**
     * Получить заказы по статусу из БД
     */
    public List<Map<String, Object>> getOrdersByStatus(String status) throws SQLException {
        return executeQuery("SELECT * FROM " + ORDERS_TABLE + " WHERE status = '" + status + "'");
    }

    /**
     * Получить позиции заказа из БД
     */
    public List<Map<String, Object>> getOrderProducts(int orderId) throws SQLException {
        return executeQuery("SELECT * FROM " + ORDER_PRODUCTS_TABLE + " WHERE order_id = " + orderId);
    }

    /**
     * Удалить заказ по ID из БД
     */
    public int deleteOrderById(int id) throws SQLException {
        return executeUpdate("DELETE FROM " + ORDERS_TABLE + " WHERE id = " + id);
    }
}

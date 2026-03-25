package pages.BasePages;

import infrastructure.database.DatabaseConnection;
import infrastructure.database.DatabaseConnectionInterface;
import infrastructure.utils.Loggers;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class BaseDbPage {
    private static final Logger logger = LogManager.getLogger(BaseDbPage.class);

    protected DatabaseConnectionInterface db = DatabaseConnection.INSTANCE;

    protected Connection getConnection() {
        return db.getConnection();
    }

    protected List<Map<String, Object>> executeQuery(String sql) throws SQLException {
        Loggers.CONSOLE.info("SQL QUERY: {}", sql);
        List<Map<String, Object>> result = new ArrayList<>();
        try (Statement stmt = getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columns = metaData.getColumnCount();
            
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columns; i++) {
                    row.put(metaData.getColumnName(i), rs.getObject(i));
                }
                result.add(row);
            }
            Loggers.CONSOLE.info("SQL RESULT: {} rows returned", result.size());
        }
        return result;
    }

    protected int executeUpdate(String sql) throws SQLException {
        Loggers.CONSOLE.info("SQL UPDATE: {}", sql);
        int rowsAffected;
        try (Statement stmt = getConnection().createStatement()) {
            rowsAffected = stmt.executeUpdate(sql);
        }
        Loggers.CONSOLE.info("SQL UPDATE RESULT: {} rows affected", rowsAffected);
        return rowsAffected;
    }

    protected void closeConnection() {
        db.closeConnection();
    }
}

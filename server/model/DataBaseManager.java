package server.model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;


public class DataBaseManager {
    private static String url;
    private static String user;
    private static String password;
    private static final Logger LOG = Logger.getLogger(DataBaseManager.class.getName());


    public DataBaseManager(String url, String user, String password){
        this.url = url;
        this.user = user;
        this.password = password;
    }


    public String addComputer(Map<String, Object> map) throws SQLException{
        String sql = """
        INSERT INTO computers( 
            id,
            hostname,
            display_name,
            mac_address)
        VALUES (?, ?, ?, ?)
        ON CONFLICT (id) DO UPDATE
        SET mac_address = COALESCE(EXCLUDED.mac_address, computers.mac_address)
        RETURNING display_name;
        """;

        if(map == null || map.isEmpty()){
            throw new IllegalArgumentException("Map не может быть пустой");
        }

        String displayName = (String) map.get("display_name");

        try (Connection conn = DriverManager.getConnection(url, user, password);
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, UUID.fromString((String) map.get("id")));
            pstmt.setString(2, (String) map.get("hostname"));
            pstmt.setString(3, displayName);
            pstmt.setObject(4, map.get("mac_address"), Types.OTHER);
            try (ResultSet res = pstmt.executeQuery()) {
                if (res.next()) {
                    return res.getString("display_name");
                }
            }
            throw new SQLException("Компьютер не найден");
        }

    }



    public void addMetrics(Map<String, Object> metrics){
        String sql = """
        INSERT INTO metrics( 
        computer_id,
        cpuPercent, 
        ramUsedMB, 
        ramTotalMB, 
        ramLoadPercent, 
        diskUsedMB, 
        diskTotalMB, 
        diskPercent) 
        VALUES(?,?,?,?,?,?,?,?);
        """;

        if  (metrics.isEmpty() || metrics == null){
            throw new IllegalArgumentException("Map metrics не может быть пустой");
        }

        try(Connection conn = DriverManager.getConnection(url, user, password);
                PreparedStatement pstmt = conn.prepareStatement(sql)){
                    
                String[] keys = new String[]{"cpuPercent", 
                "ramUsedMB", "ramTotalMB", 
                "ramLoadPercent", "diskUsedMB", 
                "diskTotalMB", "diskPercent"};


                pstmt.setObject(1, UUID.fromString((String) metrics.get("id")));
                
                for(int i = 0; i<keys.length; i++){
                    Object val = metrics.get(keys[i]);
                    if (val != null) {
                        pstmt.setFloat(i+2, ((Number) val).floatValue());
                    } else {
                        pstmt.setNull(i+2, java.sql.Types.REAL);
                    }
                }
                pstmt.executeUpdate();
                LOG.fine("Данные успешно добавлены");
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка добавления в бд", e);
        }
    }

    public List<Object[]> getMetricHistory(UUID computerId) throws SQLException {
        String sql = """
            SELECT recorded_at, cpuPercent, ramLoadPercent, diskPercent
            FROM metrics
            WHERE computer_id = ?
            AND recorded_at >= NOW() - INTERVAL '24 hours'
            ORDER BY recorded_at
            """;

        List<Object[]> history = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(url, user, password);
            PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, computerId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    history.add(new Object[] {
                        rs.getTimestamp("recorded_at").toInstant().getEpochSecond(),
                        rs.getObject("cpuPercent"),
                        rs.getObject("ramLoadPercent"),
                        rs.getObject("diskPercent")
                    });
                }
            }
        }

        return history;
    }

    public void initTable(){
        String tablePC = """
            CREATE TABLE IF NOT EXISTS computers (
            id UUID PRIMARY KEY,
            hostname VARCHAR(100),
            display_name VARCHAR(100),
            mac_address MACADDR
            );
        """;

        String tableMetrics = """
            CREATE TABLE IF NOT EXISTS metrics (
            id SERIAL PRIMARY KEY,
            computer_id UUID NOT NULL REFERENCES computers (id) ON DELETE CASCADE,
            cpuPercent REAL,
            ramUsedMB REAL,
            ramTotalMB REAL,
            ramLoadPercent REAL,
            diskUsedMB REAL,
            diskTotalMB REAL,
            diskPercent REAL
            );
        """;

        try(Connection conn = DriverManager.getConnection(url, user, password);
                Statement stmt = conn.createStatement()){
            stmt.execute(tablePC);
            stmt.execute(tableMetrics);
            stmt.execute("ALTER TABLE metrics ADD COLUMN IF NOT EXISTS recorded_at TIMESTAMPTZ");
            stmt.execute("ALTER TABLE metrics ALTER COLUMN recorded_at SET DEFAULT CURRENT_TIMESTAMP");
            LOG.info("Таблицы успешно созданы");
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка при создании таблиц", e);
        }
    }

    public void renameComputer(UUID id, String newName){
        String sql = """
            UPDATE computers
            SET display_name = ?
            WHERE id = ?;
        """;

        try(Connection conn = DriverManager.getConnection(url, user, password);
            PreparedStatement pstmt = conn.prepareStatement(sql)){
            pstmt.setString(1, newName);
            pstmt.setObject(2, id);
            pstmt.executeUpdate();
            LOG.info("Успешное обновление display_name: " + newName);
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка при обновлении diplay_name", e);
        }
    }

    public Map<UUID, Map<String, Object>> getAllComputers(){
        String sql = """
            SELECT * FROM computers;
        """;
        Map<UUID, Map<String, Object>> computers = new ConcurrentHashMap<>();
        try(Connection conn = DriverManager.getConnection(url, user, password);
         Statement stmt = conn.createStatement()){
            ResultSet rs = stmt.executeQuery(sql);
            
            while (rs.next()) {
                Map<String, Object> computer = new HashMap<>();
                UUID id = rs.getObject("id", UUID.class);
                String hostname = rs.getString("hostname");
                String displayName = rs.getString("display_name");
                String macAddress = rs.getString("mac_address");
                computer.put("id", id);
                computer.put("hostname", hostname);
                computer.put("display_name", displayName);
                computer.put("mac_address", macAddress);
                computers.put(id, computer);
            }
            LOG.info(computers.isEmpty() ? "В таблице нету данных о пк": "Данные о пк загружены");
            return computers;
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка при загрузке данных из бд", e);
            return computers;
        }
        
    }

    public boolean deleteComputer(UUID uuid){
        String sql = "DELETE FROM computers WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(url, user, password);
            PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setObject(1, uuid);

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                LOG.info("Компьютер успешно удалён: " + uuid);
                return true;
            }

            return false;

        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Ошибка при удалении компьютера", e);
            return false;
        }

    }
}

package server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;


public class DataBaseManager {
    private static String url;
    private static String user;
    private static String password;
    private static final Logger LOG = Logger.getLogger(TcpServer.class.getName());


    public DataBaseManager(String url, String user, String password){
        this.url = url;
        this.user = user;
        this.password = url;
    }


    public void addComputer(Map<String, Object> map){
        String sql = """
        INSERT INTO computers( 
            id,
            hostname,
            display_name,
            mac_addres) 
        VALUES(?,?,?,?);
        """;

        if(map.isEmpty() || map == null){
            throw new IllegalArgumentException("Map не может быть пустой");
        }

        try (Connection conn = DriverManager.getConnection(url, user, password);
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, UUID.fromString((String) map.get("id")));
            pstmt.setString(2, (String) map.get("hostname"));
            pstmt.setString(3, (String) map.get("display_name"));
            pstmt.setObject(4, map.get("mac_addres"), Types.OTHER);
            pstmt.executeUpdate();
            LOG.info("Успешное добавление компьютера");
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Ошибка добавления компьютера в бд или UUID уже есть", e);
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
                LOG.info("Данные успешно добавлены");
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка добавления в бд", e);
        }
    }


    public void initTable(){
        String tablePC = """
            CREATE TABLE IF NOT EXISTS computers (
            id UUID PRIMARY KEY,
            hostname VARCHAR(100),
            display_name VARCHAR(100),
            mac_addres MACADDR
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
            LOG.info("Таблицы успешно созданы");
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка при создании таблиц", e);
        }
    }



}

package server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Map;

public class DataBaseManager {
    private static String url;
    private static String user;
    private static String password;

    public DataBaseManager(String url, String user, String password){
        this.url = url;
        this.user = user;
        this.password = url;
    }

    public void addData(Map<String, Object> metrics){
        String sql = """
        INSERT INTO metrics(hostname, 
        cpuPercent, 
        ramUsedMB, ramTotalMB, 
        ramLoadPercent, 
        diskUsedMB, 
        diskTotalMB, 
        diskPercent) 
        VALUES(?,?,?,?,?,?,?)
        """;


    }
    private void initTable(){
        String sql = """
            CREATE TABLE IF NOT EXISTS metrics (
            id SERIAL PRIMARY_KEY,
            hostname VARCHAR(100),
            cpuPercent REAL,
            ramUsedMB REAL,
            ramTotalMB REAL,
            ramLoadPercent REAL,
            diskUsedMB REAL,
            diskTotalMB REAL,
            diskPercent REAL
            );
        """;

        try(Connection conn = DriverManager.getConnection(url, user, password)){

        }catch(Exception e){
            
        }
    }
}

package server;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.Level;



public class ServerApp {

    private static final Logger SERVER_LOG = Logger.getLogger("server");
    public static void main(String[] args) {
        DataBaseManager bd = new DataBaseManager("","","");
        bd.initTable();
        Map<String, Object> mape = Map.of(
        "id", UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
        "hostname", "Nikita-MacBook",
        "cpuPercent", 23.4,
        "ramUsedMB", 8000.0,
        "ramTotalMB", 16000.0,
        "ramLoadPercent", 50.0,
        "diskUsedMB", 20000.0,
        "diskTotalMB", 500000.0,
        "diskPercent", 50.0
        );
        bd.addComputer(mape);
        bd.addMetrics(mape);

        TcpServer server = new TcpServer(8000);
        try{
            configureLogging();
            server.start();
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    private static void configureLogging() throws IOException{
        Files.createDirectories(Path.of("logs"));
        FileHandler file = new FileHandler("logs/server-%g.log", 1_000_000, 3, true);
        file.setEncoding("UTF-8");
        file.setFormatter(new SimpleFormatter());
        file.setLevel(Level.INFO);

        SERVER_LOG.addHandler(file);
    }
}

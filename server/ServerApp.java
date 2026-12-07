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
        DataBaseManager bd = new DataBaseManager("jdbc:postgresql://localhost:5432/postgres", "nikitagarkusa", "1545");

        TcpServer server = new TcpServer(8000, bd);
        WebServer web = new WebServer(server, bd);
        web.start();
        try{
            configureLogging();
            server.start();
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    private static void configureLogging() throws IOException{
        //TODO: Разделить логи на файлы
        Files.createDirectories(Path.of("logs"));
        FileHandler file = new FileHandler("logs/server-%g.log", 1_000_000, 3, true);
        file.setEncoding("UTF-8");
        file.setFormatter(new SimpleFormatter());
        file.setLevel(Level.INFO);

        SERVER_LOG.addHandler(file);
    }
}

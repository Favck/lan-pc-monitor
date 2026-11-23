package server;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.Level;



public class ServerApp {

    private static final Logger SERVER_LOG = Logger.getLogger("server");
    public static void main(String[] args) {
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

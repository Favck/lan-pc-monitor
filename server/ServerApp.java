package server;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.Level;
import io.github.cdimascio.dotenv.Dotenv;



public class ServerApp {

    private static final Logger SERVER_LOG = Logger.getLogger("server");
    public static void main(String[] args) {
        Dotenv dotenv =  Dotenv.load();
        DataBaseManager bd = new DataBaseManager(dotenv.get("url"), dotenv.get("user"), dotenv.get("password"));

        TcpServer server = new TcpServer(8000, bd);
        WebServer web = new WebServer(server, bd);
        web.start();
        try{
            configureLogging();
            getInfoIp();
            server.start();
        }catch(Exception e){
            e.printStackTrace();
        }
    }

    private static void getInfoIp() throws Exception{
        for(NetworkInterface net : Collections.list(NetworkInterface.getNetworkInterfaces())){
            if(!net.isUp() || net.isLoopback()){
                continue;
            }

                for(var address : Collections.list(net.getInetAddresses())){
                    if(address instanceof Inet4Address && !address.isLinkLocalAddress()){
                        SERVER_LOG.info(net.getName() + " HOST_IP=" + address.getHostAddress());
                    }
                }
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

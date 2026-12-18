package server;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import io.github.cdimascio.dotenv.Dotenv;

public class WebServer {
    private TcpServer tcp;
    private DataBaseManager bd;
    ObjectMapper mapper = new ObjectMapper();
    private static final Logger LOG = Logger.getLogger(WebServer.class.getName());
    private Dotenv dotenv = Dotenv.load();

    public WebServer(TcpServer tcp, DataBaseManager bd){
        this.tcp = tcp;
        this.bd = bd;
    }

    public void start(){
        
        try{
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", Integer.parseInt(dotenv.get("HTTP_PORT"))), 0);

        server.createContext("/", exchange -> {

            InputStream input = getClass().getResourceAsStream("/index.html");
            if (input == null) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }

            byte[] data;
            try (input) {
                    data = input.readAllBytes();
            }
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");

            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();

        });
        
        server.createContext("/api/computers", exchange -> {

            Map<UUID,Map<String,Object>> computers = tcp.getComputers();
            
            computers.forEach((uuid, computer) ->{
                boolean online = System.currentTimeMillis() - tcp.getLastSeen().getOrDefault(uuid, 0L) < Integer.parseInt(dotenv.get("OFFLINE_TIMEOUT"));
                computer.put("online", online);
            });
            byte[] data = mapper.writeValueAsBytes(computers);
            
            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });

        server.createContext("/api/metrics", exchange ->{
            byte[] data = mapper.writeValueAsBytes(tcp.getLatestMetrics());
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });

        server.createContext("/api/computers/", exchange ->{
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if(path.endsWith("display-name") && "PATCH".equals(method)){
                String[] parts = path.split("/");
                UUID uuid = UUID.fromString((String) parts[3]);

                String body = new String(exchange.getRequestBody().readAllBytes());
                String newName = mapper.readTree(body).get("display_name").asText();
                
                Map<String, Object> computer = tcp.getComputers().get(uuid);

                if(computer != null){
                    bd.renameComputer(uuid, newName);
                    computer.put("display_name", newName);
                    
                }

                exchange.sendResponseHeaders(204, -1);
                
            }else if((path.endsWith("reboot") || path.endsWith("shutdown"))&& "POST".equals(method)){
                String[] parts = path.split("/");
                UUID uuid = UUID.fromString((String) parts[3]);
                String command = ((String) parts[4]).toUpperCase();
        
                Map<String, Object> computer = tcp.getComputers().get(uuid);

                if(computer != null){
                    tcp.getPendingComands().put(uuid, command);
                    exchange.sendResponseHeaders(202, -1);
                }else{
                    exchange.sendResponseHeaders(404, -1);
                }
                

            }else if ("DELETE".equals(method)) {

                String[] parts = path.split("/");
                UUID uuid = UUID.fromString(parts[3]);

                if (!tcp.getComputers().containsKey(uuid)) {
                    exchange.sendResponseHeaders(404, -1);// такого компьютера нету
                }else {
                    boolean online = System.currentTimeMillis()
                        - tcp.getLastSeen().getOrDefault(uuid, 0L)
                        < Integer.parseInt(dotenv.get("OFFLINE_TIMEOUT"));

                    if (online) {
                        tcp.getPendingComands().put(uuid, "STOP_AGENT");
                        exchange.sendResponseHeaders(202, -1); //компьютер оналайн, запрос на удаление в очереди.

                    } else if (tcp.deleteComputer(uuid)) {
                        exchange.sendResponseHeaders(204, -1); //компьютер оффлайн и успешно удалён

                    } else {
                        exchange.sendResponseHeaders(500, -1); // ошибка
                    }
                }
            }
            exchange.close();
        });

        server.createContext("/api/metrics/history/", exchange -> {
            try {
                if (!"GET".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1);//
                    return;
                }

                String path = exchange.getRequestURI().getPath();
                UUID uuid = UUID.fromString(
                        path.substring("/api/metrics/history/".length())
                );

                byte[] data = mapper.writeValueAsBytes(bd.getMetricHistory(uuid));
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, data.length);
                exchange.getResponseBody().write(data);
            } catch (IllegalArgumentException e) {
                exchange.sendResponseHeaders(400, -1);
            } catch (SQLException e) {
                LOG.log(Level.SEVERE, "Не удалось загрузить историю метрик", e);
                exchange.sendResponseHeaders(500, -1);
            } finally {
                exchange.close();
            }
    });

        server.start();

        }catch(IOException e){
            LOG.log(Level.SEVERE, "Ошибка запуска HTTP-сервера", e);
        }
    }
}

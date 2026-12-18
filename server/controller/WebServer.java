package server.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import io.github.cdimascio.dotenv.Dotenv;

public class WebServer {
    private final MonitorController monitor;
    ObjectMapper mapper = new ObjectMapper();
    private static final Logger LOG = Logger.getLogger(WebServer.class.getName());
    private Dotenv dotenv = Dotenv.load();

    public WebServer(MonitorController monitor){
        this.monitor = monitor;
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

            byte[] data = mapper.writeValueAsBytes(monitor.getComputers());

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
            exchange.close();
        });

        server.createContext("/api/metrics", exchange ->{
            byte[] data = mapper.writeValueAsBytes(monitor.getLatestMetrics());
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
                
                monitor.renameComputer(uuid, newName);

                exchange.sendResponseHeaders(204, -1);
                
            }else if((path.endsWith("reboot") || path.endsWith("shutdown"))&& "POST".equals(method)){
                String[] parts = path.split("/");
                UUID uuid = UUID.fromString((String) parts[3]);
                String command = ((String) parts[4]).toUpperCase();
        
                if (monitor.hasComputer(uuid)) {
                    monitor.queueCommand(uuid, command);
                    exchange.sendResponseHeaders(202, -1);
                }else{
                    exchange.sendResponseHeaders(404, -1);
                }
                

            }else if ("DELETE".equals(method)) {

                String[] parts = path.split("/");
                UUID uuid = UUID.fromString(parts[3]);

                if (!monitor.hasComputer(uuid)) {
                    exchange.sendResponseHeaders(404, -1);// такого компьютера нету
                }else {
                    if (monitor.isOnline(uuid)) {
                        monitor.queueCommand(uuid, "STOP_AGENT");
                        exchange.sendResponseHeaders(202, -1); //компьютер оналайн, запрос на удаление в очереди.

                    } else if (monitor.deleteComputer(uuid)) {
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

                byte[] data = mapper.writeValueAsBytes(monitor.getMetricHistory(uuid));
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

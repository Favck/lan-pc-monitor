package server.controller;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

public class TcpServer {
    
    private final int port;
    private static final Logger LOG = Logger.getLogger(TcpServer.class.getName());
    private final ObjectMapper mapper = new ObjectMapper();
    private final MonitorController monitor;

    public TcpServer(int port, MonitorController monitor){
        this.port = port;
        this.monitor = monitor;
    }

    public void start() throws IOException{
        ExecutorService workers = Executors.newFixedThreadPool(50);
        try (ServerSocket listener = new ServerSocket(port)) {
            LOG.info("Сервер ожидает на порту " + port);
            while (true) {
                Socket socket = listener.accept();
                LOG.fine("Агент подключился: " + socket.getRemoteSocketAddress());
                Runnable task = () -> handleClient(socket);
                workers.execute(task);
            
            }

        }catch(IOException e){
            LOG.log(Level.SEVERE, "Сбой TCP-сервера", e);
        }finally{
            workers.shutdown();
            LOG.info("Успешное закрытие потоков");
        }
    }


    private void handleClient(Socket socket){
        try(socket){
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));

            String request;
            UUID stoppingAgent = null;
            while ((request = in.readLine()) != null) {
                
            
            try{
                Map<String, Object> data = mapper.readValue(request, new TypeReference<Map<String, Object>>() {});

                switch ((String)data.get("type")) {
                    case "METRICS":
                        monitor.handleMetric(data);
                        UUID uuid = UUID.fromString((String) data.get("id"));
                        String command = monitor.takeCommand(uuid);
                        if ("STOP_AGENT".equals(command)) {
                            stoppingAgent = uuid;
                        }
                        out.write(command == null ? "OK" : command);
                        out.newLine();
                        out.flush();
                        break;
                    case "REGISTER": 
                        monitor.handleRegister(data);
                        LOG.info("Успешное добавление компьютера");
                        break;
                    case "AGENT_STOPPED":
                        if (stoppingAgent != null) {
                            LOG.info("Агент подтвердил остановку: " + stoppingAgent);
                            monitor.deleteComputer(stoppingAgent);
                            return;
                        }
                        break;

                }

                LOG.fine("Сервер успешно обработал клиента");
            }catch(Exception e){
                LOG.log(Level.SEVERE, "Ошибка при чтении метрик.", e);
            }
        }
        }catch(SocketException e){
            LOG.log(Level.FINE, "Соединение с клиентом прервано", e);
        }catch(IOException e){
            LOG.log(Level.SEVERE, "Ошибка сервера при работае с клиентом", e);
        }finally {
            LOG.info("Клиент отключился: " + socket.getRemoteSocketAddress());
        }
    }


    public void stop(){
        System.exit(0);
    }
}

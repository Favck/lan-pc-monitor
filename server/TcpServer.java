package server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

public class TcpServer {
    
    private int port;
    private static final Logger LOG = Logger.getLogger(TcpServer.class.getName());
    private final ObjectMapper mapper = new ObjectMapper();
    private DataBaseManager managerBd;
    private final Map<UUID, Map<String, Object>> latestMetrics = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Object>> computers = new ConcurrentHashMap<>();
    private final Map<UUID, String> pendingComands = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSeen = new ConcurrentHashMap<>();

    public TcpServer(int port, DataBaseManager bd){
        this.port = port;
        this.managerBd = bd;
        this.computers.putAll(bd.getAllComputers());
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
                        handleMetric(data); 
                        UUID uuid = UUID.fromString((String) data.get("id"));
                        String command = pendingComands.remove(uuid);
                        if ("STOP_AGENT".equals(command)) {
                            stoppingAgent = uuid;
                        }
                        lastSeen.put(uuid, System.currentTimeMillis());
                        out.write(command == null ? "OK" : command);
                        out.newLine();
                        out.flush();
                        break;
                    case "REGISTER": 
                        handleRegister(data);
                        LOG.info("Успешное добавление компьютера");
                        break;
                    case "AGENT_STOPPED":
                        if (stoppingAgent != null) {
                            LOG.info("Агент подтвердил остановку: " + stoppingAgent);
                            deleteComputer(stoppingAgent);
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


    public void handleMetric(Map<String, Object> data){
        managerBd.addMetrics(data);
        UUID id = UUID.fromString((String) data.get("id"));
        latestMetrics.put(id, data);
        
    }

    public void handleRegister(Map<String, Object> data){
        try{
            String displayName = managerBd.addComputer(data);
            data.put("display_name", displayName);
            computers.put(UUID.fromString((String) data.get("id")), data);
        }catch(SQLException e){
            LOG.log(Level.SEVERE, "Ошибка при добавлении компьютера", e);
        }
    }

    public boolean deleteComputer(UUID uuid) {
        if (managerBd.deleteComputer(uuid)) {
            computers.remove(uuid);
            latestMetrics.remove(uuid);
            pendingComands.remove(uuid);
            lastSeen.remove(uuid);

            return true;
        }

        return false;
    }
            
    public void stop(){
        System.exit(0);
    }
    public Map<UUID, Map<String, Object>> getComputers() {
        return computers;
    }

    public Map<UUID, Map<String, Object>> getLatestMetrics() {
        return latestMetrics;
    }

    public Map<UUID, String> getPendingComands() {
        return pendingComands;
    }

    public Map<UUID, Long> getLastSeen(){
        return lastSeen;
    }

}
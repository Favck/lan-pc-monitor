package server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class TcpServer {
    private int port;

    public TcpServer(int port){
        this.port = port;
    }

    public void start() throws IOException{
        ExecutorService workers = Executors.newFixedThreadPool(3);
        try (ServerSocket listener = new ServerSocket(port)) {
            while (true) {
            System.out.println("Ожидаем на " + port);
            Socket socket = listener.accept();
            
            Runnable task = () -> handleClient(socket);
            workers.execute(task);
            }

        }catch(IOException e){
            e.printStackTrace();
        }finally{
            workers.shutdown();
        }
    }


    private void handleClient(Socket socket){
        try(socket){
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));

            String request = in.readLine();
            System.out.println(request);

            out.write("PONG");
            out.newLine();
            out.flush();

        }catch(IOException e){
            e.printStackTrace();
        }
    }
}
package server;
public class ServerApp {
    public static void main(String[] args) {
        TcpServer server = new TcpServer(8000);
        try{
            server.start();
        }catch(Exception e){
            e.printStackTrace();
        }
        
    }
}

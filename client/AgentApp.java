package client;

public class AgentApp {
    public static void main(String[] args) {
        ServerClient client = new ServerClient(8000);
        try{
            client.send();
        }catch(Exception e){
            e.printStackTrace();
        }
         
    }
}

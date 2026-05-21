import org.apache.xmlrpc.WebServer;
import java.util.*;

public class ChatRoomImpl implements ChatRoom {

    private Map<String, List<String>> pendingMessages = new HashMap<>();
    private Set<String> users = new LinkedHashSet<>();

    @Override
    public synchronized Boolean subscribe(String pseudo) {
        if (users.contains(pseudo)) return false;
        users.add(pseudo);
        pendingMessages.put(pseudo, new ArrayList<>());
        System.out.println("[Server] " + pseudo + " joined. (" + users.size() + " user(s))");
        broadcastMessage("*** " + pseudo + " has joined the chat ***", null);
        return true;
    }

    @Override
    public synchronized Boolean unsubscribe(String pseudo) {
        users.remove(pseudo);
        pendingMessages.remove(pseudo);
        System.out.println("[Server] " + pseudo + " left. (" + users.size() + " user(s))");
        broadcastMessage("*** " + pseudo + " has left the chat ***", pseudo);
        return true;
    }

    @Override
    public synchronized Boolean postMessage(String pseudo, String message) {
        String formatted = "[" + pseudo + "] " + message;
        System.out.println("[Server] Broadcasting: " + formatted);
        broadcastMessage(formatted, null);
        return true;
    }

    @Override
    public synchronized List<String> getMessages(String pseudo) {
        List<String> msgs = pendingMessages.get(pseudo);
        if (msgs == null) return new Vector<>();
        Vector<String> result = new Vector<>(msgs);
        msgs.clear();
        return result;
    }

    private void broadcastMessage(String message, String exclude) {
        for (String pseudo : users) {
            if (pseudo.equals(exclude)) continue;
            pendingMessages.get(pseudo).add(message);
        }
    }

    public static void main(String[] args) {
        try {
            System.out.println("[Server] Starting XML-RPC server on port 8080...");
            WebServer server = new WebServer(8080);
            server.addHandler("chatroom", new ChatRoomImpl());
            server.start();
            System.out.println("[Server] ChatRoom ready. Waiting for clients...");
        } catch (Exception e) {
            System.err.println("[Server] Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
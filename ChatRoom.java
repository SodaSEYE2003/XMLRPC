/**
 * ChatRoom: Interface locale représentant le contrat du serveur chat.
 * En XML-RPC, plus besoin de Remote ni RemoteException.
 * subscribe() ne prend plus de référence ChatUser car le serveur
 * ne peut pas appeler le client directement.
 */
public interface ChatRoom {
    Boolean subscribe(String pseudo);
    Boolean unsubscribe(String pseudo);
    Boolean postMessage(String pseudo, String message);
    java.util.List<String> getMessages(String pseudo);
}
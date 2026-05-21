/**
 * ChatUser: Interface locale représentant le contrat du client chat.
 * En XML-RPC, displayMessage() est appelée localement par le thread
 * de polling, et non plus par le serveur via callback comme en RMI.
 */
public interface ChatUser {
    void displayMessage(String message);
}
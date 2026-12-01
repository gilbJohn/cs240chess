package client;

import java.io.IOException;
import java.util.Scanner;

public class ClientMain {
    private static PlayingClient playing = null;
    private static String authToken = null;
    private static final ServerFacade FACADE = new ServerFacade(8080);
    private static final LoggedOutClient LOGGED_OUT_CLIENT = new LoggedOutClient(FACADE);
    private static final LoggedInClient LOGGED_IN_CLIENT = new LoggedInClient(FACADE);

    public static void main(String[] args) throws IOException, InterruptedException {



        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                if (authToken == null) {
                    System.out.println("\n[Logged OUT] > ");
                } else if (playing != null) {
                    System.out.println("\n[Playing] > ");
                } else {
                    System.out.println("[Logged IN] > ");
                }

                if (!scanner.hasNextLine()) {
                    break;
                }

                String input = scanner.nextLine().trim();
                String[] parts = input.split("\\s+");
                String command = parts[0];

                if ("quit".equals(command)) {
                    break;
                }
                try {
                    if (authToken == null) {handleLogout(parts, scanner);}
                    else if (playing != null) {handlePlaying(parts, scanner);}
                    else {handleLoggin(parts, scanner);}
                } catch (IOException | RuntimeException e) {
                    System.out.print(e.getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private static void handlePlaying(String[] parts, Scanner scanner) {
        switch (parts[0]) {
            case "help" -> playing.printHelp();
            case "redraw" -> playing.redraw();
            case "leave" -> {
                playing.leave();
                playing = null;
            }
            case "move" -> playing.move(parts);
            case "resign" -> {
                System.out.println("Are you sure you want to resign? Y/N");

                String answer = scanner.nextLine().trim();

                if (answer.equalsIgnoreCase("yes") || answer.equalsIgnoreCase("Y")) {
                    playing.resign();
                } else {
                    System.out.println("resignation canceled");
                }
            }
            case "highlight" -> playing.highlight(parts);
            default -> System.out.println("Enter a Valid Command");
        }
    }


    private static void handleLogout(String[] parts, Scanner scanner) throws IOException, InterruptedException {
        switch (parts[0]) {
            case "help" -> LOGGED_OUT_CLIENT.printHelp();
            case "register" -> authToken = LOGGED_OUT_CLIENT.register(parts);
            case "login" -> authToken = LOGGED_OUT_CLIENT.login(parts);
            default -> System.out.println("Please enter a valid command.");
        }
    }

    private static void handleLoggin(String[] parts, Scanner scanner) throws IOException, InterruptedException {
        switch (parts[0]) {
            case "help" -> LOGGED_IN_CLIENT.printHelp();
            case "logout" -> authToken = LOGGED_IN_CLIENT.logout(authToken);
            case "create" -> LOGGED_IN_CLIENT.createGame(parts, authToken);
            case "list" -> LOGGED_IN_CLIENT.listGames(authToken);
            case "join" -> playing = LOGGED_IN_CLIENT.joinGame(parts, authToken);
            case "observe" -> playing = LOGGED_IN_CLIENT.observe(parts, authToken);
            default -> System.out.println("Please enter a valid command.");
        }
    }
}
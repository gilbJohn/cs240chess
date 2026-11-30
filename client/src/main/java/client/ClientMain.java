package client;

import chess.*;

import java.io.IOException;
import java.util.Objects;
import java.util.Scanner;

public class ClientMain {
    public static void main(String[] args) throws IOException, InterruptedException{

        ServerFacade facade = new ServerFacade(8080);
        LoggedOutClient loggedOut = new LoggedOutClient(facade);
        LoggedInClient loggedIn = new LoggedInClient(facade);
        PlayingClient playing = null;
        String authToken = null;

        try (Scanner scanner = new Scanner(System.in)){
            while (true) {
                if (authToken == null) {
                    System.out.println("\n[Logged OUT] > ");
                } else if (playing != null){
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
                    if (authToken == null) {
                        switch (command) {
                            case "help" -> loggedOut.printHelp();
                            case "register" -> authToken = loggedOut.register(parts);
                            case "login" -> authToken = loggedOut.login(parts);
                            default -> System.out.println("Please enter a valid command.");
                        }

                    } else if (playing != null) {
                        switch (command) {
                            case "help" -> playing.printHelp();
                            case "redraw" -> playing.redraw();
                            case "leave" ->  {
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
                            default -> System.out.println("Enter a Valid Command");
                        }
                    } else {
                        switch (command) {
                            case "help" -> loggedIn.printHelp();
                            case "logout" -> authToken = loggedIn.logout(authToken);
                            case "create" -> loggedIn.createGame(parts, authToken);
                            case "list" -> loggedIn.listGames(authToken);
                            case "join" -> playing = loggedIn.joinGame(parts, authToken);
                            case "observe" -> playing = loggedIn.observe(parts, authToken);
                            default -> System.out.println("Please enter a valid command.");
                        }

                }
                } catch (IOException | RuntimeException e) {
                    System.out.print(e.getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}

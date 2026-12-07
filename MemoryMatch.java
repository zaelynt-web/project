import javax.swing.BorderFactory; // Creates borders and spacing around Swing components.
import javax.swing.JButton; // Provides clickable buttons for the cards and restart action.
import javax.swing.JFrame; // Provides the application window.
import javax.swing.JLabel; // Displays the title, move count, and game messages.
import javax.swing.JPanel; // Groups components into sections of the window.
import javax.swing.SwingConstants; // Supplies alignment constants for labels.
import javax.swing.SwingUtilities; // Starts UI work safely on Swing's event thread.
import javax.swing.Timer; // Schedules a short delay before hiding unmatched cards.
import java.awt.BorderLayout; // Arranges the title, board, and footer in the window.
import java.awt.Color; // Defines colors used by the interface.
import java.awt.Font; // Defines text fonts and sizes.
import java.awt.GridLayout; // Arranges cards and footer items into grids.
import java.util.ArrayList; // Holds the card values while building a deck.
import java.util.Collections; // Shuffles the deck randomly.
import java.util.List; // Provides the deck's list interface.

/** A simple, clickable card matching game with explanations throughout. */ // Describes the class for readers and documentation tools.
public class MemoryMatch { // Defines the main game class.
    private static final int SIZE = 4; // Sets the board width and height to four cards.
    private static final int CARD_COUNT = SIZE * SIZE; // Calculates the total number of cards (16).
    private static final Color BACKGROUND = new Color(25, 35, 55); // Sets the dark window background color.
    private static final Color CARD_BACK = new Color(66, 105, 160); // Sets the color shown on hidden cards.
    private static final Color CARD_MATCHED = new Color(68, 145, 105); // Sets the color shown on matched cards.

    private final JFrame window = new JFrame(" Match 2"); // Creates the game window and its title.
    private final JButton[] cardButtons = new JButton[CARD_COUNT]; // Stores the 16 clickable card buttons.
    private final char[] cards = new char[CARD_COUNT]; // Stores the value (A to H) behind each card.
    private final boolean[] matched = new boolean[CARD_COUNT]; // Tracks which cards have already been matched.
    private final JLabel movesLabel = new JLabel("Moves: 0", SwingConstants.CENTER); // Shows the number of turns.
    private final JLabel messageLabel = new JLabel("Find all 8 matching pairs!", SwingConstants.CENTER); // Shows instructions and game feedback.
    private int firstCard = -1; // Stores the first selected card index, or -1 if none is selected.
    private int moves = 0; // Counts attempts to match two cards.
    private int pairsFound = 0; // Counts the number of pairs successfully matched.
    private boolean waitingForHide = false; // Blocks clicks while unmatched cards are briefly visible.
    private Timer hideTimer; // Keeps the timer so a restart can cancel its pending action.

    public static void main(String[] args) { // Java starts running the application here.
        SwingUtilities.invokeLater(() -> new MemoryMatch().showWindow()); // Builds and displays the interface on Swing's UI thread.
    } // Ends the main method.

    private void showWindow() { // Creates and lays out all parts of the game window.
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Ends the program when the window is closed.
        window.setSize(520, 620); // Sets the starting window dimensions in pixels.
        window.setMinimumSize(new java.awt.Dimension(420, 500)); // Prevents shrinking the window too small.
        window.setLocationRelativeTo(null); // Centers the window on the screen.
        window.getContentPane().setBackground(BACKGROUND); // Applies the background color to the window.
        window.setLayout(new BorderLayout(12, 12)); // Places sections with 12-pixel gaps between them.

        JLabel title = new JLabel("Match 2", SwingConstants.CENTER); // Creates a centered game heading.
        title.setFont(new Font("SansSerif", Font.BOLD, 28)); // Makes the heading large and bold.
        title.setForeground(Color.WHITE); // Colors the heading white.
        title.setBorder(BorderFactory.createEmptyBorder(22, 10, 4, 10)); // Adds padding around the heading.
        window.add(title, BorderLayout.NORTH); // Places the heading at the top of the window.

        JPanel board = new JPanel(new GridLayout(SIZE, SIZE, 10, 10)); // Creates a four-by-four card grid with gaps.
        board.setBackground(BACKGROUND); // Matches the board panel to the window background.
        board.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20)); // Adds space around the card grid.
        for (int i = 0; i < CARD_COUNT; i++) { // Repeats once for each of the 16 cards.
            final int cardIndex = i; // Saves this card's index for its click handler.
            JButton button = new JButton("?"); // Creates a hidden card displaying a question mark.
            button.setFont(new Font("SansSerif", Font.BOLD, 30)); // Makes card symbols large and bold.
            button.setForeground(Color.WHITE); // Makes the hidden-card symbol white.
            button.setBackground(CARD_BACK); // Gives the hidden card its blue back color.
            button.setFocusPainted(false); // Removes the extra focus outline after a click.
            button.setBorder(BorderFactory.createLineBorder(new Color(130, 165, 210), 2)); // Adds a light border around the card.
            button.addActionListener(event -> revealCard(cardIndex)); // Reveals this card when the player clicks it.
            cardButtons[i] = button; // Saves the button so game logic can update it later.
            board.add(button); // Adds the button to the visible card grid.
        } // Ends the loop that builds the card buttons.
        window.add(board, BorderLayout.CENTER); // Places the card grid in the center of the window.

        JPanel footer = new JPanel(new GridLayout(3, 1, 4, 4)); // Creates a vertical area for status and restart controls.
        footer.setBackground(BACKGROUND); // Matches the footer panel to the window background.
        movesLabel.setForeground(Color.WHITE); // Makes the move count easy to read.
        movesLabel.setFont(new Font("SansSerif", Font.BOLD, 18)); // Makes the move count larger and bold.
        messageLabel.setForeground(new Color(205, 216, 235)); // Gives status messages a soft light color.
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 15)); // Sets the status message text size.
        JButton restartButton = new JButton("New Game"); // Creates a button for starting over.
        restartButton.setFont(new Font("SansSerif", Font.BOLD, 15)); // Makes the restart button text bold.
        restartButton.addActionListener(event -> newGame()); // Starts a fresh shuffled game when clicked.
        footer.add(movesLabel); // Adds the move counter to the footer.
        footer.add(messageLabel); // Adds the status message to the footer.
        footer.add(restartButton); // Adds the restart button to the footer.
        footer.setBorder(BorderFactory.createEmptyBorder(0, 20, 18, 20)); // Adds space around the footer contents.
        window.add(footer, BorderLayout.SOUTH); // Places the footer at the bottom of the window.

        newGame(); // Shuffles and initializes cards before showing the window.
        window.setVisible(true); // Makes the completed game window visible.
    } // Ends the window setup method.

    private void newGame() { // Resets the board, counters, and messages for a new round.
        if (hideTimer != null && hideTimer.isRunning()) { // Checks whether a previous mismatch is waiting to hide.
            hideTimer.stop(); // Cancels the previous round's pending hide action.
        } // Ends the timer check.
        List<Character> deck = new ArrayList<>(); // Creates an empty list to build the card deck.
        for (char value = 'A'; value < 'A' + CARD_COUNT / 2; value++) { // Generates one letter for each of eight pairs.
            deck.add(value); // Adds the first copy of this letter to the deck.
            deck.add(value); // Adds the matching copy of this letter to the deck.
        } // Ends the loop that creates all pairs.
        Collections.shuffle(deck); // Randomizes the order of all cards.
        for (int i = 0; i < CARD_COUNT; i++) { // Copies each shuffled value into the game board.
            cards[i] = deck.get(i); // Assigns the card's hidden letter.
            matched[i] = false; // Marks this card as not yet matched.
            cardButtons[i].setText("?"); // Hides the card's letter behind a question mark.
            cardButtons[i].setEnabled(true); // Makes the card clickable again.
            cardButtons[i].setBackground(CARD_BACK); // Restores the hidden-card color.
        } // Ends the loop that resets every card button.
        firstCard = -1; // Clears the selection so the next click starts a pair.
        moves = 0; // Resets the move counter.
        pairsFound = 0; // Resets the number of found pairs.
        waitingForHide = false; // Allows card clicks again.
        movesLabel.setText("Moves: 0"); // Updates the displayed move count.
        messageLabel.setText("Find all 8 matching pairs!"); // Restores the starting instruction.
    } // Ends the new game method.

    private void revealCard(int index) { // Handles a player clicking one card.
        if (waitingForHide || matched[index] || index == firstCard) { // Rejects clicks during a delay, on a match, or on the same card.
            return; // Leaves the board unchanged for an invalid click.
        } // Ends the invalid-click check.

        cardButtons[index].setText(String.valueOf(cards[index])); // Shows the selected card's hidden letter.
        cardButtons[index].setBackground(new Color(235, 239, 247)); // Gives the revealed card a pale background.
        cardButtons[index].setForeground(new Color(35, 48, 70)); // Changes the letter to dark text for contrast.

        if (firstCard == -1) { // Checks whether this is the first card in the current turn.
            firstCard = index; // Remembers the first selected card.
            return; // Waits for the player to select a second card.
        } // Ends the first-card check.

        moves++; // Counts the completed two-card attempt as one move.
        movesLabel.setText("Moves: " + moves); // Updates the move counter shown on screen.
        if (cards[firstCard] == cards[index]) { // Checks if both selected cards have the same letter.
            matched[firstCard] = true; // Marks the first card as permanently matched.
            matched[index] = true; // Marks the second card as permanently matched.
            cardButtons[firstCard].setBackground(CARD_MATCHED); // Colors the first matched card green.
            cardButtons[index].setBackground(CARD_MATCHED); // Colors the second matched card green.
            cardButtons[firstCard].setForeground(Color.WHITE); // Makes the first matched letter white.
            cardButtons[index].setForeground(Color.WHITE); // Makes the second matched letter white.
            pairsFound++; // Adds one to the number of pairs found.
            firstCard = -1; // Clears the selection for the next turn.
            if (pairsFound == CARD_COUNT / 2) { // Checks whether all eight pairs have been found.
                messageLabel.setText("You got every pair in " + moves + " moves. You win!"); // Displays the win message and final move count.
            } else { // Runs when some pairs are still hidden.
                messageLabel.setText("Match! Keep going."); // Confirms the match and prompts the player to continue.
            } // Ends the win-message decision.
        } else { // Runs when the two selected cards do not match.
            waitingForHide = true; // Temporarily blocks more clicks until both cards are hidden.
            messageLabel.setText("No match — try again!"); // Tells the player the cards did not match.
            int previous = firstCard; // Saves the first card index for the delayed action.
            hideTimer = new Timer(850, event -> { // Creates a one-shot timer with an 850-millisecond delay.
                cardButtons[previous].setText("?"); // Hides the first unmatched card again.
                cardButtons[index].setText("?"); // Hides the second unmatched card again.
                cardButtons[previous].setBackground(CARD_BACK); // Restores the first card's blue back.
                cardButtons[index].setBackground(CARD_BACK); // Restores the second card's blue back.
                cardButtons[previous].setForeground(Color.WHITE); // Restores white text styling on the first card.
                cardButtons[index].setForeground(Color.WHITE); // Restores white text styling on the second card.
                firstCard = -1; // Clears the selection so a new turn can begin.
                waitingForHide = false; // Allows the player to click cards again.
                messageLabel.setText("Find all 8 matching pairs!"); // Restores the normal instruction message.
            }); // Ends the timer's delayed action.
            hideTimer.setRepeats(false); // Ensures the timer runs only once.
            hideTimer.start(); // Starts the delay before hiding the unmatched cards.
        } // Ends the match-versus-mismatch decision.
    } // Ends the card click handler.
} // Ends the MemoryMatch class.

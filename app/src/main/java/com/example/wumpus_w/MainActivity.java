package com.example.wumpus_w;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Comparator;
import java.util.stream.Collectors;

public class MainActivity extends AppCompatActivity {
    private static final int GRID_SIZE = 4;
    private Button[][] buttons = new Button[GRID_SIZE][GRID_SIZE];
    private GameBoard gameBoard; // Certifique-se de que esta classe existe e está correta
    private int playerRow = 0, playerCol = 0;
    private int direction = 0; // 0=Norte, 1=Leste, 2=Sul, 3=Oeste
    private TextView statusText;
    private TextView scoreText;
    private int score = 0;
    private boolean gameOver = false;
    private boolean hasGold = false;
    private int arrows = 1; // Número de flechas disponíveis
    // Controles WASD e Ação
    private Button buttonW, buttonA, buttonS, buttonD;
    private Button shootButton, grabButton, buttonR;
    // Emojis
    private static final String EMOJI_WUMPUS = "👹";
    private static final String EMOJI_PIT = "⚫";
    private static final String EMOJI_GOLD = "✨";
    private static final String EMOJI_PLAYER_N = "⬆️"; // Norte
    private static final String EMOJI_PLAYER_E = "➡️"; // Leste
    private static final String EMOJI_PLAYER_S = "⬇️"; // Sul
    private static final String EMOJI_PLAYER_W = "⬅️"; // Oeste
    private static final String EMOJI_VISITED = "✅";
    private static final String EMOJI_UNKNOWN = "?";
    private static final String EMOJI_STENCH = "🤢";
    private static final String EMOJI_BREEZE = "💨";
    private static final String EMOJI_GLITTER = "🌟";
    private static final String EMOJI_DEAD_WUMPUS = "💀";
    // IA / Modo Automático
    private Button aiPlayButton;
    private Handler aiHandler = new Handler();
    private boolean isAiPlaying = false;
    private boolean wasAiPlayingBeforeGameOver = false;
    private static final long AI_MOVE_DELAY = 800;
    private static final long GAME_OVER_DIALOG_DELAY = 2500;
    // Referência para o diálogo de fim de jogo
    private AlertDialog gameOverDialog;
    // --- IA Knowledge Base ---
    // Estados que a IA conhece sobre cada sala
    public static final int AI_STATE_UNKNOWN = 0; // Nunca visitada, sem pistas diretas
    public static final int AI_STATE_VISITED_EMPTY = 1; // Visitada, sem pistas
    public static final int AI_STATE_VISITED_STENCH = 2; // Visitada, com cheiro
    public static final int AI_STATE_VISITED_BREEZE = 3; // Visitada, com brisa
    public static final int AI_STATE_VISITED_GLITTER = 4; // Visitada, com brilho
    public static final int AI_STATE_VISITED_STENCH_BREEZE = 5; // Visitada, com cheiro e brisa
    public static final int AI_STATE_SAFE = 6; // Deduzida como segura (sem Wumpus/Pit)
    public static final int AI_STATE_POTENTIAL_WUMPUS = 7; // Pode ter Wumpus (adj. a cheiro)
    public static final int AI_STATE_POTENTIAL_PIT = 8; // Pode ter Poço (adj. a brisa)
    public static final int AI_STATE_KNOWN_WUMPUS = 9; // Deduzida como Wumpus
    public static final int AI_STATE_KNOWN_PIT = 10; // Deduzida como Poço
    public static final int AI_STATE_KNOWN_GOLD = 11; // Deduzida como Ouro
    private int[][] aiKnowledge = new int[GRID_SIZE][GRID_SIZE];
    private boolean[][] aiVisited = new boolean[GRID_SIZE][GRID_SIZE];
    // ---------------------------
    // Algoritmo Genético
    private GeneticAlgorithm geneticAlgorithm;
    private GeneticAgent currentAgent;
    private boolean isGeneticMode = false;
    private Button geneticButton;
    private TextView geneticInfoText;
    private int gamesInGeneration = 0;
    private static final int GAMES_PER_GENERATION = 10; // Número de jogos por geração

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initializeViews();
        // Initialize the first game with a new board
        initializeGameWithNewBoard();
    }

    private void initializeViews() {
        GridLayout gridLayout = findViewById(R.id.gridLayout);
        statusText = findViewById(R.id.statusText);
        scoreText = findViewById(R.id.scoreText);
        Button newGameButton = findViewById(R.id.newGameButton);
        aiPlayButton = findViewById(R.id.aiPlayButton);
        // Inicializar botões WASD e Ação
        buttonW = findViewById(R.id.buttonW);
        buttonA = findViewById(R.id.buttonA);
        buttonS = findViewById(R.id.buttonS);
        buttonD = findViewById(R.id.buttonD);
        shootButton = findViewById(R.id.shootButton);
        grabButton = findViewById(R.id.grabButton);
        buttonR = findViewById(R.id.buttonR); // Inicializa buttonR
        // Configurar listeners dos botões WASD
        buttonW.setOnClickListener(v -> movePlayerWASD(-1, 0, 0)); // Cima (Norte)
        buttonA.setOnClickListener(v -> movePlayerWASD(0, -1, 3)); // Esquerda (Oeste)
        buttonS.setOnClickListener(v -> movePlayerWASD(1, 0, 2)); // Baixo (Sul)
        buttonD.setOnClickListener(v -> movePlayerWASD(0, 1, 1)); // Direita (Leste)
        // Configurar listeners dos botões de ação e rotação (Q ATIRA, E CATA, R ROTACIONA)
        shootButton.setOnClickListener(v -> shootArrow());
        grabButton.setOnClickListener(v -> grabGold());
        buttonR.setOnClickListener(v -> rotatePlayer());

        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                buttons[i][j] = new Button(this);
                buttons[i][j].setLayoutParams(new GridLayout.LayoutParams());
                buttons[i][j].setText(EMOJI_UNKNOWN);
                buttons[i][j].setTextSize(16);
                // --- MUDANÇA AQUI: Reduzir o tamanho mínimo dos botões ---
                buttons[i][j].setMinWidth(80); // Reduzido de 120
                buttons[i][j].setMinHeight(80); // Reduzido de 120
                // -------------------------------------------------------
                buttons[i][j].setEnabled(false); // Desabilitar cliques no grid
                gridLayout.addView(buttons[i][j]);
            }
        }
        // New Game button now always starts a new game with a new board
        newGameButton.setOnClickListener(v -> {
            if (isGeneticMode) {
                toggleGeneticMode(); // Stop genetic mode first
            }
            if (isAiPlaying && !isGeneticMode) { // Ensure it's the original AI
                toggleAiPlay(); // Stop original AI if running
            }
            initializeGameWithNewBoard();
        });

        aiPlayButton = findViewById(R.id.aiPlayButton);
        if (aiPlayButton != null) {
            aiPlayButton.setOnClickListener(v -> toggleAiPlay());
            aiPlayButton.setText("Modo Automático");
        }


        geneticButton = findViewById(R.id.geneticButton);
        geneticInfoText = findViewById(R.id.geneticInfoText);

        if (geneticButton != null) {
            geneticButton.setOnClickListener(v -> toggleGeneticMode());
            geneticButton.setText("Modo Genético");
        }

        // Inicializa o algoritmo genético
        geneticAlgorithm = new GeneticAlgorithm();
        currentAgent = geneticAlgorithm.getBestAgent(); // Get the initial best agent
        updateGeneticInfo(); // Display initial genetic info
    }

    // Method to initialize a completely new game with a new board
    private void initializeGameWithNewBoard() {
        gameBoard = new GameBoard(); // Create a new instance of the board
        resetGameState(); // Reset player state and UI for the new board
    }

    // Method to reset the game state for the current board
    private void resetGameState() {
        playerRow = 0;
        playerCol = 0;
        direction = 0; // Start facing North
        score = 0;
        gameOver = false;
        hasGold = false;
        arrows = 1; // 1 arrow per game
        updateArrowsDisplay();

        // Reset AI knowledge and visited status
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                // Only reset UI if not in genetic mode, otherwise AI knowledge dictates display
                // When resetting state within a genetic generation, we don't reveal the board.
                // When starting a new generation or manual/original AI game, initializeGameWithNewBoard calls this,
                // and the UI should be reset to unknown.
                if (!isGeneticMode || gamesInGeneration == 0) { // Reset UI if starting a new generation or not in genetic mode
                    buttons[i][j].setText(EMOJI_UNKNOWN);
                    buttons[i][j].setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                }
                aiKnowledge[i][j] = AI_STATE_UNKNOWN;
                aiVisited[i][j] = false;
            }
        }

        // Set player starting position visuals
        buttons[0][0].setText(getPlayerEmoji()); // Show player as arrow
        buttons[0][0].setBackgroundColor(getResources().getColor(android.R.color.holo_green_light));

        // Mark starting room as visited and update AI knowledge for it
        gameBoard.visit(0, 0);
        aiVisited[0][0] = true; // AI knows it visited (0,0)
        updateAIKnowledgeFromCurrentRoomClues(); // Process initial clues

        // Update AI knowledge based on initial state
        updateAIKnowledge();

        // Update UI based on the initial state and AI knowledge
        updateStatus();

        // If in AI mode (either original or genetic), start the first move
        if (isAiPlaying && !gameOver) {
            aiHandler.postDelayed(aiMoveRunnable, AI_MOVE_DELAY); // Schedule the first move
        }
    }


    private void toggleGeneticMode() {
        if (gameOver) return;

        // Stop original AI if it's running
        if (isAiPlaying && !isGeneticMode) {
            toggleAiPlay();
        }

        isGeneticMode = !isGeneticMode;

        if (isGeneticMode) {
            if (geneticButton != null) geneticButton.setText("Parar Genético");
            if (aiPlayButton != null) aiPlayButton.setEnabled(false); // Disable original AI button
            isAiPlaying = true; // Activate AI control
            // When starting genetic mode, reset for the first game of the first generation
            gamesInGeneration = 0;
            // Start the first game of the genetic training on a new board
            initializeGameWithNewBoard();
            currentAgent = geneticAlgorithm.getBestAgent(); // Get the best agent (initially random)
            updateGeneticInfo();
            // The first move is scheduled in initializeGameWithNewBoard -> resetGameState
        } else {
            // When stopping genetic mode
            if (geneticButton != null) geneticButton.setText("Modo Genético");
            if (aiPlayButton != null) aiPlayButton.setEnabled(true); // Enable original AI button
            isAiPlaying = false; // Deactivate AI control
            aiHandler.removeCallbacks(aiMoveRunnable); // Stop AI moves
            // Reset game state and get a new board for manual play
            initializeGameWithNewBoard();
            updateGeneticInfo(); // Reset genetic info display
        }
    }

    private void updateGeneticInfo() {
        if (geneticInfoText != null) {
            if (isGeneticMode) {
                String info = String.format("Geração: %d | Fitness Médio: %.1f | Melhor: %.1f | Jogos: %d/%d",
                        geneticAlgorithm.getGeneration(),
                        geneticAlgorithm.getAverageFitness(),
                        geneticAlgorithm.getBestFitness(),
                        gamesInGeneration,
                        GAMES_PER_GENERATION);
                geneticInfoText.setText(info);
            } else {
                geneticInfoText.setText("Algoritmo Genético: Inativo");
            }
        }
    }

    private void movePlayerWASD(int deltaRow, int deltaCol, int newDirection) {
        if (!isAiPlaying && !gameOver) {
            direction = newDirection; // Atualiza a direção ao mover
            int newRow = playerRow + deltaRow;
            int newCol = playerCol + deltaCol;
            movePlayer(newRow, newCol);
        }
    }

    // Method to move the player and update game state
    private void movePlayer(int newRow, int newCol) {
        // Check if the move is valid (within bounds)
        if (gameOver || !isValidPosition(newRow, newCol)) {
            return;
        }

        // Check if the new position is adjacent to the current position
        // This ensures WASD moves only to adjacent rooms in manual mode
        // The AI logic in originalAiMove or geneticAiMove handles pathfinding/target selection
        if (!isAiPlaying && Math.abs(newRow - playerRow) + Math.abs(newCol - playerCol) != 1) {
            // If not adjacent (e.g., clicking on the grid, which is disabled now), don't move
            return;
        }

        // Clear the old player position visual BEFORE moving
        // Keep the visited emoji if the room has been visited
        buttons[playerRow][playerCol].setText(gameBoard.isVisited(playerRow, playerCol) ? EMOJI_VISITED : EMOJI_UNKNOWN);
        buttons[playerRow][playerCol].setBackgroundColor(getResources().getColor(android.R.color.darker_gray));


        // Move the player to the new position
        playerRow = newRow;
        playerCol = newCol;
        gameBoard.visit(playerRow, playerCol); // Mark the new room as visited on the real board
        aiVisited[playerRow][playerCol] = true; // AI knows it visited this room
        score -= 1; // Movement cost

        // Update the visualization of the new player position
        buttons[playerRow][playerCol].setText(getPlayerEmoji()); // Show the player as arrow in the new position
        buttons[playerRow][playerCol].setBackgroundColor(getResources().getColor(android.R.color.holo_green_light));

        // Check the content of the new room (may call gameOver)
        checkCurrentRoom();

        // If the AI just entered the gold room, grab it immediately
        // This check must come AFTER checkCurrentRoom, as checkCurrentRoom might end the game
        // if the room is Wumpus or Pit.
        // Note: In Genetic mode, the grab action is chosen by the agent, so this check is less critical here,
        // but it doesn't hurt to have it as a fallback or for the original AI.
        if (isAiPlaying && !gameOver && gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD && !hasGold) {
            // If in Original AI mode, grab here.
            if (!isGeneticMode) {
                grabGold();
            }
            // In Genetic mode, the agent should choose the grab action explicitly.
        }


        // If in AI mode, update AI knowledge after the move and room check
        // Ensure the game hasn't ended before updating AI knowledge for the next turn.
        if (isAiPlaying && !gameOver) {
            updateAIKnowledgeFromCurrentRoomClues(); // Process clues from the current room
            updateAIKnowledge(); // Make general deductions
            // Note: The next AI move is scheduled by the aiMoveRunnable, which calls aiMove(),
            // and then geneticAiMove/originalAiMove handles the scheduling logic.
        }

        // Always update the statusText after a move, displaying clues or position
        updateStatus();
    }


    // Method to rotatethe player
    private void rotatePlayer() {
        if (gameOver || isAiPlaying) {
            return;
        }
        // Rotate 90 degrees clockwise (North -> East -> South -> West -> North)
        direction = (direction + 1) % 4;
        // Update the visualization of the player in the current room
        buttons[playerRow][playerCol].setText(getPlayerEmoji());
        // Update the status to show the new direction
        updateStatus(); // Call updateStatus to update position/direction in statusText
    }

    private String getPlayerEmoji() {
        switch (direction) {
            case 0:
                return EMOJI_PLAYER_N;
            case 1:
                return EMOJI_PLAYER_E;
            case 2:
                return EMOJI_PLAYER_S;
            case 3:
                return EMOJI_PLAYER_W;
            default:
                return EMOJI_PLAYER_N;
        }
    }

    private void shootArrow() {
        // Allow shooting only if game is not over and player is not AI (or is Genetic AI deciding to shoot)
        if (gameOver || (isAiPlaying && !isGeneticMode && !isOriginalAiShooting()) || arrows <= 0) {
            // Added a check for original AI shooting flag if needed, but genetic AI calls shootArrow directly.
            // The main check `isAiPlaying && !isGeneticMode` prevents manual shooting if original AI is on.
            // Genetic AI bypasses this check when it calls shootArrow via executeAction.
            if (arrows <= 0 && !isAiPlaying) { // Show toast only for manual player
                Toast.makeText(this, "Você não tem mais flechas!", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        arrows--;
        updateArrowsDisplay();
        int deltaRow = 0, deltaCol = 0;
        switch (direction) {
            case 0:
                deltaRow = -1;
                break; // Norte
            case 1:
                deltaCol = 1;
                break; // Leste
            case 2:
                deltaRow = 1;
                break; // Sul
            case 3:
                deltaCol = -1;
                break; // Oeste
        }
        // The arrow travels through multiple rooms in the current direction
        int currentRow = playerRow;
        int currentCol = playerCol;
        boolean hitSomething = false;
        boolean wumpusKilled = false; // This variable is set but not used later. Can be removed or used for specific logic.

        // Move the arrow one room at a time until it goes off the map or hits something
        while (true) {
            currentRow += deltaRow;
            currentCol += deltaCol;
            // Check if it went off the map
            if (currentRow < 0 || currentRow >= GRID_SIZE ||
                    currentCol < 0 || currentCol >= GRID_SIZE) {
                break; // Arrow went off the map
            }
            // Check if it hit the Wumpus in the current room
            if (gameBoard.getRoom(currentRow, currentCol) == GameBoard.WUMPUS) {
                gameBoard.setRoom(currentRow, currentCol, GameBoard.EMPTY); // Remove Wumpus

                // Update AI knowledge: Wumpus is dead
                aiKnowledge[currentRow][currentCol] = AI_STATE_VISITED_EMPTY;
                // Remove any POTENTIAL/KNOWN WUMPUS markings in adjacent rooms
                int[][] adjDirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                for (int[] adjDir : adjDirs) {
                    int ar = currentRow + adjDir[0];
                    int ac = currentCol + adjDir[1];
                    if (ar >= 0 && ar < GRID_SIZE && ac >= 0 && ac < GRID_SIZE) {
                        if (aiKnowledge[ar][ac] == AI_STATE_POTENTIAL_WUMPUS || aiKnowledge[ar][ac] == AI_STATE_KNOWN_WUMPUS) {
                            // Re-evaluate or set to unknown, depending on other clues in that adjacent room
                            // For simplicity, let's set to UNKNOWN for now. A more complex AI would re-deduce.
                            aiKnowledge[ar][ac] = AI_STATE_UNKNOWN;
                        }
                    }
                }
                // ------------------------------------------

                // Update the visualization of the room where the Wumpus was
                // Check if the room was already visited to keep the ✅ if so
                buttons[currentRow][currentCol].setText(gameBoard.isVisited(currentRow, currentCol) ? EMOJI_VISITED : EMOJI_DEAD_WUMPUS);
                buttons[currentRow][currentCol].setBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                score += 100;
                Toast.makeText(this, "Você matou o Wumpus! +100 pontos", Toast.LENGTH_LONG).show();
                hitSomething = true;
                wumpusKilled = true;

                break; // Hit the Wumpus, stop the arrow
            }
            // If the arrow didn't hit the Wumpus in this room, it continues to the next.
            // No need to check for gold or pit, the arrow only interacts with the Wumpus.
        }
        if (!hitSomething && !isAiPlaying) { // Show toast only for manual player
            Toast.makeText(this, "A flecha não acertou nada.", Toast.LENGTH_SHORT).show();
        }
        score -= 10; // Cost to shoot
        updateStatus();
    }

    private void grabGold() {
        if (gameOver) return; // Allow AI to grab gold

        if (gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD) {
            hasGold = true;
            gameBoard.setRoom(playerRow, playerCol, GameBoard.EMPTY); // Remove the gold

            // Update AI knowledge: Gold is gone from this room
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_EMPTY;
            // Remove any KNOWN_GOLD marking in other rooms (though there should only be one)
            for (int i = 0; i < GRID_SIZE; i++) {
                for (int j = 0; j < GRID_SIZE; j++) {
                    if (aiKnowledge[i][j] == AI_STATE_KNOWN_GOLD && (i != playerRow || j != playerCol)) {
                        aiKnowledge[i][j] = AI_STATE_UNKNOWN;
                    }
                }
            }
            // ----------------------------------------

            // Update the visualization of the room where the gold was
            buttons[playerRow][playerCol].setText(getPlayerEmoji()); // Show the player again
            buttons[playerRow][playerCol].setBackgroundColor(getResources().getColor(android.R.color.holo_green_light)); // Player color
            score += 1000;
            Toast.makeText(this, "Você pegou o ouro! +1000 pontos", Toast.LENGTH_LONG).show();

            // Check if back at the start to win
            if (hasGold && playerRow == 0 && playerCol == 0) { // Also check hasGold in the win condition
                gameOver("Você escapou com o ouro! Vitória perfeita!", true);
            }
        } else {
            // This case should not happen for the AI if it only calls grabGold when it knows there's gold
            if (!isAiPlaying) { // Show toast only for manual player
                Toast.makeText(this, "Não há ouro aqui!", Toast.LENGTH_SHORT).show();
            }
        }
        updateStatus(); // Update status after grabbing gold
    }

    @SuppressLint("SetTextI18n")
    private void updateArrowsDisplay() {
        shootButton.setText("🏹 Atirar (" + arrows + ")");
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Intercept Enter/DPAD_CENTER when the game is over
        if (gameOver) {
            // If the game is over and Enter or DPAD_CENTER was pressed
            if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                // Check if the game over dialog is visible
                if (gameOverDialog != null && gameOverDialog.isShowing()) {
                    // Dismiss the dialog and start a new game
                    gameOverDialog.dismiss();
                    startNewGameAfterGameOver(); // This method now handles genetic cycle or new board
                    return true; // Consume the event so it's not processed again
                }
            }
            // For other keys when the game is over, or if the dialog is not visible,
            // let the system handle the event (e.g., close the activity with the Back key)
            return super.onKeyDown(keyCode, event);
        }
        // Existing logic for WASD, Q, E, R controls when the game is NOT over
        // Ensure manual controls are disabled if AI is playing
        if (!isAiPlaying) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_W:
                    movePlayerWASD(-1, 0, 0); // North
                    return true;
                case KeyEvent.KEYCODE_A:
                    movePlayerWASD(0, -1, 3); // West
                    return true;
                case KeyEvent.KEYCODE_S:
                    movePlayerWASD(1, 0, 2); // South
                    return true;
                case KeyEvent.KEYCODE_D:
                    movePlayerWASD(0, 1, 1); // East
                    return true;
                case KeyEvent.KEYCODE_Q: // Q SHOOT
                    shootArrow();
                    return true;
                case KeyEvent.KEYCODE_E: // E GRAB
                    grabGold();
                    return true;
                case KeyEvent.KEYCODE_R: // R ROTATE
                    rotatePlayer();
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    // Modified to return the string of clues
    private String getCluesString() {
        StringBuilder clues = new StringBuilder("Você sente: ");
        boolean hasClues = false;
        boolean hasStench = false;
        boolean hasBreeze = false;
        boolean hasGlitter = false;
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}; // North, South, West, East

        // Check for clues in adjacent rooms
        for (int[] dir : directions) {
            int r = playerRow + dir[0];
            int c = playerCol + dir[1];
            // Check if the adjacent room is within bounds
            if (r >= 0 && r < GRID_SIZE && c >= 0 && c < GRID_SIZE) {
                int adjacentRoom = gameBoard.getRoom(r, c);
                // Add clues based on adjacent room content
                if (adjacentRoom == GameBoard.WUMPUS) {
                    if (!hasStench) { // Avoid adding duplicate stench messages
                        clues.append(EMOJI_STENCH + " Um cheiro terrível. ");
                        hasClues = true;
                        hasStench = true;
                    }
                } else if (adjacentRoom == GameBoard.PIT) {
                    if (!hasBreeze) { // Avoid adding duplicate breeze messages
                        clues.append(EMOJI_BREEZE + " Uma brisa. ");
                        hasClues = true;
                        hasBreeze = true;
                    }
                }
            }
        }

        // Check for glitter in the current room
        if (gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD) {
            clues.append(EMOJI_GLITTER + " Um brilho dourado. ");
            hasClues = true;
            hasGlitter = true;
        }


        if (!hasClues) {
            return ""; // Return empty string if no clues
        } else {
            return clues.toString().trim(); // Return the clues string, trimmed
        }
    }


    // checkCurrentRoom now just checks the content of the room and calls gameOver if necessary
    private void checkCurrentRoom() {
        if (gameOver) return;
        int roomType = gameBoard.getRoom(playerRow, playerCol);
        switch (roomType) {
            case GameBoard.WUMPUS:
                // If the Wumpus is in the player's room, game over (unless it's already dead on the gameBoard)
                // The Wumpus is only removed from the board when shot.
                // So if the player enters a room with Wumpus (and it's not removed), they lose.
                gameOver("Você foi devorado pelo Wumpus! Fim de jogo.", false);
                break;
            case GameBoard.PIT:
                // If a pit is in the player's room, game over
                gameOver("Você caiu em um poço! Fim de jogo.", false);
                break;
            case GameBoard.GOLD:
                // The logic for grabbing gold is in grabGold() and is called by AI/GeneticAgent
                // Manual player uses the button
                break;
            case GameBoard.EMPTY:
                // Check win condition if has gold and is at the start
                if (hasGold && playerRow == 0 && playerCol == 0) {
                    gameOver("Você escapou com o ouro! Vitória perfeita!", true);
                }
                break;
        }
        // Clues are now obtained and displayed in updateStatus
    }

    // --- IA Logic: Update Knowledge from Current Room Clues ---
    private void updateAIKnowledgeFromCurrentRoomClues() {
        // This function processes the clues from the room that has just been visited (playerRow, playerCol)
        // Mark the current room as visited in AI knowledge
        aiVisited[playerRow][playerCol] = true;

        // Check the real clues in the current room
        boolean realStench = isAdjacentToReal(playerRow, playerCol, GameBoard.WUMPUS);
        boolean realBreeze = isAdjacentToReal(playerRow, playerCol, GameBoard.PIT);
        boolean realGlitter = gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD;

        // Update the state of the current room in AI knowledge
        if (realGlitter) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_KNOWN_GOLD; // Mark as known gold
        } else if (realStench && realBreeze) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_STENCH_BREEZE;
        } else if (realStench) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_STENCH;
        } else if (realBreeze) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_BREEZE;
        } else {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_EMPTY;
        }

        // For each adjacent room NOT VISITED:
        // - Update the state based on the clues from the current room.
        // - If the current room has NO stench AND NO breeze, the adjacent room is SAFE.
        // - If the current room HAS stench, the adjacent room might have Wumpus (mark POTENTIAL_WUMPUS, unless it's already KNOWN_PIT).
        // - If the current room HAS breeze, the adjacent room might have Pit (mark POTENTIAL_PIT, unless it's already KNOWN_WUMPUS).
        // This logic needs to be careful not to overwrite more certain knowledge (KNOWN) with potential.
        int[][] adjDirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] dir : adjDirs) {
            int r = playerRow + dir[0];
            int c = playerCol + dir[1];
            if (r >= 0 && r < GRID_SIZE && c >= 0 && c < GRID_SIZE && !aiVisited[r][c]) {
                int currentState = aiKnowledge[r][c];
                // If the adjacent room is already known as Wumpus or Pit, do not overwrite with potential
                if (currentState == AI_STATE_KNOWN_WUMPUS || currentState == AI_STATE_KNOWN_PIT) {
                    continue;
                }

                // If the current room has NO stench AND NO breeze, the adjacent room is SAFE
                if (!realStench && !realBreeze) {
                    aiKnowledge[r][c] = AI_STATE_SAFE;
                } else {
                    // If the current room HAS stench
                    if (realStench) {
                        // If the adjacent is UNKNOWN or POTENTIAL_PIT, mark as POTENTIAL_WUMPUS
                        if (currentState == AI_STATE_UNKNOWN || currentState == AI_STATE_POTENTIAL_PIT) {
                            aiKnowledge[r][c] = AI_STATE_POTENTIAL_WUMPUS;
                        }
                    }
                    // If the current room HAS breeze
                    if (realBreeze) {
                        // If the adjacent is UNKNOWN or POTENTIAL_WUMPUS, mark as POTENTIAL_PIT
                        if (currentState == AI_STATE_UNKNOWN || currentState == AI_STATE_POTENTIAL_WUMPUS) {
                            if (aiKnowledge[r][c] != AI_STATE_POTENTIAL_WUMPUS) {
                                aiKnowledge[r][c] = AI_STATE_POTENTIAL_PIT;
                            }
                        }
                    }
                }
            }
        }
    }

    // --- IA Logic: Update Knowledge (Deductions) ---
    private void updateAIKnowledge() {
        // This function focuses on deductions based on the known map.
        // Clues from the current room are processed in updateAIKnowledgeFromCurrentRoomClues().

        // Deduction: If a visited room has NO stench AND NO breeze, all adjacent UNVISITED rooms are SAFE.
        for (int r = 0; r < GRID_SIZE; r++) {
            for (int c = 0; c < GRID_SIZE; c++) {
                if (aiVisited[r][c]) {
                    // Check the real state of the room on the gameBoard to know if there were clues
                    boolean realStench = isAdjacentToReal(r, c, GameBoard.WUMPUS);
                    boolean realBreeze = isAdjacentToReal(r, c, GameBoard.PIT);
                    if (!realStench && !realBreeze) {
                        // Visited room is safe (no clues)
                        int[][] adjDirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                        for (int[] dir : adjDirs) {
                            int ar = r + dir[0];
                            int ac = c + dir[1];
                            if (ar >= 0 && ar < GRID_SIZE && ac >= 0 && ac < GRID_SIZE && !aiVisited[ar][ac]) {
                                // If the adjacent room hasn't been visited, and is not known as Wumpus/Pit, mark as SAFE
                                if (aiKnowledge[ar][ac] != AI_STATE_KNOWN_WUMPUS && aiKnowledge[ar][ac] != AI_STATE_KNOWN_PIT) {
                                    aiKnowledge[ar][ac] = AI_STATE_SAFE;
                                }
                            }
                        }
                    }
                }
            }
        }

        // Deduction: If a visited room HAS a clue (stench or breeze), and all adjacent rooms EXCEPT ONE are known as SAFE or VISITED WITHOUT that clue,
        // then the remaining room MUST have the source of the clue (Wumpus or Pit).
        for (int r = 0; r < GRID_SIZE; r++) {
            for (int c = 0; c < GRID_SIZE; c++) {
                if (aiVisited[r][c]) {
                    boolean realStench = isAdjacentToReal(r, c, GameBoard.WUMPUS);
                    boolean realBreeze = isAdjacentToReal(r, c, GameBoard.PIT);

                    if (realStench || realBreeze) {
                        int[][] adjDirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                        List<int[]> potentialWumpusCandidates = new ArrayList<>();
                        List<int[]> potentialPitCandidates = new ArrayList<>();

                        for (int[] dir : adjDirs) {
                            int ar = r + dir[0];
                            int ac = c + dir[1];

                            if (ar >= 0 && ar < GRID_SIZE && ac >= 0 && ac < GRID_SIZE) {
                                int state = aiKnowledge[ar][ac];

                                // For Stench deduction: consider rooms that are NOT KNOWN_PIT and are NOT SAFE/VISITED_EMPTY/VISITED_BREEZE
                                if (realStench) {
                                    if (state != AI_STATE_KNOWN_PIT && state != AI_STATE_SAFE && state != AI_STATE_VISITED_EMPTY && state != AI_STATE_VISITED_BREEZE) {
                                        potentialWumpusCandidates.add(new int[]{ar, ac});
                                    }
                                }

                                // For Breeze deduction: consider rooms that are NOT KNOWN_WUMPUS and are NOT SAFE/VISITED_EMPTY/VISITED_STENCH
                                if (realBreeze) {
                                    if (state != AI_STATE_KNOWN_WUMPUS && state != AI_STATE_SAFE && state != AI_STATE_VISITED_EMPTY && state != AI_STATE_VISITED_STENCH) {
                                        potentialPitCandidates.add(new int[]{ar, ac});
                                    }
                                }
                            }
                        }

                        // If there is stench and only one potential Wumpus location adjacent
                        if (realStench && potentialWumpusCandidates.size() == 1) {
                            int wr = potentialWumpusCandidates.get(0)[0];
                            int wc = potentialWumpusCandidates.get(0)[1];
                            // Deduce Wumpus if not already known as a Pit
                            if (aiKnowledge[wr][wc] != AI_STATE_KNOWN_PIT) {
                                aiKnowledge[wr][wc] = AI_STATE_KNOWN_WUMPUS;
                            }
                        }

                        // If there is breeze and only one potential Pit location adjacent
                        if (realBreeze && potentialPitCandidates.size() == 1) {
                            int pr = potentialPitCandidates.get(0)[0];
                            int pc = potentialPitCandidates.get(0)[1];
                            // Deduce Pit if not already known as a Wumpus
                            if (aiKnowledge[pr][pc] != AI_STATE_KNOWN_WUMPUS) {
                                aiKnowledge[pr][pc] = AI_STATE_KNOWN_PIT;
                            }
                        }
                    }
                }
            }
        }
    }


    // Helper for the AI to check the real board content (to get clues)
    private boolean isAdjacentToReal(int row, int col, int type) {
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] dir : directions) {
            int r = row + dir[0];
            int c = col + dir[1];
            if (r >= 0 && r < GRID_SIZE && c >= 0 && c < GRID_SIZE) {
                if (gameBoard.getRoom(r, c) == type) {
                    return true;
                }
            }
        }
        return false;
    }

    // Main AI decision method - delegates to genetic or original
    private void aiMove() {
        if (gameOver || !isAiPlaying) return;

        if (isGeneticMode) {
            geneticAiMove();
        } else {
            // Original AI logic
            originalAiMove();
        }
    }

    // Genetic Agent's decision logic
    private void geneticAiMove() {
        // Create current game state representation for the agent
        GameState currentState = new GameState(
                playerRow, playerCol, direction, hasGold, arrows,
                aiKnowledge, aiVisited, score,
                isAdjacentToReal(playerRow, playerCol, GameBoard.WUMPUS), // Pass real stench
                isAdjacentToReal(playerRow, playerCol, GameBoard.PIT) // Pass real breeze
        );

        // Generate all possible valid actions from the current state
        List<Action> possibleActions = generatePossibleActions(currentState);

        // Evaluate each possible action using the current genetic agent's genome
        Action bestAction = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (Action action : possibleActions) {
            double actionScore = currentAgent.evaluateAction(currentState, action);
            if (actionScore > bestScore) {
                bestScore = actionScore;
                bestAction = action;
            } else if (actionScore == bestScore) {
                // Tie-breaking: Could add a small random factor or prefer certain actions
                if (new Random().nextBoolean()) { // Simple random tie-breaker
                    bestAction = action;
                }
            }
        }

        // Execute the best action chosen by the agent
        if (bestAction != null) {
            executeAction(bestAction);
        } else {
            // This case should ideally not happen if possibleActions is populated correctly
            // and evaluateAction doesn't return all NEGATIVE_INFINITY for valid actions.
            // If it happens, the agent might be stuck or the genome is bad.
            statusText.setText("Agente Genético preso ou sem ações válidas.");
            toggleGeneticMode(); // Stop genetic mode if stuck
            return; // Stop the move sequence
        }

        // Schedule the next AI move if the game is not over and AI is still playing
        if (!gameOver && isAiPlaying) {
            aiHandler.postDelayed(aiMoveRunnable, AI_MOVE_DELAY);
        }
    }

    // Generates a list of possible actions from the current state
    private List<Action> generatePossibleActions(GameState state) {
        List<Action> actions = new ArrayList<>();

        // Action to grab gold (if gold is present and not yet grabbed)
        if (gameBoard.getRoom(state.playerRow, state.playerCol) == GameBoard.GOLD && !state.hasGold) {
            actions.add(Action.createGrabAction());
            // If gold is present, grabbing is usually the highest priority.
            // The genetic agent's evaluation function should reflect this with a high weight for TYPE_GRAB.
        }

        // Movement actions (North, South, East, West)
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        int[] dirValues = {0, 2, 3, 1}; // Corresponding direction values

        for (int i = 0; i < dirs.length; i++) {
            int newRow = state.playerRow + dirs[i][0];
            int newCol = state.playerCol + dirs[i][1];
            // Only add move action if it's a valid position within grid bounds
            if (isValidPosition(newRow, newCol)) {
                actions.add(Action.createMoveAction(dirs[i][0], dirs[i][1], dirValues[i]));
            }
        }

        // Action to shoot (if has arrow)
        // The agent will decide *when* to shoot based on its knowledge and the GENE_WUMPUS_HUNT weight
        if (state.arrows > 0) {
            // Add shoot action for the current direction the agent is facing
            actions.add(Action.createShootAction(state.direction));
            // Also add shoot actions for other directions? Depends on how the agent's knowledge is structured.
            // For simplicity, let's assume the agent decides to shoot in its current facing direction.
        }


        return actions;
    }

    // Executes a chosen action
    private void executeAction(Action action) {
        switch (action.type) {
            case Action.TYPE_MOVE:
                // Set the direction before moving
                direction = action.direction;
                movePlayer(playerRow + action.deltaRow, playerCol + action.deltaCol);
                break;
            case Action.TYPE_SHOOT:
                // Set the direction before shooting (if it wasn't already set by a move)
                // The genetic agent should ideally choose the direction to shoot as part of the action or based on knowledge.
                // Assuming the action includes the direction to shoot:
                direction = action.direction;
                shootArrow();
                break;
            case Action.TYPE_GRAB:
                grabGold();
                break;
        }
    }


    // --- Original IA Logic: Decision Making ---
    private void originalAiMove() {
        // 1. Priority: Grab gold if in the current room and doesn't have it yet (already handled in movePlayer)
        // If movePlayer calls grabGold and ends the game, aiMove doesn't continue.

        // 2. Priority: If has gold, try to go back to (0,0) using known safe path
        if (hasGold) {
            if (playerRow == 0 && playerCol == 0) {
                // Already at the start with gold, victory! (gameOver already called in grabGold)
                return; // Stop AI moves
            }
            // Find the next step on the path back to (0,0)
            // The path should only consider rooms the AI knows are NOT dangerous (not KNOWN_WUMPUS, KNOWN_PIT)
            List<int[]> path = findPath(playerRow, playerCol, 0, 0);
            if (path != null && path.size() > 1) {
                int[] nextStep = path.get(1); // The first element is the current position
                int nextRow = nextStep[0];
                int nextCol = nextStep[1];
                // Determine the direction for the next step
                if (nextRow < playerRow) direction = 0; // North
                else if (nextRow > playerRow) direction = 2; // South
                else if (nextCol > playerCol) direction = 1; // East
                else if (nextCol < playerCol) direction = 3; // West
                movePlayer(nextRow, nextCol);
                // Schedule the next AI move (handled by aiMoveRunnable)
                return; // End AI turn after moving
            }
            // If a safe path back is not found, the AI might be stuck or try to explore again.
            // Let the exploration logic below handle this if the path back fails.
        }

        // 3. Priority: Explore safe unvisited rooms or handle known dangers
        List<int[]> safeUnvisitedMoves = new ArrayList<>();
        List<int[]> safeVisitedMoves = new ArrayList<>(); // For backtrack
        List<int[]> potentialRiskyMoves = new ArrayList<>(); // Includes UNKNOWN, POTENTIAL_WUMPUS, POTENTIAL_PIT
        int[] knownWumpusLocation = null;
        // int[] knownGoldLocation = null; // Already handled in Priority 1 and 2, but keep here for clarity

        int[][] adjDirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}; // North, South, West, East
        int[] directionValues = {0, 2, 3, 1}; // Mapping to direction value (N, S, W, E)

        for (int i = 0; i < adjDirs.length; i++) {
            int[] dir = adjDirs[i];
            int r = playerRow + dir[0];
            int c = playerCol + dir[1];

            // Check if the adjacent room is a valid move (within bounds)
            if (isValidPosition(r, c)) {
                int state = aiKnowledge[r][c];

                if (state == AI_STATE_SAFE && !aiVisited[r][c]) {
                    safeUnvisitedMoves.add(new int[]{r, c, directionValues[i]}); // Safe and unvisited
                } else if (state == AI_STATE_SAFE || aiVisited[r][c]) { // Consider any visited room as safe to backtrack if not known danger
                    if (state != AI_STATE_KNOWN_WUMPUS && state != AI_STATE_KNOWN_PIT) {
                        safeVisitedMoves.add(new int[]{r, c, directionValues[i]}); // Safe and visited (backtrack)
                    }
                } else if (state == AI_STATE_KNOWN_WUMPUS) {
                    knownWumpusLocation = new int[]{r, c, directionValues[i]}; // Known Wumpus
                } else if (state != AI_STATE_KNOWN_PIT) {
                    // Consider other states (UNKNOWN, POTENTIAL) as potentially risky,
                    // except known pits.
                    potentialRiskyMoves.add(new int[]{r, c, directionValues[i]});
                }
            }
        }

        Random random = new Random();
        int[] nextMove = null;

        // Original AI decision based on priorities:
        if (!safeUnvisitedMoves.isEmpty()) {
            // Prioritize exploring safe unvisited rooms
            nextMove = safeUnvisitedMoves.get(random.nextInt(safeUnvisitedMoves.size()));
        } else if (knownWumpusLocation != null && arrows > 0) {
            // If Wumpus known and has arrow, shoot
            direction = knownWumpusLocation[2]; // Turn towards the Wumpus
            shootArrow(); // Shoot
            // Schedule the next AI move (handled by aiMoveRunnable)
            return; // End AI turn after shooting
        } else if (!safeVisitedMoves.isEmpty()) {
            // If no new safe rooms, backtrack to a random safe visited room
            nextMove = safeVisitedMoves.get(random.nextInt(safeVisitedMoves.size()));
        } else if (!potentialRiskyMoves.isEmpty()) {
            // If no safe moves, risk moving to a potential room
            nextMove = potentialRiskyMoves.get(random.nextInt(potentialRiskyMoves.size()));
        }

        // If nextMove is still null, the AI is stuck or has no viable options.
        // Execute the chosen move
        if (nextMove != null) {
            direction = nextMove[2]; // Update AI direction
            movePlayer(nextMove[0], nextMove[1]); // Move the player (AI)
            // Schedule the next AI move (handled by aiMoveRunnable)
        } else {
            // If no possible moves (AI stuck)
            statusText.setText("IA Automática está presa ou sem movimentos válidos.");
            toggleAiPlay(); // Stop automatic mode
        }
    }

    // Helper method to check if a position is within grid bounds
    private boolean isValidPosition(int row, int col) {
        return row >= 0 && row < GRID_SIZE && col >= 0 && col < GRID_SIZE;
    }


    // --- IA Logic: Pathfinding (BFS) ---
    // Finds a safe path (using AI's knowledge) from (startR, startC) to (endR, endC)
    private List<int[]> findPath(int startR, int startC, int endR, int endC) {
        Queue<List<int[]>> queue = new LinkedList<>();
        boolean[][] visited = new boolean[GRID_SIZE][GRID_SIZE];
        List<int[]> initialPath = new ArrayList<>();
        initialPath.add(new int[]{startR, startC});
        queue.add(initialPath);
        visited[startR][startC] = true;

        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        while (!queue.isEmpty()) {
            List<int[]> currentPath = queue.poll();
            int[] currentPos = currentPath.get(currentPath.size() - 1);
            int r = currentPos[0];
            int c = currentPos[1];

            if (r == endR && c == endC) {
                return currentPath; // Path found
            }

            for (int[] dir : dirs) {
                int nr = r + dir[0];
                int nc = c + dir[1];

                if (nr >= 0 && nr < GRID_SIZE && nc >= 0 && nc < GRID_SIZE && !visited[nr][nc]) {
                    int state = aiKnowledge[nr][nc];
                    // The AI only considers VISITED or known SAFE rooms for the path back
                    // Exclude KNOWN_WUMPUS and KNOWN_PIT from the safe path
                    if (state != AI_STATE_KNOWN_WUMPUS && state != AI_STATE_KNOWN_PIT) {
                        visited[nr][nc] = true;
                        List<int[]> newPath = new ArrayList<>(currentPath);
                        newPath.add(new int[]{nr, nc});
                        queue.add(newPath);
                    }
                }
            }
        }
        return null; // Path not found
    }
    // -----------------------------------

    // Handles game over logic
    private void gameOver(String message, boolean victory) {
        gameOver = true;

        // Update genetic agent fitness if in genetic mode
        if (isGeneticMode && currentAgent != null) {
            currentAgent.updateFitness(score, victory);
            gamesInGeneration++;

            // If a generation is complete, evolve
            if (gamesInGeneration >= GAMES_PER_GENERATION) {
                geneticAlgorithm.evolve();
                currentAgent = geneticAlgorithm.getBestAgent(); // Get the best agent of the new generation
                gamesInGeneration = 0; // Reset game count for the new generation
                updateGeneticInfo();
                // A new board will be created in startNewGameAfterGameOver()
            } else {
                // Update genetic info display after each game within a generation
                updateGeneticInfo();
                // The same board will be used for the next game in this generation
            }
        }

        wasAiPlayingBeforeGameOver = isAiPlaying; // Save AI state
        isAiPlaying = false; // Stop AI control temporarily
        aiHandler.removeCallbacksAndMessages(null); // Remove pending AI moves

        // Reveal all rooms (except the player's current room immediately)
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                // Reveal all except the player's current room
                if (i != playerRow || j != playerCol) {
                    revealRoomContent(i, j);
                }
                buttons[i][j].setEnabled(false); // Disable all grid buttons
            }
        }

        // Reveal the player's room after a small delay for visualization
        // This is useful if the player fell into a pit or was caught by the Wumpus
        // If they grabbed the gold, the room was already updated in grabGold()
        if (gameBoard.getRoom(playerRow, playerCol) != GameBoard.GOLD) {
            new Handler().postDelayed(() -> revealRoomContent(playerRow, playerCol), 500);
        }

        // Create the game over dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(victory ? "Vitória!" : "Derrota!")
                .setMessage(message + "\nPontuação: " + score)
                .setCancelable(false); // Prevent closing by clicking outside

        // Set the OK button listener ONLY if AI was NOT playing (manual mode)
        // In AI mode, the dialog closes automatically
        if (!wasAiPlayingBeforeGameOver) {
            builder.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    // Dismiss the dialog explicitly
                    dialog.dismiss();
                    startNewGameAfterGameOver(); // Start new game after clicking OK (Manual Mode)
                }
            });
        }

        // Store the dialog reference before showing it
        gameOverDialog = builder.create();
        gameOverDialog.show(); // Show the dialog

        // If AI was playing, schedule automatic dialog closing AND start the next game
        if (wasAiPlayingBeforeGameOver) {
            // Update button text based on which mode was active
            if (!isGeneticMode) { // Original AI mode
                aiPlayButton.setText("Modo Automático");
                if (aiPlayButton != null) aiPlayButton.setEnabled(true); // Re-enable original AI button
            } else { // Genetic mode
                geneticButton.setText("Modo Genético"); // Button text will change back to "Modo Genético" until the next game starts
                if (aiPlayButton != null) aiPlayButton.setEnabled(false); // Keep original AI button disabled
            }

            aiHandler.postDelayed(() -> {
                // Use the stored reference
                if (gameOverDialog != null && gameOverDialog.isShowing()) {
                    gameOverDialog.dismiss(); // Close the dialog
                    startNewGameAfterGameOver(); // Call explicitly after closing the dialog in AI mode
                }
            }, GAME_OVER_DIALOG_DELAY); // Delay before closing the dialog
        } else {
            // If AI was NOT playing, the button text is already correct ("Modo Automático")
            // and the OK button listener will handle starting the new game.
        }
    }

    private void revealRoomContent(int row, int col) {
        int roomType = gameBoard.getRoom(row, col);
        switch (roomType) {
            case GameBoard.WUMPUS:
                buttons[row][col].setText(EMOJI_WUMPUS);
                buttons[row][col].setBackgroundColor(getResources().getColor(android.R.color.holo_red_dark));
                break;
            case GameBoard.PIT:
                buttons[row][col].setText(EMOJI_PIT);
                buttons[row][col].setBackgroundColor(getResources().getColor(android.R.color.black));
                break;
            case GameBoard.GOLD:
                buttons[row][col].setText(EMOJI_GOLD);
                buttons[row][col].setBackgroundColor(getResources().getColor(android.R.color.holo_orange_light));
                break;
            case GameBoard.EMPTY:
                // If the room is empty, show visited or unknown
                buttons[row][col].setText(gameBoard.isVisited(row, col) ? EMOJI_VISITED : EMOJI_UNKNOWN);
                buttons[row][col].setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                break;
        }
    }

    // Handles starting the next game after game over
    private void startNewGameAfterGameOver() {
        if (isGeneticMode) {
            // If in genetic mode, reset state on the SAME board unless it's a new generation
            if (gamesInGeneration == 0) {
                // Start of a new generation - create a new board
                initializeGameWithNewBoard();
            } else {
                // Same generation - reset state on the current board
                resetGameState();
            }
            // Reactivate genetic AI
            isAiPlaying = true;
            if (geneticButton != null) geneticButton.setText("Parar Genético");
            if (aiPlayButton != null) aiPlayButton.setEnabled(false);
            // The first move is scheduled in resetGameState or initializeGameWithNewBoard
        } else if (wasAiPlayingBeforeGameOver) {
            // If original AI was playing, start a new game with a new board and reactivate it
            initializeGameWithNewBoard();
            toggleAiPlay(); // Reactivate original AI
        } else {
            // If manual player, start a new game with a new board
            initializeGameWithNewBoard();
        }
    }


    // Modified to display clues or position in statusText
    @SuppressLint("SetTextI18n")
    private void updateStatus() {
        String clues = getCluesString(); // Get clues from the current room
        if (!clues.isEmpty()) {
            // If there are clues, display the clues in statusText
            statusText.setText(clues);
        } else {
            // If there are no clues, display the position and direction
            String directionText = "";
            switch (direction) {
                case 0:
                    directionText = "Norte";
                    break;
                case 1:
                    directionText = "Leste";
                    break;
                case 2:
                    directionText = "Sul";
                    break;
                case 3:
                    directionText = "Oeste";
                    break;
            }
            statusText.setText("Posição: (" + (playerRow + 1) + ", " + (playerCol + 1) + ") | Direção: " + directionText);
        }
        // The scoreText is always updated
        scoreText.setText("Pontuação: " + score + " | Flechas: " + arrows +
                (hasGold ? " | 💰 TEM OURO!" : ""));
    }

    // --- IA Logic: Toggle Play (Original AI) ---
    private void toggleAiPlay() {
        if (gameOver) return;
        if (isGeneticMode) {
            // Cannot toggle original AI if genetic mode is active
            Toast.makeText(this, "Desative o Modo Genético primeiro.", Toast.LENGTH_SHORT).show();
            return;
        }

        isAiPlaying = !isAiPlaying;
        if (isAiPlaying) {
            aiPlayButton.setText("Parar Automático");
            // Start the first move (scheduled in resetGameState or initializeGameWithNewBoard)
            // Ensure state is reset for the first game
            initializeGameWithNewBoard(); // Start with a new board for original AI
        } else {
            aiPlayButton.setText("Modo Automático");
            aiHandler.removeCallbacks(aiMoveRunnable); // Remove future moves
            // Reset game state for manual play
            initializeGameWithNewBoard(); // Start with a new board for manual play
        }
    }

    private Runnable aiMoveRunnable = new Runnable() {
        @Override
        public void run() {
            if (!gameOver && isAiPlaying) {
                aiMove(); // Execute AI decision logic
                // The next move is scheduled by geneticAiMove or originalAiMove
                // if the game is not over after the current move.
            }
        }
    };

    // Helper flag for original AI shooting logic if needed (currently not used)
    private boolean isOriginalAiShooting() {
        // Implement if original AI needs a flag to indicate it's in the shooting sequence
        return false;
    }


    // ================== CLASSES INTERNAS PARA ALGORITMO GENÉTICO ==================

    public static class GameState {
        public int playerRow;
        public int playerCol;
        public int direction;
        public boolean hasGold;
        public int arrows;
        public boolean hasStench; // Stench in current room
        public boolean hasBreeze; // Breeze in current room
        public int[][] aiKnowledge;
        public boolean[][] aiVisited;
        public int score;

        public GameState(int playerRow, int playerCol, int direction, boolean hasGold,
                         int arrows, int[][] aiKnowledge, boolean[][] aiVisited,
                         int score, boolean hasStench, boolean hasBreeze) {
            this.playerRow = playerRow;
            this.playerCol = playerCol;
            this.direction = direction;
            this.hasGold = hasGold;
            this.arrows = arrows;
            this.score = score;
            this.hasStench = hasStench;
            this.hasBreeze = hasBreeze;

            // Deep copy of arrays
            this.aiKnowledge = new int[GRID_SIZE][GRID_SIZE];
            this.aiVisited = new boolean[GRID_SIZE][GRID_SIZE];
            for (int i = 0; i < GRID_SIZE; i++) {
                for (int j = 0; j < GRID_SIZE; j++) {
                    this.aiKnowledge[i][j] = aiKnowledge[i][j];
                    this.aiVisited[i][j] = aiVisited[i][j];
                }
            }
        }
    }

    public static class Action {
        public static final int TYPE_MOVE = 0;
        public static final int TYPE_SHOOT = 1;
        public static final int TYPE_GRAB = 2;

        public int type;
        public int deltaRow; // For TYPE_MOVE
        public int deltaCol; // For TYPE_MOVE
        public int direction; // For TYPE_MOVE and TYPE_SHOOT

        public Action(int type, int deltaRow, int deltaCol, int direction) {
            this.type = type;
            this.deltaRow = deltaRow;
            this.deltaCol = deltaCol;
            this.direction = direction;
        }

        public static Action createMoveAction(int deltaRow, int deltaCol, int direction) {
            return new Action(TYPE_MOVE, deltaRow, deltaCol, direction);
        }

        public static Action createShootAction(int direction) {
            return new Action(TYPE_SHOOT, 0, 0, direction); // deltaRow/Col not used for shoot
        }

        public static Action createGrabAction() {
            return new Action(TYPE_GRAB, 0, 0, 0); // deltaRow/Col/direction not used for grab
        }
    }

    public static class GeneticAgent {
        private static final int GENOME_SIZE = 20; // Number of weights/genes

        private double[] genome;
        private double fitness;
        private int gamesPlayed;
        private double totalScore;

        // Indices dos genes (weights for different situations/actions)
        private static final int GENE_SAFE_UNEXPLORED = 0; // Value of moving to a safe, unvisited room
        private static final int GENE_SAFE_EXPLORED = 1; // Value of moving to a safe, already visited room (backtracking)
        private static final int GENE_POTENTIAL_WUMPUS = 2; // Value of moving to a room potentially containing Wumpus
        private static final int GENE_POTENTIAL_PIT = 3; // Value of moving to a room potentially containing Pit
        private static final int GENE_KNOWN_WUMPUS = 4; // Value of moving to a room known to have Wumpus (should be very low)
        private static final int GENE_KNOWN_PIT = 5; // Value of moving to a room known to have Pit (should be very low)
        private static final int GENE_KNOWN_GOLD = 6; // Value of moving to a room known to have Gold
        private static final int GENE_HAS_GOLD_RETURN = 7; // Bonus/Penalty for moving towards start when having gold
        private static final int GENE_STENCH_WEIGHT = 8; // Weight for being in a room with stench (as a state feature)
        private static final int GENE_BREEZE_WEIGHT = 9; // Weight for being in a room with breeze (as a state feature)
        private static final int GENE_EXPLORATION_BONUS = 10; // General bonus for exploring unvisited areas
        private static final int GENE_SAFETY_PENALTY = 11; // Penalty for being near known dangers
        private static final int GENE_ARROW_CONSERVATION = 12; // Value of saving arrows vs. using them
        private static final int GENE_RISK_TOLERANCE = 13; // Value of exploring unknown areas (can be positive or negative)
        private static final int GENE_BACKTRACK_PENALTY = 14; // Explicit penalty for moving to an already visited room
        private static final int GENE_DISTANCE_WEIGHT = 15; // Weight based on distance to target (e.g., gold or start)
        private static final int GENE_CORNER_AVOIDANCE = 16; // Penalty for moving into corner rooms
        private static final int GENE_GOLD_URGENCY = 17; // Increased value of gold when close
        private static final int GENE_WUMPUS_HUNT = 18; // Value of shooting an arrow
        private static final int GENE_CONSERVATIVE_PLAY = 19; // General tendency towards safer moves


        public GeneticAgent() {
            this.genome = new double[GENOME_SIZE];
            this.fitness = 0.0;
            this.gamesPlayed = 0;
            this.totalScore = 0.0;
            initializeRandomGenome();
        }

        public GeneticAgent(double[] genome) {
            this.genome = genome.clone();
            this.fitness = 0.0;
            this.gamesPlayed = 0;
            this.totalScore = 0.0;
        }

        private void initializeRandomGenome() {
            Random random = new Random();
            for (int i = 0; i < GENOME_SIZE; i++) {
                // Initialize with small random values around 0
                genome[i] = random.nextGaussian() * 0.2;
            }

            // Introduce initial bias to encourage exploration and discourage backtracking/danger
            genome[GENE_SAFE_UNEXPLORED] += 1.0; // Strong positive bias for exploring safe rooms
            genome[GENE_EXPLORATION_BONUS] += 0.5; // Positive bias for exploration
            genome[GENE_SAFE_EXPLORED] -= 0.5; // Negative bias for backtracking to safe visited
            genome[GENE_BACKTRACK_PENALTY] -= 1.0; // Strong negative bias for backtracking
            genome[GENE_KNOWN_WUMPUS] = -100.0; // Very strong penalty for known Wumpus
            genome[GENE_KNOWN_PIT] = -100.0; // Very strong penalty for known Pit
            genome[GENE_SAFETY_PENALTY] -= 50.0; // Strong penalty for being near danger
            genome[GENE_KNOWN_GOLD] += 10.0; // Positive bias for known gold location
            genome[GENE_WUMPUS_HUNT] += 5.0; // Positive bias for shooting
            genome[GENE_RISK_TOLERANCE] -= 0.1; // Slight negative bias for unknown/potential rooms
        }

        // Evaluates the potential score/desirability of performing a specific action
        public double evaluateAction(GameState state, Action action) {
            double score = 0.0;

            // High priority actions
            if (action.type == Action.TYPE_GRAB) {
                // Only evaluate grab if gold is actually present in the current room
                // The check for gold in the room is done in generatePossibleActions
                return genome[GENE_KNOWN_GOLD] * 1000.0; // Very high value for grabbing gold
            }

            if (action.type == Action.TYPE_SHOOT) {
                // Evaluate shooting based on Wumpus knowledge and arrow count
                if (state.arrows <= 0) {
                    return Double.NEGATIVE_INFINITY; // Cannot shoot if no arrows
                }

                boolean knownWumpusInDirection = isKnownWumpusInDirection(state, action.direction);

                if (knownWumpusInDirection) {
                    return genome[GENE_WUMPUS_HUNT] * 500.0; // High value for shooting known Wumpus
                } else if (state.hasStench) {
                    // If there's stench but Wumpus location isn't certain, shooting is risky
                    // The value depends on the WUMPUS_HUNT gene and RISK_TOLERANCE
                    return genome[GENE_WUMPUS_HUNT] * Math.abs(genome[GENE_RISK_TOLERANCE]) * 10.0; // Moderate value, scaled by risk tolerance magnitude
                }
                else {
                    return genome[GENE_WUMPUS_HUNT] * -100.0; // Penalize shooting randomly or without clue
                }
            }

            // For movement actions
            int targetRow = state.playerRow + action.deltaRow;
            int targetCol = state.playerCol + action.deltaCol;

            // Check if the target position is valid
            if (!isValidPosition(targetRow, targetCol)) {
                return Double.NEGATIVE_INFINITY; // Invalid move
            }

            int targetState = state.aiKnowledge[targetRow][targetCol];

            // Evaluate based on the type of room the agent is moving INTO
            switch (targetState) {
                case AI_STATE_SAFE:
                    if (state.aiVisited[targetRow][targetCol]) {
                        score += genome[GENE_SAFE_EXPLORED]; // Value of moving to a safe, already visited room
                    } else {
                        score += genome[GENE_SAFE_UNEXPLORED]; // Value of moving to a safe, unvisited room (exploration)
                    }
                    break;
                case AI_STATE_POTENTIAL_WUMPUS:
                    score += genome[GENE_POTENTIAL_WUMPUS]; // Value of moving to a room potentially containing Wumpus
                    break;
                case AI_STATE_POTENTIAL_PIT:
                    score += genome[GENE_POTENTIAL_PIT]; // Value of moving to a room potentially containing Pit
                    break;
                case AI_STATE_KNOWN_WUMPUS:
                    score += genome[GENE_KNOWN_WUMPUS]; // Value of moving to a room known to have Wumpus (should be very low/negative)
                    break;
                case AI_STATE_KNOWN_PIT:
                    score += genome[GENE_KNOWN_PIT]; // Value of moving to a room known to have Pit (should be very low/negative)
                    break;
                case AI_STATE_KNOWN_GOLD:
                    // Moving to gold room is good, but grabbing is the action.
                    // This weight affects the desirability of *entering* the gold room.
                    score += genome[GENE_KNOWN_GOLD] * 10.0; // Bonus for moving towards known gold
                    break;
                case AI_STATE_UNKNOWN:
                    score += genome[GENE_RISK_TOLERANCE]; // Value of exploring unknown areas (can be positive or negative)
                    break;
                case AI_STATE_VISITED_EMPTY: // Already visited, empty rooms are safe to backtrack through
                case AI_STATE_VISITED_STENCH: // Already visited rooms with clues are also safe to backtrack
                case AI_STATE_VISITED_BREEZE:
                case AI_STATE_VISITED_GLITTER:
                case AI_STATE_VISITED_STENCH_BREEZE:
                    // If the target is a visited room that isn't marked as KNOWN_WUMPUS or KNOWN_PIT, it's safe to move to.
                    // The SAFE_EXPLORED gene should cover this.
                    if (targetState != AI_STATE_KNOWN_WUMPUS && targetState != AI_STATE_KNOWN_PIT) {
                        score += genome[GENE_SAFE_EXPLORED];
                    } else {
                        // This state should ideally not be reachable if AI knowledge is consistent.
                        // Treat as highly dangerous if knowledge is inconsistent.
                        score += (genome[GENE_KNOWN_WUMPUS] + genome[GENE_KNOWN_PIT]) * 0.5;
                    }
                    break;
            }

            // Modifiers based on game state and environment
            if (state.hasGold) {
                // If has gold, prioritize returning to (0,0)
                double distanceToStart = Math.abs(targetRow) + Math.abs(targetCol);
                // Lower distance should give higher score (closer to start)
                score += genome[GENE_HAS_GOLD_RETURN] * (GRID_SIZE * 2 - distanceToStart); // Scale distance (max dist is 6 for 4x4)
            } else {
                // If no gold, prioritize exploration of unvisited safe rooms
                if (!state.aiVisited[targetRow][targetCol] && targetState == AI_STATE_SAFE) {
                    score += genome[GENE_EXPLORATION_BONUS];
                }
            }

            // Penalize rooms near known dangers (based on AI's knowledge)
            if (isNearKnownDanger(state, targetRow, targetCol)) {
                score += genome[GENE_SAFETY_PENALTY]; // Should be negative
            }

            // Penalize backtracking (moving to an already visited room)
            if (state.aiVisited[targetRow][targetCol]) {
                score += genome[GENE_BACKTRACK_PENALTY]; // Should be negative
            }

            // Avoid corners if configured
            if (isCorner(targetRow, targetCol)) {
                score += genome[GENE_CORNER_AVOIDANCE]; // Should be negative
            }

            // Consider distance to gold if gold location is known and not yet grabbed
            int[] goldPos = findKnownGoldLocation(state);
            if (!state.hasGold && goldPos != null) {
                double distanceToGold = Math.abs(targetRow - goldPos[0]) + Math.abs(targetCol - goldPos[1]);
                // Closer to gold should be better
                score += genome[GENE_GOLD_URGENCY] * (GRID_SIZE * 2 - distanceToGold); // Scale distance
            }

            // Add weights for clues in the current room (as state features influencing decision)
            if (state.hasStench) score += genome[GENE_STENCH_WEIGHT];
            if (state.hasBreeze) score += genome[GENE_BREEZE_WEIGHT];

            // Add a general conservative play bias
            score += genome[GENE_CONSERVATIVE_PLAY];


            return score;
        }

        private boolean isValidPosition(int row, int col) {
            return row >= 0 && row < GRID_SIZE && col >= 0 && col < GRID_SIZE;
        }

        private boolean isNearKnownDanger(GameState state, int row, int col) {
            int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            for (int[] dir : dirs) {
                int r = row + dir[0];
                int c = col + dir[1];
                if (isValidPosition(r, c)) {
                    int cellState = state.aiKnowledge[r][c];
                    if (cellState == AI_STATE_KNOWN_WUMPUS ||
                            cellState == AI_STATE_KNOWN_PIT) {
                        return true;
                    }
                }
            }
            return false;
        }

        private boolean isCorner(int row, int col) {
            return (row == 0 || row == GRID_SIZE - 1) && (col == 0 || col == GRID_SIZE - 1);
        }

        // Checks if a known Wumpus is located in the specified direction from the player's current position
        private boolean isKnownWumpusInDirection(GameState state, int currentDirection) {
            int deltaRow = 0, deltaCol = 0;
            switch (currentDirection) {
                case 0: deltaRow = -1; break; // North
                case 1: deltaCol = 1; break; // East
                case 2: deltaRow = 1; break; // South
                case 3: deltaCol = -1; break; // West
            }

            int r = state.playerRow + deltaRow;
            int c = state.playerCol + deltaCol;

            // Check along the line of sight
            while(isValidPosition(r, c)) {
                if (state.aiKnowledge[r][c] == AI_STATE_KNOWN_WUMPUS) {
                    return true;
                }
                // Stop checking if we hit a known pit or another known wumpus in the path (shouldn't happen in theory)
                if (state.aiKnowledge[r][c] == AI_STATE_KNOWN_PIT) {
                    return false;
                }
                r += deltaRow;
                c += deltaCol;
            }
            return false;
        }

        // Finds the location of the known gold, if any
        private int[] findKnownGoldLocation(GameState state) {
            for (int i = 0; i < GRID_SIZE; i++) {
                for (int j = 0; j < GRID_SIZE; j++) {
                    if (state.aiKnowledge[i][j] == AI_STATE_KNOWN_GOLD) {
                        return new int[]{i, j};
                    }
                }
            }
            return null;
        }


        // Updates the agent's fitness based on the outcome of a game
        public void updateFitness(double gameScore, boolean won) {
            totalScore += gameScore;
            gamesPlayed++;

            double winBonus = won ? 5000.0 : 0.0; // Significant bonus for winning
            double deathPenalty = (!won && gameScore < 0) ? -1000.0 : 0.0; // Significant penalty for dying

            // Fitness is average score plus bonuses/penalties
            // Using Math.max(gamesPlayed, 1) to avoid division by zero
            fitness = (totalScore / Math.max(gamesPlayed, 1)) + winBonus + deathPenalty;
        }

        public double getFitness() {
            return fitness;
        }

        public double[] getGenome() {
            return genome.clone();
        }

        public void resetFitness() {
            fitness = 0.0;
            gamesPlayed = 0;
            totalScore = 0.0;
        }
    }

    public static class GeneticAlgorithm {
        private static final int POPULATION_SIZE = 50; // Number of agents in each generation
        private static final double MUTATION_RATE = 0.15; // Probability of a gene mutating
        private static final double MUTATION_STRENGTH = 0.2; // How much a gene changes when it mutates
        private static final double CROSSOVER_RATE = 0.8; // Probability of two parents performing crossover
        private static final int ELITE_SIZE = 5; // Number of best agents to carry over directly to the next generation

        private List<GeneticAgent> population;
        private Random random;
        private int generation;

        public GeneticAlgorithm() {
            this.population = new ArrayList<>();
            this.random = new Random();
            this.generation = 0;
            initializePopulation();
        }

        private void initializePopulation() {
            population.clear();
            for (int i = 0; i < POPULATION_SIZE; i++) {
                population.add(new GeneticAgent());
            }
            // Sort after initial random population to easily get the "best" (highest random fitness)
            population.sort((a, b) -> Double.compare(b.getFitness(), a.getFitness()));
        }

        public GeneticAgent getBestAgent() {
            // Ensure population is sorted before getting the best
            population.sort((a, b) -> Double.compare(b.getFitness(), a.getFitness()));
            return population.get(0);
        }

        public void evolve() {
            // Sort population by fitness (best first)
            population.sort((a, b) -> Double.compare(b.getFitness(), a.getFitness()));

            List<GeneticAgent> newPopulation = new ArrayList<>();

            // Elitism - keep the best agents
            for (int i = 0; i < ELITE_SIZE; i++) {
                newPopulation.add(new GeneticAgent(population.get(i).getGenome()));
            }

            // Generate the rest of the population through crossover and mutation
            while (newPopulation.size() < POPULATION_SIZE) {
                GeneticAgent parent1 = selectParent();
                GeneticAgent parent2 = selectParent();

                GeneticAgent child;
                if (random.nextDouble() < CROSSOVER_RATE) {
                    child = crossover(parent1, parent2);
                } else {
                    // If no crossover, one parent is copied
                    child = new GeneticAgent(parent1.getGenome());
                }

                // Apply mutation
                mutate(child);

                newPopulation.add(child);
            }

            population = newPopulation;
            generation++;

            // Reset fitness for the new generation
            for (GeneticAgent agent : population) {
                agent.resetFitness();
            }
            // Sort the new population
            population.sort((a, b) -> Double.compare(b.getFitness(), a.getFitness()));
        }

        private GeneticAgent selectParent() {
            // Tournament selection
            int tournamentSize = 5; // Number of random agents to pick for the tournament
            GeneticAgent best = null;
            double bestFitness = Double.NEGATIVE_INFINITY;

            for (int i = 0; i < tournamentSize; i++) {
                GeneticAgent candidate = population.get(random.nextInt(population.size()));
                if (candidate.getFitness() > bestFitness) {
                    best = candidate;
                    bestFitness = candidate.getFitness();
                }
            }

            return best;
        }

        private GeneticAgent crossover(GeneticAgent parent1, GeneticAgent parent2) {
            double[] genome1 = parent1.getGenome();
            double[] genome2 = parent2.getGenome();
            double[] childGenome = new double[genome1.length];

            // Uniform crossover
            for (int i = 0; i < childGenome.length; i++) {
                if (random.nextBoolean()) {
                    childGenome[i] = genome1[i];
                } else {
                    childGenome[i] = genome2[i];
                }
            }

            return new GeneticAgent(childGenome);
        }

        private void mutate(GeneticAgent agent) {
            double[] genome = agent.getGenome();
            for (int i = 0; i < genome.length; i++) {
                if (random.nextDouble() < MUTATION_RATE) {
                    // Gaussian mutation
                    genome[i] += random.nextGaussian() * MUTATION_STRENGTH;
                }
            }
        }

        public int getGeneration() {
            return generation;
        }

        public double getAverageFitness() {
            return population.stream()
                    .mapToDouble(GeneticAgent::getFitness)
                    .average()
                    .orElse(0.0);
        }

        public double getBestFitness() {
            return population.stream()
                    .mapToDouble(GeneticAgent::getFitness)
                    .max()
                    .orElse(0.0);
        }
    }
}

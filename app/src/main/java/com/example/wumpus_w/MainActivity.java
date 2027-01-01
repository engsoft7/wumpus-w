package com.example.wumpus_w;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.view.KeyEvent;
import android.view.View;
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
    private static final int AI_STATE_UNKNOWN = 0; // Nunca visitada, sem pistas diretas
    private static final int AI_STATE_VISITED_EMPTY = 1; // Visitada, sem pistas
    private static final int AI_STATE_VISITED_STENCH = 2; // Visitada, com cheiro
    private static final int AI_STATE_VISITED_BREEZE = 3; // Visitada, com brisa
    private static final int AI_STATE_VISITED_GLITTER = 4; // Visitada, com brilho
    private static final int AI_STATE_VISITED_STENCH_BREEZE = 5; // Visitada, com cheiro e brisa
    private static final int AI_STATE_SAFE = 6; // Deduzida como segura (sem Wumpus/Pit)
    private static final int AI_STATE_POTENTIAL_WUMPUS = 7; // Pode ter Wumpus (adj. a cheiro)
    private static final int AI_STATE_POTENTIAL_PIT = 8; // Pode ter Poço (adj. a brisa)
    private static final int AI_STATE_KNOWN_WUMPUS = 9; // Deduzida como Wumpus
    private static final int AI_STATE_KNOWN_PIT = 10; // Deduzida como Poço
    private static final int AI_STATE_KNOWN_GOLD = 11; // Deduzida como Ouro

    private int[][] aiKnowledge = new int[GRID_SIZE][GRID_SIZE];
    private boolean[][] aiVisited = new boolean[GRID_SIZE][GRID_SIZE];
    // ---------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        initializeViews();
        initializeGame();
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
        buttonS.setOnClickListener(v -> movePlayerWASD(1, 0, 2));  // Baixo (Sul)
        buttonD.setOnClickListener(v -> movePlayerWASD(0, 1, 1));  // Direita (Leste)

        // Configurar listeners dos botões de ação e rotação (Q ATIRA, E CATA, R ROTACIONA)
        shootButton.setOnClickListener(v -> { if (!isAiPlaying) shootArrow(); });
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

        newGameButton.setOnClickListener(v -> initializeGame());
        aiPlayButton.setOnClickListener(v -> toggleAiPlay());
        aiPlayButton.setText("Modo Automático");
    }

    private void movePlayerWASD(int deltaRow, int deltaCol, int newDirection) {
        if (!isAiPlaying && !gameOver) {
            direction = newDirection; // Atualiza a direção ao mover
            int newRow = playerRow + deltaRow;
            int newCol = playerCol + deltaCol;
            movePlayer(newRow, newCol);
        }
    }

    // Método para rotacionar o jogador
    private void rotatePlayer() {
        if (gameOver || isAiPlaying) {
            return;
        }

        // Rotaciona 90 graus no sentido horário (Norte -> Leste -> Sul -> Oeste -> Norte)
        direction = (direction + 1) % 4;

        // Atualiza a visualização do jogador na casa atual
        buttons[playerRow][playerCol].setText(getPlayerEmoji());

        // Atualiza o status para mostrar a nova direção
        updateStatus(); // Chama updateStatus para atualizar a posição/direção no statusText
    }

    private String getPlayerEmoji() {
        switch (direction) {
            case 0: return EMOJI_PLAYER_N;
            case 1: return EMOJI_PLAYER_E;
            case 2: return EMOJI_PLAYER_S;
            case 3: return EMOJI_PLAYER_W;
            default: return EMOJI_PLAYER_N;
        }
    }

    private void shootArrow() {
        // O modo automático também atira: barrado aqui, ele parava diante do Wumpus para sempre
        if (gameOver || arrows <= 0) {
            if (!gameOver && !isAiPlaying) {
                Toast.makeText(this, "Você não tem mais flechas!", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        arrows--;
        updateArrowsDisplay();

        int deltaRow = 0, deltaCol = 0;
        switch (direction) {
            case 0: deltaRow = -1; break; // Norte
            case 1: deltaCol = 1; break;  // Leste
            case 2: deltaRow = 1; break;  // Sul
            case 3: deltaCol = -1; break; // Oeste
        }

        // A flecha atravessa várias casas na direção atual
        int currentRow = playerRow;
        int currentCol = playerCol;
        boolean hitSomething = false;
        boolean wumpusKilled = false;

        // Move a flecha uma casa de cada vez até sair do mapa ou acertar algo
        while (true) {
            currentRow += deltaRow;
            currentCol += deltaCol;

            // Verificar se saiu do mapa
            if (currentRow < 0 || currentRow >= GRID_SIZE ||
                    currentCol < 0 || currentCol >= GRID_SIZE) {
                break; // Flecha saiu do mapa
            }

            // Verificar se acertou o Wumpus na casa atual
            if (gameBoard.getRoom(currentRow, currentCol) == GameBoard.WUMPUS) {
                gameBoard.setRoom(currentRow, currentCol, GameBoard.EMPTY); // Remove Wumpus

                // Atualiza a visualização da casa onde o Wumpus estava
                // Verifica se a casa já foi visitada para manter o ✅ se for o caso
                buttons[currentRow][currentCol].setText(gameBoard.isVisited(currentRow, currentCol) ? EMOJI_VISITED : EMOJI_DEAD_WUMPUS);
                buttons[currentRow][currentCol].setBackgroundColor(getResources().getColor(android.R.color.holo_red_light));

                score += 100;
                Toast.makeText(this, "Você matou o Wumpus! +100 pontos", Toast.LENGTH_LONG).show();
                hitSomething = true;
                wumpusKilled = true;

                // --- IA Knowledge Update: Wumpus is dead ---
                if (isAiPlaying) {
                    // Se a IA atirou e matou, atualiza o conhecimento dela
                    aiKnowledge[currentRow][currentCol] = AI_STATE_SAFE; // Sem o Wumpus, dá para entrar
                    // Remove qualquer marcação de POTENTIAL/KNOWN WUMPUS nas salas adjacentes
                    int[][] adjDirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
                    for(int[] adjDir : adjDirs) {
                        int ar = currentRow + adjDir[0];
                        int ac = currentCol + adjDir[1];
                        if (ar >= 0 && ar < GRID_SIZE && ac >= 0 && ac < GRID_SIZE) {
                            if (aiKnowledge[ar][ac] == AI_STATE_POTENTIAL_WUMPUS || aiKnowledge[ar][ac] == AI_STATE_KNOWN_WUMPUS) {
                                aiKnowledge[ar][ac] = AI_STATE_UNKNOWN; // Volta para desconhecido ou pode refinar mais tarde
                            }
                        }
                    }
                    // Re-avaliar pistas nas salas adjacentes ao Wumpus morto
                    // Isso é complexo, por enquanto, apenas remove a marcação de Wumpus.
                    // A IA vai precisar revisitar as salas adjacentes ao Wumpus morto para obter novas pistas (ou a falta delas).
                }
                // ------------------------------------------

                break; // Acertou o Wumpus, para a flecha
            }

            // Se a flecha não acertou o Wumpus nesta casa, ela continua para a próxima.
            // Não precisa verificar ouro ou poço, a flecha só interage com o Wumpus.
        }

        if (!hitSomething) {
            Toast.makeText(this, "A flecha não acertou nada.", Toast.LENGTH_SHORT).show();
        }

        score -= 10; // Custo por atirar
        updateStatus();
    }

    private void grabGold() {
        if (gameOver) return; // Permite IA pegar ouro

        // --- IA Knowledge Update: Grabbing Gold ---
        if (isAiPlaying && gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_EMPTY; // A sala agora está vazia para a IA
            // Remove qualquer marcação de KNOWN_GOLD em outras salas (embora só deva haver um)
            for(int i=0; i<GRID_SIZE; i++) {
                for(int j=0; j<GRID_SIZE; j++) {
                    if (aiKnowledge[i][j] == AI_STATE_KNOWN_GOLD && (i != playerRow || j != playerCol)) {
                        aiKnowledge[i][j] = AI_STATE_UNKNOWN;
                    }
                }
            }
        }
        // ----------------------------------------

        if (gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD) {
            hasGold = true;
            gameBoard.setRoom(playerRow, playerCol, GameBoard.EMPTY); // Remove o ouro

            // Atualiza a visualização da casa onde o ouro estava
            buttons[playerRow][playerCol].setText(getPlayerEmoji()); // Volta a mostrar o jogador
            buttons[playerRow][playerCol].setBackgroundColor(getResources().getColor(android.R.color.holo_green_light)); // Cor do jogador

            score += 1000;
            Toast.makeText(this, "Você pegou o ouro! +1000 pontos", Toast.LENGTH_LONG).show();

            // Verificar se está de volta ao início para vencer
            if (hasGold && playerRow == 0 && playerCol == 0) { // Verifica hasGold também na condição de vitória
                gameOver("Você escapou com o ouro! Vitória perfeita!", true);
            }
        } else {
            // Este caso não deve acontecer para a IA se ela só chama grabGold quando sabe que tem ouro
            if (!isAiPlaying) { // Mostra o toast apenas para o jogador manual
                Toast.makeText(this, "Não há ouro aqui!", Toast.LENGTH_SHORT).show();
            }
        }
        updateStatus(); // Atualiza o status após pegar o ouro
    }

    private void updateArrowsDisplay() {
        shootButton.setText("🏹 Atirar (" + arrows + ")");
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Interceptar Enter/DPAD_CENTER quando o jogo acabou
        if (gameOver) {
            // Se o jogo acabou e a tecla Enter ou DPAD_CENTER foi pressionada
            if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_DPAD_CENTER) {
                // Verifica se o diálogo de fim de jogo está visível
                if (gameOverDialog != null && gameOverDialog.isShowing()) {
                    // Fecha o diálogo e inicia um novo jogo
                    gameOverDialog.dismiss();
                    startNewGameAfterGameOver();
                    return true; // Consome o evento para que não seja processado novamente
                }
            }
            // Para outras teclas quando o jogo acabou, ou se o diálogo não estiver visível,
            // deixa o sistema lidar com o evento (por exemplo, fechar a atividade com a tecla Voltar)
            return super.onKeyDown(keyCode, event);
        }


        // Lógica existente para controles WASD, Q, E, R quando o jogo NÃO acabou
        if (!isAiPlaying) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_W:
                    movePlayerWASD(-1, 0, 0); // Norte
                    return true;
                case KeyEvent.KEYCODE_A:
                    movePlayerWASD(0, -1, 3); // Oeste
                    return true;
                case KeyEvent.KEYCODE_S:
                    movePlayerWASD(1, 0, 2); // Sul
                    return true;
                case KeyEvent.KEYCODE_D:
                    movePlayerWASD(0, 1, 1); // Leste
                    return true;
                case KeyEvent.KEYCODE_Q: // Q ATIRA
                    shootArrow();
                    return true;
                case KeyEvent.KEYCODE_E: // E CATA
                    grabGold();
                    return true;
                case KeyEvent.KEYCODE_R: // R ROTACIONA
                    rotatePlayer();
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private void initializeGame() {
        if (isAiPlaying) {
            toggleAiPlay(); // Para a IA se estiver rodando
        }
        aiHandler.removeCallbacksAndMessages(null);
        wasAiPlayingBeforeGameOver = false;
        gameBoard = new GameBoard(); // Nova instância do tabuleiro
        playerRow = 0;
        playerCol = 0;
        direction = 0; // Começa virado para o norte
        score = 0;
        gameOver = false;
        hasGold = false;
        arrows = 1; // 1 flecha por jogo
        updateArrowsDisplay();

        // Inicializa o conhecimento da IA
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                buttons[i][j].setText(EMOJI_UNKNOWN);
                buttons[i][j].setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                buttons[i][j].setEnabled(false); // Manter botões do grid desabilitados
                aiKnowledge[i][j] = AI_STATE_UNKNOWN;
                aiVisited[i][j] = false;
            }
        }

        buttons[0][0].setText(getPlayerEmoji()); // Mostra o jogador como seta
        buttons[0][0].setBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
        gameBoard.visit(0, 0);
        aiVisited[0][0] = true; // IA sabe que visitou (0,0)

        // Verifica a sala inicial (0,0) para pistas e atualiza conhecimento da IA
        checkCurrentRoom();

        // Se estiver no modo IA, atualiza o conhecimento inicial
        if (isAiPlaying && !gameOver) {
            updateAIKnowledgeFromCurrentRoomClues();
            updateAIKnowledge();
        }
        // Sempre atualiza o statusText inicial (mostrará posição/direção ou pistas se houver)
        updateStatus();
    }

    private void movePlayer(int newRow, int newCol) {
        // Verifica se o movimento é válido (dentro dos limites)
        if (gameOver || !isValidMove(newRow, newCol)) {
            return;
        }

        // Verifica se a nova posição é adjacente à posição atual
        // Isso garante que o WASD move apenas para casas adjacentes no modo manual
        if (!isAiPlaying && Math.abs(newRow - playerRow) + Math.abs(newCol - playerCol) != 1) {
            // Se não for adjacente (ex: clicando no grid, que está desabilitado agora), não move
            return;
        }

        // Limpa a posição antiga do jogador
        buttons[playerRow][playerCol].setText(gameBoard.isVisited(playerRow, playerCol) ? EMOJI_VISITED : EMOJI_UNKNOWN);
        buttons[playerRow][playerCol].setBackgroundColor(getResources().getColor(android.R.color.darker_gray));

        // Move o jogador para a nova posição
        playerRow = newRow;
        playerCol = newCol;
        gameBoard.visit(playerRow, playerCol); // Marca a nova casa como visitada no tabuleiro real
        aiVisited[playerRow][playerCol] = true; // IA sabe que visitou esta sala
        score -= 1; // Custo de movimento

        // Atualiza a visualização da nova posição do jogador
        buttons[playerRow][playerCol].setText(getPlayerEmoji()); // Mostra o jogador como seta na nova posição
        buttons[playerRow][playerCol].setBackgroundColor(getResources().getColor(android.R.color.holo_green_light));

        // Verifica o conteúdo da nova sala (pode chamar gameOver)
        checkCurrentRoom();

        // Se a IA acabou de entrar na sala do ouro, catar imediatamente
        // Esta verificação deve vir DEPOIS de checkCurrentRoom, pois checkCurrentRoom pode terminar o jogo
        // se a sala for Wumpus ou Pit.
        if (isAiPlaying && !gameOver && gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD && !hasGold) {
            grabGold();
        }


        // Se estiver no modo IA, atualiza o conhecimento da IA após o movimento e verificação da sala
        // Certifica-se de que o jogo não acabou antes de atualizar o conhecimento da IA para a próxima jogada
        if (isAiPlaying && !gameOver) {
            updateAIKnowledgeFromCurrentRoomClues(); // Processa pistas da sala atual
            updateAIKnowledge(); // Faz deduções gerais
        }
        // Sempre atualiza o statusText após um movimento, exibindo pistas ou posição
        updateStatus();
    }

    private boolean isValidMove(int newRow, int newCol) {
        // Apenas verifica se a posição está dentro dos limites do grid
        return newRow >= 0 && newRow < GRID_SIZE &&
                newCol >= 0 && newCol < GRID_SIZE;
    }

    // Modificado para retornar a string de pistas
    private String getCluesString() {
        StringBuilder clues = new StringBuilder("Você sente: ");
        boolean hasClues = false;
        boolean hasStench = false;
        boolean hasBreeze = false;
        boolean hasGlitter = false;

        int[][] directions = {{-1,0}, {1,0}, {0,-1}, {0,1}}; // Norte, Sul, Oeste, Leste

        for (int[] dir : directions) {
            int r = playerRow + dir[0];
            int c = playerCol + dir[1];
            // Verifica se a sala adjacente está dentro dos limites
            if (r >= 0 && r < GRID_SIZE && c >= 0 && c < GRID_SIZE) {
                int adjacentRoom = gameBoard.getRoom(r, c);
                // Adiciona pistas
                if (adjacentRoom == GameBoard.WUMPUS) {
                    clues.append(EMOJI_STENCH + " Um cheiro terrível. ");
                    hasClues = true;
                    hasStench = true;
                } else if (adjacentRoom == GameBoard.PIT) {
                    clues.append(EMOJI_BREEZE + " Uma brisa. ");
                    hasClues = true;
                    hasBreeze = true;
                } else if (adjacentRoom == GameBoard.GOLD) {
                    clues.append(EMOJI_GLITTER + " Um brilho dourado. ");
                    hasClues = true;
                    hasGlitter = true;
                }
            }
        }

        if (!hasClues) {
            return ""; // Retorna string vazia se não houver pistas
        } else {
            return clues.toString(); // Retorna a string de pistas
        }
    }

    // checkCurrentRoom agora apenas verifica o conteúdo da sala e chama gameOver se necessário
    private void checkCurrentRoom() {
        if (gameOver) return;

        int roomType = gameBoard.getRoom(playerRow, playerCol);
        switch (roomType) {
            case GameBoard.WUMPUS:
                // Se o Wumpus está na sala do jogador, fim de jogo (a menos que já esteja morto no gameBoard)
                gameOver("Você foi devorado pelo Wumpus! Fim de jogo.", false);
                break;
            case GameBoard.PIT:
                // Se um poço está na sala do jogador, fim de jogo
                gameOver("Você caiu em um poço! Fim de jogo.", false);
                break;
            case GameBoard.GOLD:
                // A lógica de pegar ouro está em grabGold() e é chamada em movePlayer para IA
                // Para o jogador manual, ele precisa apertar o botão
                break; // Não faz nada além de permitir a IA pegar ou o jogador apertar E
            case GameBoard.EMPTY:
                // Verifica condição de vitória se tiver ouro e estiver no início
                if (hasGold && playerRow == 0 && playerCol == 0) {
                    gameOver("Você escapou com o ouro! Vitória perfeita!", true);
                }
                break;
        }
        // As pistas agora são obtidas e exibidas em updateStatus
    }


    // --- IA Logic: Update Knowledge from Current Room Clues ---
    private void updateAIKnowledgeFromCurrentRoomClues() {
        // Esta função processa as pistas da sala que acabou de ser visitada (playerRow, playerCol)

        // Marca a sala atual como visitada no conhecimento da IA
        aiVisited[playerRow][playerCol] = true;

        // Verifica as pistas reais na sala atual
        boolean realStench = isAdjacentToReal(playerRow, playerCol, GameBoard.WUMPUS);
        boolean realBreeze = isAdjacentToReal(playerRow, playerCol, GameBoard.PIT);
        boolean realGlitter = gameBoard.getRoom(playerRow, playerCol) == GameBoard.GOLD;

        // Atualiza o estado da sala atual no conhecimento da IA
        if (realGlitter) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_KNOWN_GOLD; // Marca como ouro conhecido
        } else if (realStench && realBreeze) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_STENCH_BREEZE;
        } else if (realStench) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_STENCH;
        } else if (realBreeze) {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_BREEZE;
        } else {
            aiKnowledge[playerRow][playerCol] = AI_STATE_VISITED_EMPTY;
        }

        // Para cada sala adjacente NÃO VISITADA:
        // - Atualiza o estado com base nas pistas da sala atual.
        // - Se a sala atual NÃO tem cheiro NEM brisa, a adjacente é SEGURA.
        // - Se a sala atual TEM cheiro, a adjacente pode ter Wumpus (marca POTENTIAL_WUMPUS, a menos que já seja KNOWN_PIT).
        // - Se a sala atual TEM brisa, a adjacente pode ter Poço (marca POTENTIAL_PIT, a menos que já seja KNOWN_WUMPUS).
        // Esta lógica precisa ser cuidadosa para não sobrescrever conhecimento mais certo (KNOWN) com potencial.

        int[][] adjDirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
        for (int[] dir : adjDirs) {
            int r = playerRow + dir[0];
            int c = playerCol + dir[1];
            if (r >= 0 && r < GRID_SIZE && c >= 0 && c < GRID_SIZE && !aiVisited[r][c]) {

                int currentState = aiKnowledge[r][c];

                // Se a sala adjacente já é conhecida como Wumpus ou Pit, não sobrescreve com potencial
                if (currentState == AI_STATE_KNOWN_WUMPUS || currentState == AI_STATE_KNOWN_PIT) {
                    continue;
                }

                // Se a sala atual NÃO tem cheiro NEM brisa, a adjacente é SEGURA
                if (!realStench && !realBreeze) {
                    aiKnowledge[r][c] = AI_STATE_SAFE;
                } else {
                    // Se a sala atual TEM cheiro
                    if (realStench) {
                        // Se a adjacente é UNKNOWN ou POTENTIAL_PIT, marca como POTENTIAL_WUMPUS
                        if (currentState == AI_STATE_UNKNOWN || currentState == AI_STATE_POTENTIAL_PIT) {
                            aiKnowledge[r][c] = AI_STATE_POTENTIAL_WUMPUS;
                        }
                        // Se a adjacente já era POTENTIAL_Wumpus, mantém.
                        // Se a adjacente era SAFE, isso é uma contradição ou a lógica de SAFE precisa ser mais robusta.
                        // Por enquanto, SAFE tem prioridade sobre POTENTIAL.
                    }
                    // Se a sala atual TEM brisa
                    if (realBreeze) {
                        // Se a adjacente é UNKNOWN ou POTENTIAL_WUMPUS, marca como POTENTIAL_PIT
                        if (currentState == AI_STATE_UNKNOWN || currentState == AI_STATE_POTENTIAL_WUMPUS) {
                            // Se já for POTENTIAL_WUMPUS, pode se tornar STENCH_BREEZE para a IA, mas vamos simplificar por enquanto
                            // e apenas marcar POTENTIAL_PIT se não for POTENTIAL_WUMPUS.
                            // Uma lógica mais avançada combinaria os estados.
                            if (aiKnowledge[r][c] != AI_STATE_POTENTIAL_WUMPUS) {
                                aiKnowledge[r][c] = AI_STATE_POTENTIAL_PIT;
                            }
                        }
                        // Se a adjacente já era POTENTIAL_PIT, mantém.
                    }
                }
                // Se a sala atual tem brilho, a adjacente é o ouro (embora o ouro esteja na sala atual)
                // Esta lógica de brilho adjacente não se aplica se o brilho indica ouro na sala atual.
                // Se o brilho indicasse ouro adjacente, precisaríamos de outra pista para identificar a sala exata.
                // Como o brilho está na sala com ouro, a IA já marca a sala atual como KNOWN_GOLD.
            }
        }
    }

    // --- IA Logic: Update Knowledge (Deductions) ---
    private void updateAIKnowledge() {
        // Esta função foca em deduções baseadas no mapa conhecido.
        // As pistas da sala atual são processadas em updateAIKnowledgeFromCurrentRoomClues().

        // Dedução: Se uma sala visitada não tem cheiro NEM brisa, todas as salas adjacentes NÃO VISITADAS são SEGURAS.
        for (int r = 0; r < GRID_SIZE; r++) {
            for (int c = 0; c < GRID_SIZE; c++) {
                if (aiVisited[r][c]) {
                    // Verifica o estado real da sala no gameBoard para saber se tinha pistas
                    boolean realStench = isAdjacentToReal(r, c, GameBoard.WUMPUS);
                    boolean realBreeze = isAdjacentToReal(r, c, GameBoard.PIT);

                    if (!realStench && !realBreeze) {
                        // Sala visitada é segura (sem pistas)
                        int[][] adjDirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
                        for (int[] dir : adjDirs) {
                            int ar = r + dir[0];
                            int ac = c + dir[1];
                            if (ar >= 0 && ar < GRID_SIZE && ac >= 0 && ac < GRID_SIZE && !aiVisited[ar][ac]) {
                                // Se a sala adjacente não foi visitada, e não é conhecida como Wumpus/Pit, marca como SEGURA
                                if (aiKnowledge[ar][ac] != AI_STATE_KNOWN_WUMPUS && aiKnowledge[ar][ac] != AI_STATE_KNOWN_PIT) {
                                    aiKnowledge[ar][ac] = AI_STATE_SAFE;
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dedução: Se uma sala visitada TEM cheiro, e todas as salas adjacentes, EXCETO UMA, são conhecidas como SEGURAS ou VISITADAS SEM CHEIRO,
        // então a sala restante DEVE ter o Wumpus. Lógica similar para brisa/poço.
        // Esta lógica é mais complexa e pode levar a deduções mais precisas.
        // Implementação simplificada: Se uma sala visitada tem cheiro/brisa, e uma sala adjacente é marcada como POTENTIAL,
        // e todas as outras adjacentes são SAFE ou VISITADAS SEM CHEIRO/BRISA, então a POTENTIAL é KNOWN.
        // Uma implementação mais robusta precisaria rastrear contagens de pistas e potenciais.
        // Vamos manter a lógica anterior que já fazia uma forma básica de dedução.

        for (int r = 0; r < GRID_SIZE; r++) {
            for (int c = 0; c < GRID_SIZE; c++) {
                if (aiVisited[r][c]) {
                    boolean realStench = isAdjacentToReal(r, c, GameBoard.WUMPUS);
                    boolean realBreeze = isAdjacentToReal(r, c, GameBoard.PIT);

                    if (realStench || realBreeze) {
                        int[][] adjDirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};
                        List<int[]> potentialDanger = new ArrayList<>();
                        List<int[]> safeOrVisitedAdj = new ArrayList<>();

                        for (int[] dir : adjDirs) {
                            int ar = r + dir[0];
                            int ac = c + dir[1];
                            if (ar >= 0 && ar < GRID_SIZE && ac >= 0 && ac < GRID_SIZE) {
                                int state = aiKnowledge[ar][ac];
                                // Considera seguro/visitado para esta dedução se for SAFE, ou qualquer estado VISITADO
                                if (state == AI_STATE_SAFE || aiVisited[ar][ac]) {
                                    safeOrVisitedAdj.add(new int[]{ar, ac});
                                } else {
                                    potentialDanger.add(new int[]{ar, ac});
                                }
                            }
                        }

                        // Se há cheiro E apenas uma sala adjacente não é segura/visitada, essa sala tem o Wumpus
                        if (realStench && potentialDanger.size() == 1) {
                            int wr = potentialDanger.get(0)[0];
                            int wc = potentialDanger.get(0)[1];
                            if (aiKnowledge[wr][wc] != AI_STATE_KNOWN_PIT) { // Certifica que não é um poço conhecido
                                aiKnowledge[wr][wc] = AI_STATE_KNOWN_WUMPUS;
                            }
                        }
                        // Se há brisa E apenas uma sala adjacente não é segura/visitada, essa sala tem o Poço
                        if (realBreeze && potentialDanger.size() == 1) {
                            int pr = potentialDanger.get(0)[0];
                            int pc = potentialDanger.get(0)[1];
                            if (aiKnowledge[pr][pc] != AI_STATE_KNOWN_WUMPUS) { // Certifica que não é um wumpus conhecido
                                aiKnowledge[pr][pc] = AI_STATE_KNOWN_PIT;
                            }
                        }
                    }
                }
            }
        }
    }


    // Helper para a IA verificar o conteúdo real do tabuleiro (para obter pistas)
    private boolean isAdjacentToReal(int row, int col, int type) {
        int[][] directions = {{-1,0}, {1,0}, {0,-1}, {0,1}};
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


    // --- IA Logic: Decision Making ---
    private void aiMove() {
        if (gameOver || !isAiPlaying) return;

        // 1. Prioridade: Pegar ouro se estiver na sala atual e ainda não tiver (já tratado em movePlayer)
        // Se movePlayer chama grabGold e termina o jogo, aiMove não continua.

        // 2. Prioridade: Se tem ouro, tentar voltar para (0,0) usando caminho seguro conhecido
        if (hasGold) {
            if (playerRow == 0 && playerCol == 0) {
                // Já está no início com ouro, vitória! (gameOver já foi chamado em grabGold)
                return;
            }

            // Encontrar o próximo passo no caminho de volta para (0,0)
            // O caminho deve considerar apenas salas que a IA conhece como NÃO-PERIGOSAS (não KNOWN_WUMPUS, KNOWN_PIT)
            List<int[]> path = findPath(playerRow, playerCol, 0, 0);
            if (path != null && path.size() > 1) {
                int[] nextStep = path.get(1); // O primeiro elemento é a posição atual
                int nextRow = nextStep[0];
                int nextCol = nextStep[1];

                // Determinar a direção para o próximo passo
                if (nextRow < playerRow) direction = 0; // Norte
                else if (nextRow > playerRow) direction = 2; // Sul
                else if (nextCol > playerCol) direction = 1; // Leste
                else if (nextCol < playerCol) direction = 3; // Oeste

                movePlayer(nextRow, nextCol);
                return; // Termina a jogada da IA após mover
            }
            // Se não encontrar um caminho seguro de volta, a IA pode ficar presa ou tentar explorar novamente.
            // Vamos deixar a lógica de exploração abaixo lidar com isso se o caminho de volta falhar.
        }

        // 3. Prioridade: Explorar casas seguras não visitadas ou lidar com perigos conhecidos
        List<int[]> safeUnvisitedMoves = new ArrayList<>();
        List<int[]> safeVisitedMoves = new ArrayList<>(); // Para backtrack
        List<int[]> potentialRiskyMoves = new ArrayList<>(); // Inclui UNKNOWN, POTENTIAL_WUMPUS, POTENTIAL_PIT
        int[] knownWumpusLocation = null;
        int[] knownGoldLocation = null; // Já tratado na Prioridade 1 e 2, mas manter aqui para clareza

        int[][] adjDirs = {{-1,0}, {1,0}, {0,-1}, {0,1}}; // Norte, Sul, Oeste, Leste
        int[] directionValues = {0, 2, 3, 1}; // Mapeamento para o valor da direção (N, S, O, L)

        for (int i = 0; i < adjDirs.length; i++) {
            int[] dir = adjDirs[i];
            int r = playerRow + dir[0];
            int c = playerCol + dir[1];

            // Verifica se a casa adjacente é um movimento válido (dentro dos limites)
            if (isValidMove(r, c)) {
                int state = aiKnowledge[r][c];

                if (state == AI_STATE_KNOWN_GOLD) {
                    knownGoldLocation = new int[]{r, c, directionValues[i]}; // Prioridade máxima, ir direto
                    // Não precisa break aqui, pode continuar verificando outras opções, mas o ouro terá prioridade na decisão final.
                } else if (state == AI_STATE_SAFE && !aiVisited[r][c]) {
                    safeUnvisitedMoves.add(new int[]{r, c, directionValues[i]}); // Segura e não visitada
                } else if (aiVisited[r][c]) {
                    safeVisitedMoves.add(new int[]{r, c, directionValues[i]}); // Segura e visitada (backtrack)
                } else if (state == AI_STATE_KNOWN_WUMPUS) {
                    knownWumpusLocation = new int[]{r, c, directionValues[i]}; // Wumpus conhecido
                } else if (state != AI_STATE_KNOWN_PIT) {
                    // Considera outros estados (UNKNOWN, POTENTIAL) como potencialmente arriscados,
                    // exceto poços conhecidos.
                    potentialRiskyMoves.add(new int[]{r, c, directionValues[i]});
                }
            }
        }

        Random random = new Random();
        int[] nextMove = null;

        // Decisão da IA baseada nas prioridades:
        int[] towardSafeRoom = stepTowardSafeRoom();

        if (knownGoldLocation != null) {
            nextMove = knownGoldLocation; // Ir diretamente para o ouro conhecido
        } else if (!safeUnvisitedMoves.isEmpty()) {
            nextMove = safeUnvisitedMoves.get(random.nextInt(safeUnvisitedMoves.size())); // Explorar sala segura não visitada
        } else if (knownWumpusLocation != null && arrows > 0) {
            // Se Wumpus conhecido e tem flecha, atirar
            direction = knownWumpusLocation[2]; // Virar para o Wumpus
            shootArrow(); // Atirar
            return; // Termina a jogada após atirar
        } else if (towardSafeRoom != null) {
            nextMove = towardSafeRoom; // Volta por onde já passou até a sala segura mais perto
        } else if (!potentialRiskyMoves.isEmpty()) {
            nextMove = potentialRiskyMoves.get(random.nextInt(potentialRiskyMoves.size())); // Só arrisca sem opção segura
        } else if (!safeVisitedMoves.isEmpty()) {
            // Se não há novas casas seguras, volta para uma casa segura visitada aleatória
            nextMove = safeVisitedMoves.get(random.nextInt(safeVisitedMoves.size()));
        }
        // Se nextMove ainda for null, a IA está presa ou sem opções viáveis.

        // Executa o movimento escolhido
        if (nextMove != null) {
            direction = nextMove[2]; // Atualiza a direção da IA
            movePlayer(nextMove[0], nextMove[1]); // Move o jogador (IA)
        } else {
            // Se não há movimentos possíveis (IA presa)
            statusText.setText("IA está presa ou sem movimentos válidos.");
            toggleAiPlay(); // Para o modo automático
        }
    }

    // Próximo passo até a sala segura e ainda não visitada mais perto. Sem nenhuma,
    // até uma sala vizinha do Wumpus já descoberto, se ainda houver flecha.
    // Devolve {linha, coluna, direção}, ou null se não houver aonde ir sem risco.
    private int[] stepTowardSafeRoom() {
        List<int[]> best = null;
        for (int pass = 0; pass < 2 && best == null; pass++) {
            if (pass == 1 && arrows <= 0) break;
            for (int r = 0; r < GRID_SIZE; r++) {
                for (int c = 0; c < GRID_SIZE; c++) {
                    boolean target = pass == 0
                            ? aiKnowledge[r][c] == AI_STATE_SAFE && !aiVisited[r][c]
                            : aiVisited[r][c] && isNextToKnownWumpus(r, c);
                    if (!target) continue;
                    List<int[]> path = findPath(playerRow, playerCol, r, c);
                    if (path != null && path.size() > 1 && (best == null || path.size() < best.size())) {
                        best = path;
                    }
                }
            }
        }
        if (best == null) return null;
        int[] next = best.get(1);
        int heading = next[0] < playerRow ? 0 : next[0] > playerRow ? 2 : next[1] > playerCol ? 1 : 3;
        return new int[]{next[0], next[1], heading};
    }

    private boolean isNextToKnownWumpus(int row, int col) {
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            int r = row + d[0];
            int c = col + d[1];
            if (isValidMove(r, c) && aiKnowledge[r][c] == AI_STATE_KNOWN_WUMPUS) return true;
        }
        return false;
    }

    // --- IA Logic: Pathfinding (BFS) ---
    // Encontra um caminho seguro (usando conhecimento da IA) de (startR, startC) para (endR, endC)
    private List<int[]> findPath(int startR, int startC, int endR, int endC) {
        Queue<List<int[]>> queue = new LinkedList<>();
        boolean[][] visited = new boolean[GRID_SIZE][GRID_SIZE];

        List<int[]> initialPath = new ArrayList<>();
        initialPath.add(new int[]{startR, startC});
        queue.add(initialPath);
        visited[startR][startC] = true;

        int[][] dirs = {{-1,0}, {1,0}, {0,-1}, {0,1}};

        while (!queue.isEmpty()) {
            List<int[]> currentPath = queue.poll();
            int[] currentPos = currentPath.get(currentPath.size() - 1);
            int r = currentPos[0];
            int c = currentPos[1];

            if (r == endR && c == endC) {
                return currentPath; // Caminho encontrado
            }

            for (int[] dir : dirs) {
                int nr = r + dir[0];
                int nc = c + dir[1];

                if (nr >= 0 && nr < GRID_SIZE && nc >= 0 && nc < GRID_SIZE && !visited[nr][nc]) {
                    int state = aiKnowledge[nr][nc];
                    // A IA só considera casas VISITADAS ou conhecidas como SEGURAS para o caminho de volta
                    // Exclui KNOWN_WUMPUS e KNOWN_PIT do caminho seguro
                    // Volta só pelo que conhece: com o ouro na mão, não vale arriscar atalho
                    if (aiVisited[nr][nc] || state == AI_STATE_SAFE) {
                        visited[nr][nc] = true;
                        List<int[]> newPath = new ArrayList<>(currentPath);
                        newPath.add(new int[]{nr, nc});
                        queue.add(newPath);
                    }
                }
            }
        }

        return null; // Caminho não encontrado
    }
    // -----------------------------------


    private void gameOver(String message, boolean victory) {
        gameOver = true;
        wasAiPlayingBeforeGameOver = isAiPlaying; // Salva o estado da IA
        isAiPlaying = false; // Para a IA
        aiHandler.removeCallbacksAndMessages(null); // Remove jogadas pendentes da IA

        // Revela todas as casas (exceto a do jogador imediatamente)
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                // Revela todas, exceto a casa atual do jogador
                if (i != playerRow || j != playerCol) {
                    revealRoomContent(i, j);
                }
                buttons[i][j].setEnabled(false); // Desabilita todos os botões do grid
            }
        }

        // Revela a casa do jogador após um pequeno atraso para visualização
        // Isso é útil se o jogador caiu em poço ou foi pego pelo Wumpus
        // Se ele pegou o ouro, a casa já foi atualizada em grabGold()
        if (gameBoard.getRoom(playerRow, playerCol) != GameBoard.GOLD) {
            final int row = playerRow;
            final int col = playerCol;
            aiHandler.postDelayed(() -> revealRoomContent(row, col), 500);
        }


        // Cria o diálogo de fim de jogo
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(victory ? "Vitória!" : "Derrota!")
                .setMessage(message + "\nPontuação: " + score)
                .setCancelable(false); // Impede fechar clicando fora

        // Define o listener do botão OK APENAS se a IA NÃO estava jogando
        // No modo IA, o diálogo fecha automaticamente
        if (!wasAiPlayingBeforeGameOver) {
            builder.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    // Fechar o diálogo explicitamente
                    dialog.dismiss();
                    startNewGameAfterGameOver(); // Inicia novo jogo após clicar OK (Modo Manual)
                }
            });
        }

        // Armazenar a referência do diálogo antes de mostrá-lo
        gameOverDialog = builder.create();
        gameOverDialog.show(); // Mostra o diálogo


        // Se a IA estava jogando, agenda o fechamento automático do diálogo E inicia o novo jogo
        if (wasAiPlayingBeforeGameOver) {
            // Define o texto do botão para "Modo Automático" APÓS o jogo terminar no modo IA
            aiPlayButton.setText("Modo Automático");
            aiHandler.postDelayed(() -> {
                // Usar a referência armazenada
                if (gameOverDialog != null && gameOverDialog.isShowing()) {
                    gameOverDialog.dismiss(); // Fecha o diálogo
                    startNewGameAfterGameOver(); // Chama explicitamente após fechar o diálogo no modo IA
                }
            }, GAME_OVER_DIALOG_DELAY); // Atraso antes de fechar
        } else {
            // Se a IA NÃO estava jogando, o botão já está com o texto correto ("Modo Automático")
            // e o listener do botão OK cuidará de iniciar o novo jogo.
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
                // Se a sala está vazia, mostra visitado ou desconhecido
                buttons[row][col].setText(gameBoard.isVisited(row, col) ? EMOJI_VISITED : EMOJI_UNKNOWN);
                buttons[row][col].setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                break;
        }
    }

    @Override
    protected void onDestroy() {
        // Sem isto, a próxima jogada automática mexia numa tela que já fechou
        aiHandler.removeCallbacksAndMessages(null);
        if (gameOverDialog != null) gameOverDialog.dismiss();
        super.onDestroy();
    }

    private void startNewGameAfterGameOver() {
        boolean resumeAi = wasAiPlayingBeforeGameOver; // initializeGame() apaga essa marca
        initializeGame(); // Reinicia o jogo
        // Se a IA estava jogando antes do fim do jogo, reativa-a
        if (resumeAi) {
            toggleAiPlay();
        }
    }

    // Modificado para exibir pistas ou posição no statusText
    private void updateStatus() {
        String clues = getCluesString(); // Obtém as pistas da sala atual

        if (!clues.isEmpty()) {
            // Se houver pistas, exibe as pistas no statusText
            statusText.setText(clues);
        } else {
            // Se não houver pistas, exibe a posição e direção
            String directionText = "";
            switch (direction) {
                case 0: directionText = "Norte"; break;
                case 1: directionText = "Leste"; break;
                case 2: directionText = "Sul"; break;
                case 3: directionText = "Oeste"; break;
            }
            statusText.setText("Posição: (" + (playerRow + 1) + ", " + (playerCol + 1) + ") | Direção: " + directionText);
        }

        // O scoreText é sempre atualizado
        scoreText.setText("Pontuação: " + score + " | Flechas: " + arrows +
                (hasGold ? " | 💰 TEM OURO!" : ""));
    }

    // --- IA Logic: Toggle Play ---
    private void toggleAiPlay() {
        if (gameOver) return;
        isAiPlaying = !isAiPlaying;
        if (isAiPlaying) {
            aiPlayButton.setText("Parar Automático");
            // Força uma atualização inicial do conhecimento da IA e uma jogada
            updateAIKnowledgeFromCurrentRoomClues(); // Processa pistas da sala atual
            updateAIKnowledge(); // Faz deduções gerais
            aiHandler.postDelayed(aiMoveRunnable, AI_MOVE_DELAY); // Agenda a primeira jogada
        } else {
            aiPlayButton.setText("Modo Automático");
            aiHandler.removeCallbacks(aiMoveRunnable); // Remove jogadas futuras
        }
    }

    private Runnable aiMoveRunnable = new Runnable() {
        @Override
        public void run() {
            if (!gameOver && isAiPlaying) {
                aiMove(); // Executa a lógica de decisão da IA
                // Agenda a próxima jogada da IA apenas se o jogo não acabou
                if (!gameOver) {
                    aiHandler.postDelayed(this, AI_MOVE_DELAY);
                }
            }
        }
    };
}

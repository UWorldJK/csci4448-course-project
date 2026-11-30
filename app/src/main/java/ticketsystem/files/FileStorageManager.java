package ticketsystem.files;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import ticketsystem.api.dto.BoardResponse;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;

// Singleton that writes board snapshots to JSON files, one file per board.
// It saves DTOs rather than entities so the files match the REST API's JSON format.
public class FileStorageManager {
    private static FileStorageManager instance;
    private final ObjectMapper objectMapper;
    private final String filePath;

    private FileStorageManager(String filePath, ObjectMapper objectMapper) {
        this.filePath = filePath;
        // Jackson 3 mappers are immutable, so build a copy with pretty-printing on.
        this.objectMapper = objectMapper.rebuild()
                .enable(SerializationFeature.INDENT_OUTPUT)
                .build();

        ensureDirectory();
    }

    // SpringBoot required that we be thread safe.
    public synchronized static FileStorageManager getInstance(String filePath, ObjectMapper objectMapper) {
        if (instance == null) {
            instance = new FileStorageManager(filePath, objectMapper);
        }
        return instance;
    }

    public synchronized File saveBoard(BoardResponse board) {
        File boardFile = boardFile(board.id());
        objectMapper.writeValue(boardFile, board);
        return boardFile;
    }

    public synchronized BoardResponse loadBoard(Long boardId) {
        File boardFile = boardFile(boardId);
        if (!boardFile.exists()) {
            return null;
        }
        return objectMapper.readValue(boardFile, BoardResponse.class);
    }

    private File boardFile(Long boardId) {
        return new File(filePath, "board-" + boardId + ".json");
    }

    private void ensureDirectory() {
        File directory = new File(filePath);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new UncheckedIOException(new IOException("Could not create backup directory " + filePath));
        }
    }
}

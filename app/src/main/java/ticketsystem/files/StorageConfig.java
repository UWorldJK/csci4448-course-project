package ticketsystem.files;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

// Hands the hand-written Singleton to Spring so other beans can have it injected.
@Configuration
class StorageConfig {
    @Bean
    FileStorageManager fileStorageManager(@Value("${tickets.backup-dir}") String backupDir, ObjectMapper objectMapper) {
        return FileStorageManager.getInstance(backupDir, objectMapper);
    }
}

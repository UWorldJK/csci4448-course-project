package ticketsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ticketsystem.developer.Developer;

public interface DeveloperRepository extends JpaRepository<Developer, Long> {
}

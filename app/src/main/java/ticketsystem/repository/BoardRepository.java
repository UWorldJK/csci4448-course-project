package ticketsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ticketsystem.board.Board;

public interface BoardRepository extends JpaRepository<Board, Long> {
}

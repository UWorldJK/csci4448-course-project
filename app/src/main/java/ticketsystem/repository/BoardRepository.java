package ticketsystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ticketsystem.board.Board;

// The JpaRepository interface provides CRUD opertaions (CREATE, READ, UPDATE, DELETE) 
// Takes <Entity_Type, Primary Key Type>
// You can extend an interface to inherit all of its methods and then assign even more
public interface BoardRepository extends JpaRepository<Board, Long> {
}

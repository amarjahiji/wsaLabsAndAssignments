package com.webstore.repository;

import com.webstore.domain.Client;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByUserId(Long userId);

    @Query("""
            select c from Client c
            where :q is null
               or lower(c.firstName) like lower(concat('%', :q, '%'))
               or lower(c.lastName) like lower(concat('%', :q, '%'))
               or lower(c.email) like lower(concat('%', :q, '%'))
            order by c.id
            """)
    List<Client> search(@Param("q") String q);
}

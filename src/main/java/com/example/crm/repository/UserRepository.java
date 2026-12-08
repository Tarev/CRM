package com.example.crm.repository;

import com.example.crm.model.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByLogin(String value);

    @Query(value = "select * from users where id = :id for update", nativeQuery = true)
    Optional<User> findForUpdate(@Param("id") Long id);

    @Modifying
    @Transactional
    @Query("update AdminUser u set u.passwordHash = :hash where u.login = :login and u.passwordHash is null")
    int initializeAdminPassword(@Param("login") String login, @Param("hash") String hash);

    @Query("select u from CustomerUser u where u.client.id = :clientId")
    Optional<User> findCustomerByClientId(@Param("clientId") Long clientId);

    /** Колонка role служит дискриминатором, поэтому ищем обычным SQL. Роль передается строкой: ADMIN, MANAGER, CUSTOMER. */
    @Query(value = "select * from users where role = :role order by id", nativeQuery = true)
    List<User> findByRole(@Param("role") String role);
}

package com.querymanagement.repository;

import com.querymanagement.model.QueryStatus;
import com.querymanagement.model.User;
import com.querymanagement.model.UserQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

/**
 * Spring Data builds the SQL for these methods from their names,
 * e.g. findByUserOrderByCreatedAtDesc = "WHERE user = ? ORDER BY created_at DESC".
 */
public interface UserQueryRepository extends JpaRepository<UserQuery, Long>, JpaSpecificationExecutor<UserQuery> {

    List<UserQuery> findByUserOrderByCreatedAtDesc(User user);

    List<UserQuery> findAllByOrderByCreatedAtDesc();

    List<UserQuery> findByStatusOrderByCreatedAtDesc(QueryStatus status);

    long countByStatus(QueryStatus status);

    long countByUserAndStatus(User user, QueryStatus status);
}

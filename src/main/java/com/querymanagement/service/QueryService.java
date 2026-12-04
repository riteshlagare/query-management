package com.querymanagement.service;

import com.querymanagement.dto.QueryForm;
import com.querymanagement.dto.QueryResponseForm;
import com.querymanagement.dto.QueryStats;
import com.querymanagement.exception.ResourceNotFoundException;
import com.querymanagement.model.QueryStatus;
import com.querymanagement.model.User;
import com.querymanagement.model.UserQuery;
import com.querymanagement.repository.UserQueryRepository;
import com.querymanagement.model.Category;
import com.querymanagement.model.Priority;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class QueryService {

    private final UserQueryRepository queryRepository;

    public QueryService(UserQueryRepository queryRepository) {
        this.queryRepository = queryRepository;
    }

    /** A user submits a new query. It always starts as OPEN. */
    @Transactional
    public UserQuery createQuery(User user, QueryForm form) {
        UserQuery query = new UserQuery();
        query.setSubject(form.getSubject().trim());
        query.setDescription(form.getDescription().trim());
        query.setStatus(QueryStatus.OPEN);
        query.setPriority(form.getPriority() == null ? Priority.MEDIUM : form.getPriority());
        query.setCategory(form.getCategory() == null ? Category.GENERAL : form.getCategory());
        query.setUser(user);
        return queryRepository.save(query);
    }

    @Transactional(readOnly = true)
    public List<UserQuery> findByUser(User user) {
        return queryRepository.findByUserOrderByCreatedAtDesc(user);
    }

    /**
     * Returns a query only if it belongs to the given user.
     * For someone else's query we throw "not found" (404) so its existence is not revealed.
     */
    @Transactional(readOnly = true)
    public UserQuery getQueryForUser(Long id, User user) {
        UserQuery query = getQuery(id);
        if (!query.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Query not found");
        }
        return query;
    }

    /** Admin view: any query, optionally filtered by status. */
    @Transactional(readOnly = true)
    public List<UserQuery> findAll(QueryStatus status) {
        if (status == null) {
            return queryRepository.findAllByOrderByCreatedAtDesc();
        }
        return queryRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    @Transactional(readOnly = true)
    public UserQuery getQuery(Long id) {
        return queryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Query not found"));
    }

    /** An admin answers a query and sets its new status. */
    @Transactional
    public UserQuery respond(Long id, QueryResponseForm form) {
        UserQuery query = getQuery(id);
        query.setStatus(form.getStatus());
        String response = form.getAdminResponse();
        query.setAdminResponse(response == null || response.isBlank() ? null : response.trim());
        return queryRepository.save(query);
    }

    /**
     * Search + filter + paging in one method. Every filter is optional (null = ignore it).
     * owner == null means "all users" (admin view); otherwise only that user's queries.
     * Text search looks at the subject and at the author's email.
     */
    @Transactional(readOnly = true)
    public Page<UserQuery> search(User owner, QueryStatus status, Priority priority,
                                  Category category, String text, Pageable pageable) {
        Specification<UserQuery> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (owner != null) {
                predicates.add(cb.equal(root.get("user"), owner));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (text != null && !text.isBlank()) {
                String like = "%" + text.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("subject")), like),
                        cb.like(cb.lower(root.get("user").get("email")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return queryRepository.findAll(spec, pageable);
    }

    /** One-click status change from the admin list (no response text needed). */
    @Transactional
    public UserQuery updateStatus(Long id, QueryStatus status) {
        UserQuery query = getQuery(id);
        query.setStatus(status);
        return queryRepository.save(query);
    }

    @Transactional(readOnly = true)
    public QueryStats statsForUser(User user) {
        return new QueryStats(
                queryRepository.countByUserAndStatus(user, QueryStatus.OPEN),
                queryRepository.countByUserAndStatus(user, QueryStatus.IN_PROGRESS),
                queryRepository.countByUserAndStatus(user, QueryStatus.RESOLVED),
                queryRepository.countByUserAndStatus(user, QueryStatus.CLOSED));
    }

    @Transactional(readOnly = true)
    public QueryStats statsForAll() {
        return new QueryStats(
                queryRepository.countByStatus(QueryStatus.OPEN),
                queryRepository.countByStatus(QueryStatus.IN_PROGRESS),
                queryRepository.countByStatus(QueryStatus.RESOLVED),
                queryRepository.countByStatus(QueryStatus.CLOSED));
    }
}

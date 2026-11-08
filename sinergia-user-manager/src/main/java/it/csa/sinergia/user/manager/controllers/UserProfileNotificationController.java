package it.csa.sinergia.user.manager.controllers;

import cz.jirutka.rsql.parser.RSQLParser;
import it.csa.sinergia.user.manager.model.UserProfileNotification;
import it.csa.sinergia.user.manager.model.dto.*;
import it.csa.sinergia.user.manager.repository.UserProfileNotificationRepository;
import it.csa.sinergia.user.manager.search.rsql.CustomRsqlVisitor;
import it.csa.sinergia.user.manager.services.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import javax.validation.Valid;
import java.util.List;
import java.util.Set;

/** No generic CRUD inheritance: every route enforces the same mailbox scope. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/users/profiles/notifications")
public class UserProfileNotificationController {
    private final UserProfileNotificationRepository repository;
    private final UserProfileNotificationService service;
    private final NotificationIdentity identity;

    private Specification<UserProfileNotification> scope(String search) {
        NotificationIdentity.Scope scope = identity.current();
        Specification<UserProfileNotification> owned = (root, query, cb) -> cb.and(
                cb.equal(root.get("tenantId"), scope.getTenantId()),
                cb.equal(root.get("recipientProfileId"), scope.getProfileId()));
        if (search == null || search.isBlank()) return owned;
        try {
            Specification<UserProfileNotification> filter = new RSQLParser().parse(search).accept(new CustomRsqlVisitor<>());
            // Ownership is a separate mandatory AND; an OR in user filters cannot escape it.
            return owned.and(filter);
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_NOTIFICATION_FILTER");
        }
    }

    @GetMapping("/{id}")
    public UserProfileNotification get(@PathVariable Long id) {
        return repository.findOne(scope(null).and((root, q, cb) -> cb.equal(root.get("id"), id)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "NOTIFICATION_NOT_FOUND"));
    }

    @PostMapping("/")
    public UserProfileNotification create(@Valid @RequestBody UserProfileNotificationDTO dto) {
        return service.saveUserProfileNotification(dto);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Boolean delete(@PathVariable Long id) { repository.delete(get(id)); return true; }

    @PutMapping("/reads/{id}")
    @Transactional
    public Boolean read(@PathVariable Long id) { return service.saveUserProfileNotificationRead(get(id)); }

    @PutMapping("/unreads/{id}")
    @Transactional
    public Boolean unread(@PathVariable Long id) { return service.saveUserProfileNotificationUnread(get(id)); }

    @PutMapping("/reads/all/")
    @Transactional
    public Boolean readAll() { return service.saveAllNotificationByUserProfileRead(); }

    @GetMapping("/unreads/count/")
    public long count(@RequestHeader(required = false) String search) {
        return repository.count(scope(search).and((root, q, cb) -> cb.equal(root.get("read"), "0")));
    }

    @GetMapping({"/paged/", "/search/paged/"})
    public Page<UserProfileNotification> paged(
            @RequestHeader(defaultValue = "20") int limit,
            @RequestHeader(defaultValue = "0") int offset,
            @RequestHeader(defaultValue = "id") String orderBy,
            @RequestHeader(defaultValue = "ASC") String type,
            @RequestHeader(required = false) String search) {
        if (limit < 1 || limit > 1000 || offset < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_PAGE");
        return repository.findAll(scope(search), PageRequest.of(offset, limit, sort(orderBy, type)));
    }

    @GetMapping({"/", "/search/"})
    public List<UserProfileNotification> search(
            @RequestHeader(defaultValue = "id") String orderBy,
            @RequestHeader(defaultValue = "ASC") String type,
            @RequestHeader(required = false) String search) {
        return repository.findAll(scope(search), sort(orderBy, type));
    }

    private Sort sort(String field, String direction) {
        if (!Set.of("id", "creationDate", "read", "message", "itemTitle").contains(field)
                || !Set.of("ASC", "DESC").contains(direction.toUpperCase()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_SORT");
        return Sort.by(Sort.Direction.fromString(direction), field);
    }

    @PutMapping("/items/")
    public Boolean updateItem(@Valid @RequestBody ItemNotificationUpdateDTO dto) { return service.updateNotificationsItemData(dto); }

    @DeleteMapping("/items/")
    public Boolean deleteItem(@RequestHeader String itemJcrUUID) { return service.deleteNotificationsByJcrUUID(itemJcrUUID); }
}
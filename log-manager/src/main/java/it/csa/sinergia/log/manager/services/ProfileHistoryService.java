package it.csa.sinergia.log.manager.services;

import it.csa.sinergia.log.manager.model.MyLogUser;
import it.csa.sinergia.log.manager.repository.MyLogUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import javax.servlet.http.HttpServletRequest;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProfileHistoryService {
    private final HistoryIdentity identity;
    private final MyLogUserRepository repository;
    public Page<MyLogUser> read(HttpServletRequest request, Integer limit, Integer offset, String orderBy, String type) {
        HistoryIdentity.Scope scope = identity.resolve(request);
        int size = limit == null ? 10 : limit, page = offset == null ? 0 : offset;
        String sort = orderBy == null || orderBy.isBlank() ? "creationDate" : orderBy;
        String direction = type == null || type.isBlank() ? "DESC" : type;
        if (size < 1 || size > 200 || page < 0 || !Set.of("id", "creationDate").contains(sort)
                || !("ASC".equalsIgnoreCase(direction) || "DESC".equalsIgnoreCase(direction)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_HISTORY_PAGING");
        Sort sorting = Sort.by(Sort.Direction.fromString(direction), sort);
        if (!sort.equals("id")) sorting = sorting.and(Sort.by(Sort.Direction.fromString(direction), "id"));
        return repository.findByTenantIdAndEngineProfileIdAndFlagDelete(
                scope.getTenantId(), scope.getProfileId(), "0", PageRequest.of(page, size, sorting));
    }
}
package it.csa.sinergia.engine.infrastructure.rest.controller.admin;

import it.csa.sinergia.engine.application.inputport.UserManagementInterface;
import it.csa.sinergia.engine.domain.model.UserModel;
import it.csa.sinergia.engine.infrastructure.rest.data.request.search.*;
import it.csa.sinergia.engine.infrastructure.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class HelloController {
    @Autowired
    private final UserManagementInterface userService;
    private final SecurityUtils securityUtils;

    public HelloController(UserManagementInterface userService, SecurityUtils securityUtils) {
        this.userService = userService;
        this.securityUtils = securityUtils;
    }


    @GetMapping("/hello")
//    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<String> hello() {
        return ResponseEntity.ok("Hello, Admin!");
    }
}

// sample per search filter

//SearchFilter filter = new SearchFilter(
//        "username",                       // campo su cui filtrare
//        SearchOperationType.EQ,       // operazione di confronto
//        SearchLogicalCondition.AND,   // condizione logica (non usata direttamente in filtro singolo)
//        "stef"       // valore da confrontare
//);
//
//// 2. Ordinamento (opzionale)
//SearchSortOrder sortOrder = new SearchSortOrder("username", SearchSortDirection.ASC);
//
//// 3. Criteri di ricerca completi
//SearchCriteria criteria = new SearchCriteria();
//        criteria.setFilters(List.of(filter));
//        criteria.setPageNumber(0);
//        criteria.setPageSize(10);
//        criteria.setSortOrder(sortOrder);
//
//String tenantId = securityUtils.getRealmNameFromToken();
//
//// 5. Esegui la ricerca
//List<UserModel> result = userService.searchUsers(criteria, tenantId);
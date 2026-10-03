package it.csa.sinergia.user.manager.repository;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

import java.io.Serializable;

/**
 * {@value ConstantsDoc#DOC_CLASS_REPO_ABSTRACT}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@NoRepositoryBean
public interface BaseAbstractRepository<T, ID extends Serializable>
        extends JpaRepository<T, ID>, JpaSpecificationExecutor<T> {

}
